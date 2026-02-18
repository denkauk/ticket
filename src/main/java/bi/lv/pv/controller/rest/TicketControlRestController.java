package bi.lv.pv.controller.rest;

import bi.lv.pv.model.Platform;
import bi.lv.pv.model.PriceAdjustmentType;
import bi.lv.pv.model.dto.TicketDTO;
import bi.lv.pv.model.dto.TicketPriceAdjustmentDTO;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.ticket.TicketControlEvent;
import bi.lv.pv.model.ticket.TicketValidationEvent;
import bi.lv.pv.repository.RouteSurchargeRepository;
import bi.lv.pv.repository.TicketControlEventRepository;
import bi.lv.pv.repository.TicketValidationEventRepository;
import bi.lv.pv.service.RouteService;
import bi.lv.pv.service.TicketService;
import bi.lv.pv.utils.Utils;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Tag(name = "Control", description = "Biļešu kontroles servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class TicketControlRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketControlRestController.class);

    @Autowired
    private TicketService ticketService;

    @Autowired
    private TicketValidationEventRepository ticketValidationEventRepository;

    @Autowired
    private TicketControlEventRepository ticketControlEventRepository;

    @Autowired
    private RouteSurchargeRepository routeSurchargeRepository;

    @Autowired
    private RouteService routeService;

    @PostMapping(value = "ticketControl")
    @Operation(
            summary = "Biļetes kontrole"
    )
    public JsonViewsPublic.TicketControlResponse ticketControl(@RequestParam(required = false) Long ts,
                                                               @RequestParam String user, @RequestParam("route") String routeNo,
                                                               @RequestBody JsonViewsPublic.RSTicketControlWrapper ticketControls,
                                                               HttpServletResponse response) throws IOException {
        try {
            var mapper = new ObjectMapper()
                    .registerModule(new JavaTimeModule())
                    .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
                    .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                    .setSerializationInclusion(JsonInclude.Include.NON_NULL);

            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));

            for (var ticketControl : ticketControls.getTicketControls()) {
                var ticket = ticketService.getByCodeAndDate(ticketControl.getCode(), currentDateTime.toLocalDate());

                if (ticketControl.getAddRegistration() != null) {
                    var validation = ticket
                            .map(value
                                    -> new TicketValidationEvent(value.getId(), ticketControl.getCode(), value.getTicketType().getId(), ticketControl.getAddRegistration(), routeNo, Platform.PVPAY))
                            .orElseGet(()
                                    -> new TicketValidationEvent(ticketControl.getCode(), ticketControl.getAddRegistration(), routeNo, Platform.PVPAY));
                    ticketValidationEventRepository.save(validation);
                }

                if (ticketControl.getAddControl() != null) {
                    var control = ticket
                            .map(value
                                    -> new TicketControlEvent(value.getId(), ticketControl.getCode(), user, ticketControl.getAddControl(), routeNo, Platform.PVPAY))
                            .orElseGet(()
                                    -> new TicketControlEvent(ticketControl.getCode(), user, ticketControl.getAddControl(), routeNo, Platform.PVPAY));
                    ticketControlEventRepository.save(control);
                }
            }

            var result = new JsonViewsPublic.TicketControlResponse();

            LocalDate routeDate;
            if ((currentDateTime.toLocalTime().equals(LocalTime.of(0, 0, 0))
                    || currentDateTime.toLocalTime().isAfter(LocalTime.of(0, 0, 0)))
                    && currentDateTime.toLocalTime().isBefore(LocalTime.of(3, 0, 0))) {
                routeDate = currentDateTime.toLocalDate().minusDays(1);
            } else {
                routeDate = currentDateTime.toLocalDate();
            }

            var route = routeService.findByRouteDateAndNumber(routeDate, routeNo);
            if (route == null) {
                throw new Exception("Route with No: " + routeNo + " doesn't exist");
            }

            for (var routeSurcharge : route.getSurcharges()) {
                var surcharge = routeSurcharge.getSurcharge();
                if (surcharge.getIsActive()) {
                    result.getSurcharges().add(new JsonViewsPublic.TicketControlResponse.Surcharge(surcharge.getCode()));
                }
            }

            LocalDateTime syncDateTime;
            List<TicketDTO> tickets;
            if (ts != null) {
                syncDateTime = Utils.epochSecondToLocalDateTime(ts);
                tickets = ticketService.findTicketsWithValidationAndRegistration(routeDate, routeNo, route.getLine().getId(), syncDateTime);
            } else {
                tickets = ticketService.findTicketsWithValidationAndRegistration(routeDate, routeNo, route.getLine().getId());
            }

            for (var ticket : tickets) {
                var newTicket = new JsonViewsPublic.TicketControlResponse.Ticket();
                newTicket.setCode(ticket.getTicketCode());
                newTicket.setValidDate(ticket.getStartDate());
                newTicket.setStationFromId(ticket.getStationFromId());
                newTicket.setStationToId(ticket.getStationToId());
                newTicket.setValidFromTime(ticket.getValidFromTime());
                newTicket.setValidToTime(ticket.getValidToTime());
                newTicket.setVline(ticket.getLineCode());
                newTicket.setTicketTypeId(ticket.getTicketTypeId());
                newTicket.setPrice(ticket.getPrice());
                newTicket.setControllerAttention(ticket.getControllerAttention());
                newTicket.setLastRegistration(ticket.getValidationDateTime());
                newTicket.setLastRegistrationRoute(ticket.getValidationRouteNumber());
                newTicket.setLastControl(ticket.getControlDateTime());
                newTicket.setLastControlRoute(ticket.getControlRouteNumber());

                var priceAdjustments = ticket.getPriceAdjustments() != null
                        ? ticket.getPriceAdjustments().stream().map(map -> mapper.convertValue(map, TicketPriceAdjustmentDTO.class)).toList()
                        : new ArrayList<TicketPriceAdjustmentDTO>();
                for (var priceAdjustment : priceAdjustments) {
                    if (priceAdjustment.getAdjustmentType().equals(PriceAdjustmentType.DISCOUNT.name())) {
                        newTicket.getDiscounts().add(new JsonViewsPublic.TicketControlResponse.Ticket.Discount(priceAdjustment.getCode()));
                    } else if (priceAdjustment.getAdjustmentType().equals(PriceAdjustmentType.SURCHARGE.name())) {
                        newTicket.getSurcharges().add(new JsonViewsPublic.TicketControlResponse.Ticket.Surcharge(priceAdjustment.getCode()));
                    }
                }

                if ("PV_S".equals(ticket.getType())) {
                    result.getStandardElectronicTickets().add(newTicket);
                } else if ("PV_T".equals(ticket.getType())) {
                    result.getSubscriptionElectronicTickets().add(newTicket);
                } else if ("RS".equals(ticket.getType())) {
                    result.getRigaTickets().add(newTicket);
                } else if ("ATD".equals(ticket.getType())) {
                    result.getATDTickets().add(newTicket);
                }
            }
            ts = Utils.localDateTimeToEpochSecond(currentDateTime);
            result.setSyncTimeStamp(ts);

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
