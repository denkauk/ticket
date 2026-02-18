package bi.lv.pv.controller.rest;

import bi.lv.pv.model.MessageCode;
import bi.lv.pv.model.Platform;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.ticket.TicketValidationEvent;
import bi.lv.pv.model.ticketType.APITicketType;
import bi.lv.pv.model.ticketType.TicketSpecialType;
import bi.lv.pv.model.ticketType.TicketSubType;
import bi.lv.pv.repository.TicketValidationEventRepository;
import bi.lv.pv.service.ATDAuthorizationService;
import bi.lv.pv.service.ATDTicketService;
import bi.lv.pv.service.RouteService;
import bi.lv.pv.service.TicketService;
import bi.lv.pv.utils.Utils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Tag(name = "Validation", description = "Validācijas servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class TicketValidationRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketValidationRestController.class);

    private static final int VALIDATION_OFFSET = 1; //1 hour

    @Autowired
    private RouteService routeService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private TicketValidationEventRepository ticketValidationEventRepository;

    @Autowired
    private ATDTicketService atdTicketService;

    @Autowired
    private ATDAuthorizationService atdAuthorizationService;

    //TICKET VALIDATION - get ticket validation event facts
    @GetMapping(value = "/getTicketValidationEvents")
    @Operation(
            summary = "Atgriež biļešu validācijas faktus"
    )
    public JsonViewsPublic.TicketValidationEventWrapper getTicketValidationEvents(@RequestParam String routeNo,
                                                                                  @RequestParam(required = false) Long syncTimeStamp,
                                                                                  HttpServletResponse response) throws IOException {
        try {
            if (StringUtils.isBlank(routeNo)) {
                throw new Exception("Wrong param routeNo");
            }
            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            var result = new JsonViewsPublic.TicketValidationEventWrapper();

            var fromDateTime = syncTimeStamp == null ? currentDateTime.withHour(0).withMinute(0).withSecond(0) : Utils.epochSecondToLocalDateTime(syncTimeStamp);
            var toDateTime = fromDateTime.withHour(23).withMinute(59).withSecond(59);
            result.setSyncTimeStamp(Utils.localDateTimeToEpochSecond(currentDateTime));

            var ticketValidationEvents = ticketValidationEventRepository.findAllByRouteNumber(routeNo, fromDateTime, toDateTime);
            for (var ticketValidationEvent : ticketValidationEvents) {
                result.getTicketValidationEvents().add(new JsonViewsPublic.TicketValidationEventWrapper.TicketValidationEvent(ticketValidationEvent));
            }
            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //TICKET VALIDATION - self ticket validation in train
    @GetMapping(value = "/ticketValidation")
    @Operation(
            summary = "Biļetes pašvalidācija"
    )
    public JsonViewsPublic.TicketValidationAnswer ticketValidation(@RequestParam String ticketCode,
                                                                   HttpServletResponse response) throws IOException {
        try {
            var validatedTicket = ticketValidationEventRepository.findValidatedByTicketCode(ticketCode);
            if (validatedTicket.isPresent() && validatedTicket.get().getTicketTypeId().equals(APITicketType.STANDARD.getValue())) {
                return new JsonViewsPublic.TicketValidationSuccessAnswer(validatedTicket.get());
            }

            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            var currentDate = currentDateTime.toLocalDate();

            var ticketOpt = ticketService.getByCode(ticketCode);
            if (ticketOpt.isEmpty()) {
                return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_NOT_FOUND.getMessage());
            }

            var ticket = ticketOpt.get();
            if (ticket.getIsCancelled()) {
                return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_IS_CANCELLED.getMessage());
            }

            var ticketType = ticket.getTicketType();

            Long ticketTypeId;
            String routeNo;
            if (ticketType.getType() == TicketSubType.Standard
                    || (ticketType.getType() == TicketSubType.Special && ticketType.getSpecialType() != TicketSpecialType.Riga)) {
                ticketTypeId = APITicketType.STANDARD.getValue();

                if (currentDateTime.isAfter(ticket.getExpirationDateTime().plusHours(VALIDATION_OFFSET))) {
                    ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, Platform.PV));
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_NOT_VALID_ANYMORE.getMessage());
                }

                var route = ticket.getRoute();
                if (route == null) {
                    ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, Platform.PV));
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.ROUTE_NOT_FOUND.getMessage());
                }
                routeNo = ticket.getRoute().getNumber();
            } else if (ticketType.getType() == TicketSubType.Day || ticketType.getType() == TicketSubType.Subscription
                    || ticketType.getType() == TicketSubType.Time || ticketType.getType() == TicketSubType.Special) {
                ticketTypeId = APITicketType.SUBSCRIPTION.getValue();

                if (currentDateTime.isAfter(ticket.getExpirationDateTime().plusHours(VALIDATION_OFFSET))) {
                    ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, Platform.PV));
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_NOT_VALID_ANYMORE.getMessage());
                }

                var routeOpt = routeService.validRoute(currentDate, ticket.getValidFromStation().getId(), ticket.getValidToStation().getId());
                if (routeOpt.isEmpty()) {
                    ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, Platform.PV));
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.ROUTE_NOT_FOUND.getMessage());
                }
                routeNo = routeOpt.get().getNumber();
            } else {
                return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_TYPE_NOT_FOUND.getMessage());
            }

            ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, routeNo, Platform.PV));
            return new JsonViewsPublic.TicketValidationSuccessAnswer(ticket.getCode(), routeNo);
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //TICKET VALIDATION - self ticket validation in train by QR code (ATD tickets)
    @GetMapping(value = "/externalTicketValidation")
    @Operation(
            summary = "Trešās sistēmas biļešu pašvalidācija"
    )
    public JsonViewsPublic.TicketValidationAnswer externalTicketValidation(@RequestParam String ticketCode,
                                                                           @RequestParam Platform platform,
                                                                           HttpServletResponse response) throws IOException {
        try {
            var validatedTicket = ticketValidationEventRepository.findValidatedByTicketCode(ticketCode);
            if (validatedTicket.isPresent() && (validatedTicket.get().getTicketTypeId().equals(APITicketType.STANDARD.getValue())
                    || validatedTicket.get().getTicketTypeId().equals(APITicketType.ATD.getValue()))) {
                return new JsonViewsPublic.TicketValidationSuccessAnswer(validatedTicket.get());
            }

            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            var currentDate = currentDateTime.toLocalDate();

            if (ticketCode.length() == 36) {
                var ticketOpt = atdTicketService.getByCode(ticketCode);
                if (ticketOpt.isEmpty()) {
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_NOT_FOUND.getMessage());
                }

                var ticket = ticketOpt.get();
                if (ticket.getTicketType() == null) {
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_TYPE_NOT_FOUND.getMessage());
                }

                Long ticketTypeId;
                String routeNo;
                if (List.of("005V","010V2","010V3","010V4","011V2","011V3","011V4","015V3").contains(ticket.getTicketType())) { //STANDARD ticket
                    ticketTypeId = APITicketType.ATD.getValue();

                    if (currentDateTime.isAfter(ticket.getValidToTime().plusHours(VALIDATION_OFFSET))) {
                        ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getTicketCode(), ticketTypeId, platform));
                        return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_NOT_VALID_ANYMORE.getMessage());
                    }

                    var route = ticket.getRoute();
                    if (route == null) {
                        ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getTicketCode(), ticketTypeId, platform));
                        return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.ROUTE_NOT_FOUND.getMessage());
                    }
                    routeNo = ticket.getRoute().getNumber();
                } else if (List.of("001V","003V10","003V8","003V9","004V10","004V8","004V9","006V","007V9").contains(ticket.getTicketType())) { //SUBSCRIPTION ticket
                    ticketTypeId = APITicketType.ATD.getValue();

                    if (currentDateTime.isAfter(ticket.getValidToTime().plusHours(VALIDATION_OFFSET))) {
                        ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getTicketCode(), ticketTypeId, platform));
                        return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_NOT_VALID_ANYMORE.getMessage());
                    }

                    var routeOpt = routeService.validRoute(currentDate, ticket.getStationFrom().getId(),  ticket.getStationTo().getId());
                    if (routeOpt.isEmpty()) {
                        ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getTicketCode(), ticketTypeId, platform));
                        return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.ROUTE_NOT_FOUND.getMessage());
                    }
                    routeNo = routeOpt.get().getNumber();
                } else {
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_TYPE_NOT_FOUND.getMessage());
                }

                ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getTicketCode(), ticketTypeId, routeNo, platform));
                return new JsonViewsPublic.TicketValidationSuccessAnswer(ticket.getTicketCode(), routeNo);
            } else {
                var ticketOpt = ticketService.getByCode(ticketCode);
                if (ticketOpt.isEmpty()) {
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_NOT_FOUND.getMessage());
                }

                var ticket = ticketOpt.get();
                if (ticket.getIsCancelled()) {
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_IS_CANCELLED.getMessage());
                }

                var ticketType = ticket.getTicketType();

                Long ticketTypeId;
                String routeNo;
                if (ticketType.getType() == TicketSubType.Standard
                        || (ticketType.getType() == TicketSubType.Special && ticketType.getSpecialType() != TicketSpecialType.Riga)) {
                    ticketTypeId = APITicketType.STANDARD.getValue();

                    if (currentDateTime.isAfter(ticket.getExpirationDateTime().plusHours(VALIDATION_OFFSET))) {
                        ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, platform));
                        return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_NOT_VALID_ANYMORE.getMessage());
                    }

                    var route = ticket.getRoute();
                    if (route == null) {
                        ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, platform));
                        return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.ROUTE_NOT_FOUND.getMessage());
                    }
                    routeNo = ticket.getRoute().getNumber();
                } else if (ticketType.getType() == TicketSubType.Day || ticketType.getType() == TicketSubType.Subscription
                        || ticketType.getType() == TicketSubType.Time || ticketType.getType() == TicketSubType.Special) {
                    ticketTypeId = APITicketType.SUBSCRIPTION.getValue();

                    if (currentDateTime.isAfter(ticket.getExpirationDateTime().plusHours(VALIDATION_OFFSET))) {
                        ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, platform));
                        return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_NOT_VALID_ANYMORE.getMessage());
                    }

                    var routeOpt = routeService.validRoute(currentDate, ticket.getValidFromStation().getId(),  ticket.getValidToStation().getId());
                    if (routeOpt.isEmpty()) {
                        ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, platform));
                        return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.ROUTE_NOT_FOUND.getMessage());
                    }
                    routeNo = routeOpt.get().getNumber();
                } else {
                    return new JsonViewsPublic.TicketValidationErrorAnswer(MessageCode.TICKET_TYPE_NOT_FOUND.getMessage());
                }

                ticketValidationEventRepository.save(new TicketValidationEvent(ticket.getId(), ticket.getCode(), ticketTypeId, routeNo, platform));
                return new JsonViewsPublic.TicketValidationSuccessAnswer(ticket.getCode(), routeNo);
            }
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //TICKET VALIDATION - 3rd party sends in ticket validation fact (Skoda un Codex)
    @PostMapping(value = "/addTicketValidation")
    @Operation(
            summary = "Pievienot biļešu validācijas faktus"
    )
    public JsonViewsPublic.Answer addTicketValidation(@RequestParam(required = false) Platform platform,
                                                      @RequestBody JsonViewsPublic.TicketValidationEventWrapper ticketValidationEvents,
                                                      HttpServletResponse response) throws IOException {
        if (platform == null) {
            platform = Platform.Skoda;
        }

        try {
            var atdAuthorization = atdAuthorizationService.getATDAuthorization();

            for (var ticketValidationEvent : ticketValidationEvents.getTicketValidationEvents()) {
                var routeNo = ticketValidationEvent.getRouteNumber();
                var validationTime = ticketValidationEvent.getValidationDateTime().toLocalTime();
                LocalDate routeDate;
                if ((validationTime.equals(LocalTime.of(0, 0, 0))
                        || validationTime.isAfter(LocalTime.of(0, 0, 0)))
                        && validationTime.isBefore(LocalTime.of(3, 0, 0))) {
                    routeDate = ticketValidationEvent.getValidationDateTime().toLocalDate().minusDays(1);
                } else {
                    routeDate = ticketValidationEvent.getValidationDateTime().toLocalDate();
                }

                var route = routeService.findCombinedRouteByDateAndNumber(routeDate, routeNo);
                if (route != null) {
                    routeNo = route.getNumber();
                }
                ticketValidationEventRepository.save(new TicketValidationEvent(ticketValidationEvent.getTicketCode(), ticketValidationEvent.getTicketType(), ticketValidationEvent.getValidationDateTime(), routeNo, platform));

                if (ticketValidationEvent.getTicketType().equals(APITicketType.ATD.getValue())) {
                    final String routeCode;
                    if (route != null) {
                        var fromRiga = routeService.isFromRiga(route.getLine(), route.getStationFrom().getId(), route.getStationTo().getId());
                        routeCode = fromRiga
                                ? String.format("%s-%s-V", route.getStationFrom().getId(), route.getStationTo().getId())
                                : String.format("%s-%s-V", route.getStationTo().getId(), route.getStationFrom().getId());
                    } else {
                        routeCode = null;
                    }

                    if (atdAuthorization != null && atdAuthorization.getToken() != null) {
                        ticketService.ATDSendTicketEvent(atdAuthorization, ticketValidationEvent.getTicketCode(), routeNo, routeCode, ticketValidationEvent.getValidationDateTime());
                    }
                }
            }
            return new JsonViewsPublic.Answer("Successfully added ticket validation events");
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
