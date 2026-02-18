package bi.lv.pv.controller.rest;

import bi.lv.pv.model.Platform;
import bi.lv.pv.model.PriceAdjustmentType;
import bi.lv.pv.model.line.LineStations;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.route.Route;
import bi.lv.pv.model.route.RouteStation;
import bi.lv.pv.model.ticket.*;
import bi.lv.pv.model.ticketType.TicketSpecialType;
import bi.lv.pv.model.ticketType.TicketSubType;
import bi.lv.pv.model.ticketType.TicketType;
import bi.lv.pv.repository.CardRepository;
import bi.lv.pv.repository.RSTicketRepository;
import bi.lv.pv.repository.SpecialTicketRepository;
import bi.lv.pv.repository.TicketValidationEventRepository;
import bi.lv.pv.service.*;
import bi.lv.pv.utils.Formats;
import com.google.common.util.concurrent.AtomicDouble;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Tag(name = "Ticket", description = "Biļešu servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class TicketRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketRestController.class);

    // Iekļaut vilcienus 830 ja (Rīga - Sigulda); 845 ja (Sigulda - Rīga); 865 ja (Valmiera - Rīga)
    private static final LocalDate repairDateFrom = LocalDate.of(2025, 11, 21);
    private static final LocalDate repairDateTill = LocalDate.of(2026, 2, 11);

    @Autowired
    private OrderService orderService;

    @Autowired
    private PriceMatrixService priceMatrixService;

    @Autowired
    private StationService stationService;

    @Autowired
    private TicketTypeService ticketTypeService;

    @Autowired
    private RouteService routeService;

    @Autowired
    private LineService lineService;

    @Autowired
    private TripService tripService;

    @Autowired
    private LineStationsService lineStationsService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private RefundTicketInfoService refundTicketInfoService;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private SpecialTicketRepository specialTicketRepository;

    @Autowired
    private RSTicketRepository rsTicketRepository;

    @Autowired
    private RSService rsService;

    @Autowired
    private TicketValidationEventRepository ticketValidationEventRepository;

    @Autowired
    private SurchargeService surchargeService;

    @Autowired
    private SecondPriceConstantService secondPriceConstantService;

    @PostMapping(value = "/trip-registration")
    @Operation(
            summary = "Ceļojuma reģistrācija"
    )
    public JsonViewsPublic.TripAnswerWrapper saveOrder(@RequestBody JsonViewsPublic.Trip trip, HttpServletResponse response) throws IOException {
        try {
            var tripAnswerWrapper = new JsonViewsPublic.TripAnswerWrapper();

            if (trip.getSellerId() == null) {
                throw new Exception("Wrong param sellerId");
            }

            if (trip.getTripRefId() == null) {
                throw new Exception("Wrong param tripRefId");
            }

            var tripRefId = Long.valueOf(trip.getSellerId() + "" + trip.getTripRefId());
            var tripDB = tripService.getByTripRefId(tripRefId);
            if (tripDB.isEmpty()) {
                var newOrder = new Order();
                if (trip.getClientId() == null) {
                    throw new Exception("Wrong param clientId");
                }

                newOrder.setSellerId(trip.getSellerId());
                newOrder.setClientId(trip.getClientId());

                var newTrip = new Trip();
                newOrder.getTrips().add(newTrip);

                newTrip.setTripRefId(tripRefId);
                newTrip.setOrder(newOrder);

                if (trip.getTickets().isEmpty()) {
                    throw new Exception("Wrong param tickets");
                }

                for (var ticket : trip.getTickets()) {
                    var newTicket = new Ticket();

                    if (ticket.getStartStopId() == null) {
                        throw new Exception("Wrong param startStopId");
                    }

                    if (ticket.getEndStopId() == null) {
                        throw new Exception("Wrong param endStopId");
                    }

                    if (ticket.getPrice() == null) {
                        throw new Exception("Wrong param price");
                    }

                    if (ticket.getStartDateTime() == null) {
                        throw new Exception("Wrong param startDateTime");
                    }

                    if (ticket.getTicketRefId() == null) {
                        throw new Exception("Wrong param ticketRefId");
                    }

                    var ticketRefId = trip.getSellerId() + "" + ticket.getTicketRefId();
                    var tripStartStation = stationService.get(ticket.getStartStopId());
                    var tripStopStation = stationService.get(ticket.getEndStopId());
                    newTicket.setStartStation(tripStartStation);
                    newTicket.setStopStation(tripStopStation);

                    newTicket.setTicketRefId(ticketRefId);
                    newTicket.setPrice(ticket.getPrice());
                    newTicket.setTrip(newTrip);
                    newTicket.setFromRiga(ticket.getFromRiga());

                    if (ticket.getTicketTypeId() == null) {
                        throw new Exception("Wrong param ticketTypeId");
                    }

                    var ticketTypeOpt = ticketTypeService.getOptional(ticket.getTicketTypeId());
                    if (ticketTypeOpt.isEmpty()) {
                        throw new Exception("TicketType with ID: " + ticket.getTicketTypeId() + " doesn't exist");
                    }

                    var ticketType = ticketTypeOpt.get();
                    newTicket.setTicketType(ticketType);
                    newTicket.setName(ticketType.getNameLv());
                    newTicket.setIsRoundTrip(ticketType.getIsBack());

                    if (newTicket.getTicketType().getType() == TicketSubType.Time
                            || (newTicket.getTicketType().getType() == TicketSubType.Special && newTicket.getTicketType().getSpecialType() == TicketSpecialType.Riga)) {
                        if (trip.getTickets().size() == 2) {
                            var startStation = stationService.getOptional(trip.getTickets().get(0).getStartStopId());
                            var stopStation = stationService.getOptional(trip.getTickets().get(1).getEndStopId());
                            if (startStation.isPresent() && stopStation.isPresent()) {
                                if (StringUtils.isNotBlank(startStation.get().getZone()) && StringUtils.isNotBlank(stopStation.get().getZone())) {
                                    newTicket.setCodeType(5L);
                                } else {
                                    newTicket.setCodeType(6L);
                                }
                            }
                        } else {
                            if (StringUtils.isNotBlank(newTicket.getStartStation().getZone()) && StringUtils.isNotBlank(newTicket.getStopStation().getZone())) {
                                newTicket.setCodeType(5L);
                            } else {
                                newTicket.setCodeType(6L);
                            }
                        }

                        if ((ticket.getStartDateTime().toLocalTime().equals(LocalTime.of(0, 0, 0))
                                || ticket.getStartDateTime().toLocalTime().isAfter(LocalTime.of(0, 0, 0)))
                                && ticket.getStartDateTime().toLocalTime().isBefore(LocalTime.of(3, 0, 0))) {
                            newTicket.setStartDateTime(ticket.getStartDateTime().minusDays(1).withHour(3).withMinute(0).withSecond(0));
                        } else {
                            newTicket.setStartDateTime(ticket.getStartDateTime().withHour(3).withMinute(0).withSecond(0));
                        }

                        if (newTicket.getTicketType().getType() == TicketSubType.Special && newTicket.getTicketType().getSpecialType() == TicketSpecialType.Riga) {
                            newTicket.setExpirationDateTime(newTicket.getStartDateTime().plusDays(1)
                                    .withHour(2).withMinute(59).withSecond(59));
                        } else {
                            newTicket.setExpirationDateTime(newTicket.getStartDateTime().plusDays(newTicket.getTicketType().getNumberOfDays())
                                    .withHour(2).withMinute(59).withSecond(59));
                        }

                        var lineOpt = lineService.getById(ticket.getLineId());
                        if (lineOpt.isEmpty()) {
                            throw new Exception("Line with ID: " + ticket.getLineId() + " doesn't exist");
                        }
                        newTicket.setLine(lineOpt.get());
                        newTicket.setRoute(null);
                        newTicket.setAdditionalRoute(null);
                    } else if (newTicket.getTicketType().getType() == TicketSubType.Standard || newTicket.getTicketType().getType() == TicketSubType.Special) {
                        if (ticket.getRouteId() == null) {
                            throw new Exception("Wrong param routeId");
                        }

                        if (trip.getTickets().size() == 2) {
                            var startStation = stationService.getOptional(trip.getTickets().get(0).getStartStopId());
                            var stopStation = stationService.getOptional(trip.getTickets().get(1).getEndStopId());
                            if (startStation.isPresent() && stopStation.isPresent()) {
                                if (StringUtils.isNotBlank(startStation.get().getZone()) && StringUtils.isNotBlank(stopStation.get().getZone())) {
                                    newTicket.setCodeType(3L);
                                } else {
                                    newTicket.setCodeType(4L);
                                }
                            }
                        } else {
                            if (StringUtils.isNotBlank(newTicket.getStartStation().getZone()) && StringUtils.isNotBlank(newTicket.getStopStation().getZone())) {
                                newTicket.setCodeType(3L);
                            } else {
                                newTicket.setCodeType(4L);
                            }
                        }

                        var routeOpt = routeService.getById(ticket.getRouteId());
                        if (routeOpt.isEmpty()) {
                            throw new Exception("Route with ID: " + ticket.getRouteId() + " doesn't exist");
                        }
                        newTicket.setStartDateTime(routeOpt.get().getRouteDate().atTime(routeOpt.get().getRouteTime()));
                        newTicket.setRoute(routeOpt.get());
                        newTicket.setLine(routeOpt.get().getLine());

                        // Iekļaut vilcienus 830 ja (Rīga - Sigulda); 845 ja (Sigulda - Rīga); 865 ja (Valmiera - Rīga)
                        var startStationId = tripStartStation.getId();
                        var endStationId = tripStopStation.getId();
                        if ((routeOpt.get().getRouteDate().isEqual(repairDateFrom) || routeOpt.get().getRouteDate().isAfter(repairDateFrom))
                                && (routeOpt.get().getRouteDate().isBefore(repairDateTill) || routeOpt.get().getRouteDate().isEqual(repairDateTill))) {
                            if (routeOpt.get().getNumber().equals("830")) {
                                if (startStationId.equals(1L)) {
                                    startStationId = 400L;
                                    newTicket.setStartStation(stationService.get(startStationId));
                                }
                            } else if (routeOpt.get().getNumber().equals("865")) {
                                if (endStationId.equals(1L)) {
                                    endStationId = 400L;
                                    newTicket.setStopStation(stationService.get(endStationId));
                                }
                            }
                        }
                        var finalStartStationId = startStationId;
                        var finalEndStationId = endStationId;

                        var tripRouteStartStationOpt = routeOpt.get().getStations().stream()
                                .filter(routeStation -> routeStation.getStation().getId().equals(finalStartStationId))
                                .findFirst();
                        if (tripRouteStartStationOpt.isEmpty()) {
                            throw new Exception("Station with ID: " + finalStartStationId + " doesn't exist in route with ID: " + routeOpt.get().getId());
                        }

                        LocalDateTime startDateTime;
                        if (routeOpt.get().getRouteTime().isAfter(tripRouteStartStationOpt.get().getTimeTo())) {
                            startDateTime = routeOpt.get().getRouteDate().plusDays(1).atTime(tripRouteStartStationOpt.get().getTimeTo());
                        } else {
                            startDateTime = routeOpt.get().getRouteDate().atTime(tripRouteStartStationOpt.get().getTimeTo());
                        }

                        Route additionalRoute;
                        if (ticket.getFromRiga()) {
                            additionalRoute = routeService.findAdditionalRouteFromRiga(startDateTime, finalStartStationId, finalEndStationId);
                        } else {
                            additionalRoute = routeService.findAdditionalRouteToRiga(startDateTime, finalStartStationId, finalEndStationId);
                        }

                        var routeLastStation = newTicket.getRoute().getStations().stream().max(Comparator.comparing(RouteStation::getSeq));
                        if (additionalRoute != null) {
                            newTicket.setAdditionalRoute(additionalRoute);

                            var additionalRouteLastStation = newTicket.getAdditionalRoute().getStations().stream().max(Comparator.comparing(RouteStation::getSeq));
                            if (routeLastStation.isPresent() && additionalRouteLastStation.isPresent()) {
                                LocalDateTime routeArrivalDateTime;
                                if (newTicket.getRoute().getRouteTime().isAfter(routeLastStation.get().getTimeTo())) {
                                    routeArrivalDateTime = newTicket.getRoute().getRouteDate().plusDays(1).atTime(routeLastStation.get().getTimeTo());
                                } else {
                                    routeArrivalDateTime = newTicket.getRoute().getRouteDate().atTime(routeLastStation.get().getTimeTo());
                                }

                                LocalDateTime additionalRouteArrivalDateTime;
                                if (newTicket.getAdditionalRoute().getRouteTime().isAfter(additionalRouteLastStation.get().getTimeTo())) {
                                    additionalRouteArrivalDateTime = newTicket.getAdditionalRoute().getRouteDate().plusDays(1).atTime(additionalRouteLastStation.get().getTimeTo());
                                } else {
                                    additionalRouteArrivalDateTime = newTicket.getAdditionalRoute().getRouteDate().atTime(additionalRouteLastStation.get().getTimeTo());
                                }

                                if (routeArrivalDateTime.isBefore(additionalRouteArrivalDateTime)) {
                                    newTicket.setExpirationDateTime(additionalRouteArrivalDateTime);
                                } else {
                                    newTicket.setExpirationDateTime(routeArrivalDateTime);
                                }
                            }
                        } else {
                            newTicket.setAdditionalRoute(null);

                            if (routeLastStation.isPresent()) {
                                if (newTicket.getRoute().getRouteTime().isAfter(routeLastStation.get().getTimeTo())) {
                                    newTicket.setExpirationDateTime(newTicket.getRoute().getRouteDate().plusDays(1).atTime(routeLastStation.get().getTimeTo()));
                                } else {
                                    newTicket.setExpirationDateTime(newTicket.getRoute().getRouteDate().atTime(routeLastStation.get().getTimeTo()));
                                }
                            }
                        }
                    }

                    var stationsInSameZone = false;
                    String startZone = null;
                    if (newTicket.getStartStation() != null && StringUtils.isNotBlank(newTicket.getStartStation().getZone())) {
                        if (ticket.getFromRiga()) {
                            if (StringUtils.isNotBlank(newTicket.getStartStation().getZone2())) {
                                startZone = newTicket.getStartStation().getZone2();
                            } else {
                                startZone = newTicket.getStartStation().getZone();
                            }
                        } else {
                            startZone = newTicket.getStartStation().getZone();
                        }
                    }

                    String stopZone = null;
                    if (newTicket.getStopStation() != null && StringUtils.isNotBlank(newTicket.getStopStation().getZone())) {
                        if (ticket.getFromRiga()) {
                            stopZone = newTicket.getStopStation().getZone();
                        } else {
                            if (StringUtils.isNotBlank(newTicket.getStopStation().getZone2())) {
                                stopZone = newTicket.getStopStation().getZone2();
                            } else {
                                stopZone = newTicket.getStopStation().getZone();
                            }
                        }
                    }

                    if (trip.getTickets().size() == 1 && StringUtils.isNotBlank(startZone) && startZone.equals(stopZone)) {
                        stationsInSameZone = true;
                    }

                    if (StringUtils.isNotBlank(startZone) && StringUtils.isNotBlank(stopZone)) {
                        LineStations firstLineStation;
                        if (ticket.getFromRiga()) {
                            if (StringUtils.isNotBlank(newTicket.getStartStation().getZone2())) {
                                firstLineStation = lineStationsService.getFirstStationByLineAndZone(newTicket.getLine().getId(), newTicket.getStartStation().getZone2());
                            } else {
                                firstLineStation = lineStationsService.getFirstStationByLineAndZone(newTicket.getLine().getId(), newTicket.getStartStation().getZone());
                            }
                        } else {
                            firstLineStation = lineStationsService.getLastStationByLineAndZone(newTicket.getLine().getId(), newTicket.getStartStation().getZone());
                        }

                        if (firstLineStation != null) {
                            newTicket.setValidFromStation(firstLineStation.getStation());
                        }

                        LineStations lastLineStation;
                        if (ticket.getFromRiga()) {
                            lastLineStation = lineStationsService.getLastStationByLineAndZone(newTicket.getLine().getId(), newTicket.getStopStation().getZone());
                        } else {
                            if (StringUtils.isNotBlank(newTicket.getStopStation().getZone2())) {
                                lastLineStation = lineStationsService.getFirstStationByLineAndZone(newTicket.getLine().getId(), newTicket.getStopStation().getZone2());
                            } else {
                                lastLineStation = lineStationsService.getFirstStationByLineAndZone(newTicket.getLine().getId(), newTicket.getStopStation().getZone());
                            }
                        }

                        if (lastLineStation != null) {
                            newTicket.setValidToStation(lastLineStation.getStation());
                        }
                    } else {
                        newTicket.setValidFromStation(newTicket.getStartStation());
                        newTicket.setValidToStation(newTicket.getStopStation());
                    }

                    var zoneTariff = ticketService.getZoneTariff(newTicket, stationsInSameZone);
                    if (StringUtils.isNotBlank(newTicket.getStartStation().getZone())
                            && StringUtils.isNotBlank(newTicket.getStopStation().getZone()) && zoneTariff == null) {
                        throw new Exception("ZoneTariff is mandatory for ticket in zones");
                    }
                    newTicket.setZoneTariff(zoneTariff);

                    newTrip.getTickets().add(newTicket);
                }

                var potentialRsTicketTypeOpt = ticketTypeService.getOptional(trip.getTickets().get(0).getTicketTypeId());
                if (potentialRsTicketTypeOpt.isEmpty()) {
                    throw new Exception("TicketType with ID: " + trip.getTickets().get(0).getTicketTypeId() + " doesn't exist");
                }
                if (potentialRsTicketTypeOpt.get().getType() == TicketSubType.Special
                        && potentialRsTicketTypeOpt.get().getSpecialType() == TicketSpecialType.Riga) {
                    var newRsTicket = new Ticket();
                    newRsTicket.setType(ViviType.RS);
                    newRsTicket.setName(potentialRsTicketTypeOpt.get().getNameLv());
                    newRsTicket.setTicketType(potentialRsTicketTypeOpt.get());
                    newRsTicket.setPrice(0.0);
                    newRsTicket.setIsRoundTrip(false);

                    if ((trip.getTickets().get(0).getStartDateTime().toLocalTime().equals(LocalTime.of(0, 0, 0))
                            || trip.getTickets().get(0).getStartDateTime().toLocalTime().isAfter(LocalTime.of(0, 0, 0)))
                            && trip.getTickets().get(0).getStartDateTime().toLocalTime().isBefore(LocalTime.of(3, 0, 0))) {
                        newRsTicket.setStartDateTime(trip.getTickets().get(0).getStartDateTime().minusDays(1).withHour(3).withMinute(0).withSecond(0));
                    } else {
                        newRsTicket.setStartDateTime(trip.getTickets().get(0).getStartDateTime().withHour(3).withMinute(0).withSecond(0));
                    }

                    newRsTicket.setExpirationDateTime(newRsTicket.getStartDateTime().plusDays(1)
                            .withHour(2).withMinute(59).withSecond(59));
                    newRsTicket.setTrip(newTrip);
                    newRsTicket.setCodeType(3L);
                    newRsTicket.setFromRiga(false);

                    newTrip.getTickets().add(newRsTicket);
                }

                try {
                    orderService.save(newOrder);
                } catch (DataIntegrityViolationException e) {
                    return null;
                }

                var surchargeDV = surchargeService.findSurchargeOutsideZone();
                for (var orderTrip : newOrder.getTrips()) {
                    var tripAnswer = new JsonViewsPublic.TripAnswerWrapper.TripAnswer();
                    tripAnswer.setStatus("NEW");
                    tripAnswer.setTripId(orderTrip.getId());

                    for (var tripTicket : orderTrip.getTickets()) {
                        if (tripTicket.getTicketType().getSpecialType() == TicketSpecialType.Jurmala) {
                            var specialTicket = new SpecialTicket();
                            specialTicket.setSeller("PV");
                            specialTicket.setTicket(tripTicket);
                            specialTicket.setStationFrom(tripTicket.getStartStation());
                            specialTicket.setStationTo(tripTicket.getStopStation());
                            specialTicket.setCardNumber(trip.getCardNo());
                            specialTicket.setDate(tripTicket.getRoute().getRouteDate());
                            specialTicket.setAddedDateTime(tripTicket.getPurchaseTime());
                            specialTicketRepository.save(specialTicket);
                        }

                        if (tripTicket.getType() == ViviType.PV) {
                            var ticketAnswer = new JsonViewsPublic.TripAnswerWrapper.TripAnswer.TicketAnswer(tripTicket.getCode(), tripTicket);
                            tripAnswer.getTickets().add(ticketAnswer);

                            // Tukuma līnijas remonta darbu periods
                            if (tripTicket.getTicketType().getSpecialType() == TicketSpecialType.Jurmala) {
                                var ticketDate = tripTicket.getStartDateTime().toLocalDate();

                                // Starp stacijām Priedaine – Dubulti (jūrmalniekiem)
                                var repairDateFrom = LocalDate.of(2025, 12, 5);
                                var repairDateTill = LocalDate.of(2026, 2, 27);
                                if ((ticketDate.equals(repairDateFrom) || ticketDate.isAfter(repairDateFrom))
                                        && ticketDate.isBefore(repairDateTill) || ticketDate.isEqual(repairDateTill)) {
                                    var stationFrom = tripTicket.getLine().getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(tripTicket.getStartStation().getId())).findFirst();
                                    var stationTo = tripTicket.getLine().getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(tripTicket.getStopStation().getId())).findFirst();
                                    var repairStationFrom = tripTicket.getLine().getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(358L)).findFirst();
                                    var repairStationTo = tripTicket.getLine().getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(252L)).findFirst();
                                    if (stationFrom.isPresent() && stationTo.isPresent() && repairStationFrom.isPresent() && repairStationTo.isPresent()) {
                                        if (stationFrom.get().getSeq() < stationTo.get().getSeq()) {
                                            if (repairStationFrom.get().getSeq() <= stationFrom.get().getSeq() && stationTo.get().getSeq() <= repairStationTo.get().getSeq()) {
                                                ticketValidationEventRepository.save(new TicketValidationEvent(tripTicket.getId(), tripTicket.getCode(), tripTicket.getTicketType().getId(), tripTicket.getExpirationDateTime(), null, Platform.PV));
                                            }
                                        } else {
                                            if (repairStationFrom.get().getSeq() <= stationTo.get().getSeq() && stationFrom.get().getSeq() <= repairStationTo.get().getSeq()) {
                                                ticketValidationEventRepository.save(new TicketValidationEvent(tripTicket.getId(), tripTicket.getCode(), tripTicket.getTicketType().getId(), tripTicket.getExpirationDateTime(), null, Platform.PV));
                                            }
                                        }
                                    }
                                }

                                // Starp stacijām Zolitūde – Dubulti (jūrmalniekiem)
                                repairDateFrom = LocalDate.of(2026, 2, 28);
                                repairDateTill = LocalDate.of(2026, 4, 11);
                                if ((ticketDate.equals(repairDateFrom) || ticketDate.isAfter(repairDateFrom))
                                        && ticketDate.isBefore(repairDateTill) || ticketDate.isEqual(repairDateTill)) {
                                    var stationFrom = tripTicket.getLine().getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(tripTicket.getStartStation().getId())).findFirst();
                                    var stationTo = tripTicket.getLine().getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(tripTicket.getStopStation().getId())).findFirst();
                                    var repairStationFrom = tripTicket.getLine().getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(392L)).findFirst();
                                    var repairStationTo = tripTicket.getLine().getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(252L)).findFirst();
                                    if (stationFrom.isPresent() && stationTo.isPresent() && repairStationFrom.isPresent() && repairStationTo.isPresent()) {
                                        if (stationFrom.get().getSeq() < stationTo.get().getSeq()) {
                                            if (repairStationFrom.get().getSeq() <= stationFrom.get().getSeq() && stationTo.get().getSeq() <= repairStationTo.get().getSeq()) {
                                                ticketValidationEventRepository.save(new TicketValidationEvent(tripTicket.getId(), tripTicket.getCode(), tripTicket.getTicketType().getId(), tripTicket.getExpirationDateTime(), null, Platform.PV));
                                            }
                                        } else {
                                            if (repairStationFrom.get().getSeq() <= stationTo.get().getSeq() && stationFrom.get().getSeq() <= repairStationTo.get().getSeq()) {
                                                ticketValidationEventRepository.save(new TicketValidationEvent(tripTicket.getId(), tripTicket.getCode(), tripTicket.getTicketType().getId(), tripTicket.getExpirationDateTime(), null, Platform.PV));
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (tripTicket.getType() == ViviType.RS) {
                            try {
                                var transaction = rsService.transactionRegistration(tripTicket.getStartDateTime(), tripTicket.getExpirationDateTime());
                                if (transaction.has("error")) {
                                    throw new Exception(transaction.getString("error"));
                                }
                                var transactionId = transaction.getString("id");

                                var tickets = rsService.usersTickets(transactionId);
                                if (tickets.isEmpty()) {
                                    throw new Exception("User RS tickets doesn't exist");
                                }
                                if (((JSONObject) tickets.get(0)).has("error")) {
                                    throw new Exception(((JSONObject) tickets.get(0)).getString("error"));
                                }
                                var rsTicket = ((JSONObject) tickets.get(0));

                                var code = rsTicket.getString("id");
                                var ticketTypeId = rsTicket.getString("type_id");
                                var purchaseTime = rsTicket.getInt("purchase_time");
                                var batchNumber = rsTicket.getInt("batch_number");
                                var signedIds = rsTicket.getString("signed_ids");

                                var newRsTicket = new RSTicket();
                                newRsTicket.setTicket(tripTicket);
                                newRsTicket.setTicketCode(code);
                                newRsTicket.setTicketTypeId(ticketTypeId);
                                newRsTicket.setPurchasedTime(purchaseTime);
                                newRsTicket.setTicketBatchNumber(batchNumber);
                                newRsTicket.setTicketSignature(signedIds);
                                rsTicketRepository.save(newRsTicket);

                                tripTicket.setCode(code);
                                var ticketAnswer = new JsonViewsPublic.TripAnswerWrapper.TripAnswer.TicketAnswer(code, tripTicket);
                                tripAnswer.getTickets().add(ticketAnswer);
                            } catch (Exception e) {
                                LOGGER.debug("Error: ", e);
                                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                                response.getWriter().print(e.getMessage());
                                return null;
                            }
                        }

                        if (tripTicket.getRoute() != null) {
                            var ticketRoute = tripTicket.getRoute();

                            ticketRoute.getDiscounts().stream()
                                    .filter(routeDiscount -> routeDiscount.getDiscount().getIsActive())
                                    .forEach(routeDiscount -> {
                                        var discount = routeDiscount.getDiscount();
                                        tripTicket.getPriceAdjustments().add(new TicketPriceAdjustment(discount.getName(), discount.getValue(), discount.getCode(), tripTicket, PriceAdjustmentType.DISCOUNT));
                                    });

                            ticketRoute.getSurcharges().stream()
                                    .filter(routeSurcharge -> routeSurcharge.getSurcharge().getIsActive())
                                    .forEach(routeSurcharge -> {
                                        var surcharge = routeSurcharge.getSurcharge();
                                        tripTicket.getPriceAdjustments().add(new TicketPriceAdjustment(surcharge.getName(), surcharge.getValue(), surcharge.getCode(), tripTicket, PriceAdjustmentType.SURCHARGE));
                                    });
                        } else if (tripTicket.getTicketType().getType() == TicketSubType.Time) {
                            if ((StringUtils.isBlank(tripTicket.getStartStation().getZone()) || StringUtils.isBlank(tripTicket.getStopStation().getZone())) && surchargeDV.isPresent()) {
                                tripTicket.getPriceAdjustments().add(new TicketPriceAdjustment(surchargeDV.get().getName(), surchargeDV.get().getValue(), surchargeDV.get().getCode(), tripTicket, PriceAdjustmentType.SURCHARGE));
                            }
                        }
                        ticketService.save(tripTicket);
                    }
                    tripAnswerWrapper.getTrips().add(tripAnswer);
                }
                return tripAnswerWrapper;
            }

            var tripAnswer = new JsonViewsPublic.TripAnswerWrapper.TripAnswer();
            tripAnswer.setStatus("EXISTING");
            tripAnswer.setTripId(tripDB.get().getId());
            for (var ticket : tripDB.get().getTickets()) {
                if (StringUtils.isNotBlank(ticket.getCode())) {
                    var ticketAnswer = new JsonViewsPublic.TripAnswerWrapper.TripAnswer.TicketAnswer(ticket.getCode(), ticket);
                    tripAnswer.getTickets().add(ticketAnswer);
                } else {
                    if (ticket.getType() == ViviType.RS) {
                        try {
                            var transaction = rsService.transactionRegistration(ticket.getStartDateTime(), ticket.getExpirationDateTime());
                            if (transaction.has("error")) {
                                throw new Exception(transaction.getString("error"));
                            }
                            var transactionId = transaction.getString("id");

                            var tickets = rsService.usersTickets(transactionId);
                            if (tickets.isEmpty()) {
                                throw new Exception("User RS tickets doesn't exist");
                            }
                            if (((JSONObject) tickets.get(0)).has("error")) {
                                throw new Exception(((JSONObject) tickets.get(0)).getString("error"));
                            }
                            var rsTicket = ((JSONObject) tickets.get(0));

                            var code = rsTicket.getString("id");
                            var ticketTypeId = rsTicket.getString("type_id");
                            var purchaseTime = rsTicket.getInt("purchase_time");
                            var batchNumber = rsTicket.getInt("batch_number");
                            var signedIds = rsTicket.getString("signed_ids");

                            var newRsTicket = new RSTicket();
                            newRsTicket.setTicket(ticket);
                            newRsTicket.setTicketCode(code);
                            newRsTicket.setTicketTypeId(ticketTypeId);
                            newRsTicket.setPurchasedTime(purchaseTime);
                            newRsTicket.setTicketBatchNumber(batchNumber);
                            newRsTicket.setTicketSignature(signedIds);
                            rsTicketRepository.save(newRsTicket);

                            ticket.setCode(code);
                            var ticketAnswer = new JsonViewsPublic.TripAnswerWrapper.TripAnswer.TicketAnswer(code, ticket);
                            tripAnswer.getTickets().add(ticketAnswer);
                        } catch (Exception e) {
                            LOGGER.debug("Error: ", e);
                            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                            response.getWriter().print(e.getMessage());
                            return null;
                        }
                    }
                }
            }
            tripAnswerWrapper.getTrips().add(tripAnswer);
            return tripAnswerWrapper;
        } catch (Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    @GetMapping(value = "/gettickets/{clientId}")
    @Operation(
            summary = "Lietotāja biļetes"
    )
    public List<JsonViewsPublic.Trip> getTrips(@PathVariable Long clientId, HttpServletResponse response) throws IOException {
        try {
            var result = new ArrayList<JsonViewsPublic.Trip>();
            var trips = tripService.getByClientId(clientId);
            trips.forEach(trip -> result.add(new JsonViewsPublic.Trip(trip)));

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    @GetMapping(value = "/ticketprice")
    @Operation(
            summary = "Biļešu tipu cenas"
    )
    public JsonViewsPublic.TicketTypePrices getRoutePrices(@RequestParam Long routeID, @RequestParam Long startStopId, @RequestParam Long endStopId,
                                                           @RequestParam(required = false) Long routeID2, @RequestParam(required = false) Long startStopID2, @RequestParam(required = false) Long endStopID2,
                                                           @RequestParam(required = false) String cardNo, @RequestParam(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date,
                                                           HttpServletResponse response) throws IOException {
        try {
            if (routeID == null || startStopId == null || endStopId == null) {
                throw new Exception("Wrong params from or to");
            }

            var result = new JsonViewsPublic.TicketTypePrices();
            var fromRoute = routeService.get(routeID);
            var crossStation = stationService.get(endStopId);
            var startStation = stationService.get(startStopId);

            // Iekļaut vilcienus 830 ja (Rīga - Sigulda); 845 ja (Sigulda - Rīga); 865 ja (Valmiera - Rīga)
            var startStationId = startStation.getId();
            var endStationId = crossStation.getId();
            if ((date.isEqual(repairDateFrom) || date.isAfter(repairDateFrom))
                    && (date.isBefore(repairDateTill) || date.isEqual(repairDateTill))) {
                if (fromRoute.getNumber().equals("830")) {
                    if (startStationId.equals(1L)) {
                        startStationId = 400L;
                    }
                } else if (fromRoute.getNumber().equals("865")) {
                    if (endStationId.equals(1L)) {
                        endStationId = 400L;
                    }
                }
            }

            var firstPreSurcharge = routeService.preSurcharge(fromRoute, startStationId, endStationId);
            var firstPostSurcharge = routeService.postSurcharge(fromRoute);
            var isSecondRoute = routeID2 != null && startStopID2 != null && endStopID2 != null;
            var onDate = fromRoute.getRouteDate();

            if (isSecondRoute) {
                var toRoute = routeService.get(routeID2);
                var endStation = stationService.get(endStopID2);
                var secondPreSurcharge = routeService.preSurcharge(toRoute, crossStation.getId(), endStation.getId());
                var secondPostSurcharge = routeService.postSurcharge(toRoute);
                var startInZone = StringUtils.isNotBlank(startStation.getZone());
                var endInZone = StringUtils.isNotBlank(endStation.getZone());
                var applyWebDiscount = fromRoute.applyWebDiscount() && toRoute.applyWebDiscount();
                var fromFreeBus = startStation.getFreeBus() || crossStation.getFreeBus();
                var toFreeBus = crossStation.getFreeBus() || endStation.getFreeBus();
                var isStartZoneA = startStation.getZone() != null && startStation.getZone().equals("A");
                var isEndZoneA = endStation.getZone() != null && endStation.getZone().equals("A");
                var secondPriceConstant = secondPriceConstantService.findDefault();

                var firstHalfTripTickets = new ArrayList<JsonViewsPublic.TicketTypePrices.TicketType>();
                var secondHalfTripTickets = new ArrayList<JsonViewsPublic.TicketTypePrices.TicketType>();
                var firstHalfRsTripTickets = new ArrayList<JsonViewsPublic.TicketTypePrices.TicketType>();
                var secondHalfRsTripTickets = new ArrayList<JsonViewsPublic.TicketTypePrices.TicketType>();

                List<TicketType> ticketTypes;
                if (startInZone && endInZone) {
                    if (isStartZoneA && isEndZoneA) {
                        ticketTypes = ticketTypeService.findAllTwoLineTicketsInZoneExcludeLTPlusRS_TicketPrice(Formats.format(onDate));
                    } else {
                        ticketTypes = ticketTypeService.findAllTwoLineTicketsInZoneExcludeLT_TicketPrice(Formats.format(onDate));
                    }
                } else {
                    ticketTypes = ticketTypeService.findAllTwoLineTicketsOutZoneExcludeLT_TicketPrice(Formats.format(onDate));
                }

                for (var ticketType : ticketTypes) {
                    if (ticketType.getType() == TicketSubType.Special && ticketType.getSpecialType() == TicketSpecialType.Riga) {
                        firstHalfRsTripTickets.add(new JsonViewsPublic.TicketTypePrices.TicketType(ticketType, ticketType.getPrice(), ticketType.getPrice(), 0.0, 0));
                        secondHalfRsTripTickets.add(new JsonViewsPublic.TicketTypePrices.TicketType(ticketType, 0.00, 0.00, 0.00, 0));
                    } else {
                        var firstHalfPrice = priceMatrixService.getPricesBetweenStations(startStation, crossStation).getPrice();
                        var secondHalfPrice = priceMatrixService.getPricesBetweenStations(crossStation, endStation).getPrice();
                        if (secondPriceConstant.isPresent()) {
                            secondHalfPrice = BigDecimal.valueOf(secondHalfPrice).add(BigDecimal.valueOf(secondPriceConstant.get().getValue())).doubleValue();
                        }

                        var firstHalfDiscount = new AtomicDouble();
                        var firstHalfWebDiscount = new AtomicDouble();
                        var secondHalfDiscount = new AtomicDouble();
                        var secondHalfWebDiscount = new AtomicDouble();
                        var numberOfDays = new AtomicInteger();
                        var firstHalfPriceResult = new AtomicDouble();
                        var secondHalfPriceResult = new AtomicDouble();
                        var finalFirstHalfPriceResult = new AtomicDouble();
                        var finalSecondHalfPriceResult = new AtomicDouble();

                        if (startInZone || endInZone) {
                            priceMatrixService.getRouteFinalPrices(fromRoute, ticketType,
                                    firstHalfDiscount, firstHalfWebDiscount, numberOfDays,
                                    firstHalfPrice, firstPreSurcharge, firstPostSurcharge,
                                    secondHalfPrice, secondPreSurcharge,
                                    applyWebDiscount, true,
                                    firstHalfPriceResult, finalFirstHalfPriceResult);
                            priceMatrixService.getRouteFinalPrices(toRoute, ticketType,
                                    secondHalfDiscount, secondHalfWebDiscount, numberOfDays,
                                    secondHalfPrice, secondPreSurcharge, secondPostSurcharge,
                                    firstHalfPrice, firstPreSurcharge,
                                    applyWebDiscount, true,
                                    secondHalfPriceResult, finalSecondHalfPriceResult);
                        } else {
                            priceMatrixService.getRouteFinalPrices(fromRoute, ticketType,
                                    firstHalfDiscount, firstHalfWebDiscount, numberOfDays,
                                    firstHalfPrice, firstPreSurcharge, firstPostSurcharge,
                                    null, null,
                                    fromRoute.applyWebDiscount(), true,
                                    firstHalfPriceResult, finalFirstHalfPriceResult);
                            priceMatrixService.getRouteFinalPrices(toRoute, ticketType,
                                    secondHalfDiscount, secondHalfWebDiscount, numberOfDays,
                                    secondHalfPrice, secondPreSurcharge, secondPostSurcharge,
                                    null, null,
                                    toRoute.applyWebDiscount(), true,
                                    secondHalfPriceResult, finalSecondHalfPriceResult);
                        }

                        if (ticketType.getIsBaggage()) {
                            var firstHalfBaggage = BigDecimal.valueOf(finalFirstHalfPriceResult.get());
                            var secondHalfBaggage = BigDecimal.valueOf(finalSecondHalfPriceResult.get());
                            var fullPrice = firstHalfBaggage.add(secondHalfBaggage);
                            var fullPriceRounded = fullPrice.setScale(1, RoundingMode.HALF_UP);

                            var firstHalfProportion = firstHalfBaggage.divide(fullPrice, 8, RoundingMode.HALF_UP);
                            var firstHalfCorrectPrice = fullPriceRounded.multiply(firstHalfProportion);
                            var secondHalfCorrectPrice = fullPriceRounded.subtract(firstHalfCorrectPrice);

                            // round to 1 decimal place
                            finalFirstHalfPriceResult.set(firstHalfCorrectPrice.setScale(1, RoundingMode.HALF_UP).doubleValue());
                            finalSecondHalfPriceResult.set(secondHalfCorrectPrice.setScale(1, RoundingMode.HALF_UP).doubleValue());
                        }

                        firstHalfTripTickets.add(new JsonViewsPublic.TicketTypePrices.TicketType(ticketType, finalFirstHalfPriceResult.get(), firstHalfPriceResult.get(), firstHalfWebDiscount.get(), numberOfDays.get()));
                        secondHalfTripTickets.add(new JsonViewsPublic.TicketTypePrices.TicketType(ticketType, finalSecondHalfPriceResult.get(), secondHalfPriceResult.get(), secondHalfWebDiscount.get(), numberOfDays.get()));
                    }
                }
                firstHalfTripTickets.addAll(firstHalfRsTripTickets);
                secondHalfTripTickets.addAll(secondHalfRsTripTickets);
                result.getTripPrice().add(new JsonViewsPublic.TicketTypePrices.TripPrice(fromRoute.getId(), startStation.getId(), crossStation.getId(), fromFreeBus, firstHalfTripTickets));
                result.getTripPrice().add(new JsonViewsPublic.TicketTypePrices.TripPrice(toRoute.getId(), crossStation.getId(), endStation.getId(), toFreeBus, secondHalfTripTickets));
            } else {
                var applyWebDiscount = fromRoute.applyWebDiscount();
                var freeBus = startStation.getFreeBus() || crossStation.getFreeBus();
                var isStartZoneA = startStation.getZone() != null && startStation.getZone().equals("A");
                var isEndZoneA = crossStation.getZone() != null && crossStation.getZone().equals("A");

                List<TicketType> ticketTypes;
                if (stationService.isJurmalaInRange(startStopId, endStopId)) {
                    var card = cardNo != null && !cardNo.trim().isBlank() ? cardRepository.findByCardNumber(cardNo) : null;
                    if (card == null) {
                        ticketTypes = isStartZoneA && isEndZoneA
                                ? ticketTypeService.findAllNotSpecialExcludeLTPlusRS_TicketPrice(Formats.format(onDate))
                                : ticketTypeService.findAllNotSpecialExcludeLT_TicketPrice(Formats.format(onDate));
                    } else {
                        if (card.getStatus() == 1 || card.getStatus() == 2) {
                            ticketTypes = isStartZoneA && isEndZoneA
                                    ? ticketTypeService.findAllNotSpecialExcludeLTPlusRS_TicketPrice(Formats.format(onDate))
                                    : ticketTypeService.findAllNotSpecialExcludeLT_TicketPrice(Formats.format(onDate));
                        } else {
                            if (card.getCardNumber().equals("1234567890")) { //TODO noņemt pēc testiem!!!
                                ticketTypes = isStartZoneA && isEndZoneA
                                        ? ticketTypeService.findAllActiveExcludeLTPlusRS_TicketPrice(Formats.format(onDate))
                                        : ticketTypeService.findAllActiveExcludeLT_TicketPrice(Formats.format(onDate));
                            } else {
                                if (date != null) {
                                    List<SpecialTicket> specialTicket = specialTicketRepository.findAllByCardNumberAndDate(card.getCardNumber(), date);
                                    if (specialTicket.size() > 1) {
                                        ticketTypes = isStartZoneA && isEndZoneA
                                                ? ticketTypeService.findAllNotSpecialExcludeLTPlusRS_TicketPrice(Formats.format(onDate))
                                                : ticketTypeService.findAllNotSpecialExcludeLT_TicketPrice(Formats.format(onDate));
                                    } else {
                                        ticketTypes = isStartZoneA && isEndZoneA
                                                ? ticketTypeService.findAllActiveExcludeLTPlusRS_TicketPrice(Formats.format(onDate))
                                                : ticketTypeService.findAllActiveExcludeLT_TicketPrice(Formats.format(onDate));
                                    }
                                } else {
                                    ticketTypes = isStartZoneA && isEndZoneA
                                            ? ticketTypeService.findAllNotSpecialExcludeLTPlusRS_TicketPrice(Formats.format(onDate))
                                            : ticketTypeService.findAllNotSpecialExcludeLT_TicketPrice(Formats.format(onDate));
                                }
                            }
                        }
                    }
                } else {
                    if (fromRoute.getIsRouteLT()) {
                        if (isStartZoneA && isEndZoneA) {
                            ticketTypes = ticketTypeService.findAllForLTRouteCasePlusRS_TicketPrice(Formats.format(onDate));
                        } else {
                            ticketTypes = ticketTypeService.findAllForLTRouteCase_TicketPrice(Formats.format(onDate));
                        }
                    } else {
                        if (isStartZoneA && isEndZoneA) {
                            ticketTypes = ticketTypeService.findAllNotSpecialExcludeLTPlusRS_TicketPrice(Formats.format(onDate));
                        } else {
                            ticketTypes = ticketTypeService.findAllNotSpecialExcludeLT_TicketPrice(Formats.format(onDate));
                        }
                    }
                }

                var price = priceMatrixService.getPricesBetweenStations(startStation, crossStation).getPrice();
                var numberOfDays = new AtomicInteger();
                var discount = new AtomicDouble();
                var webDiscount = new AtomicDouble();
                var priceResult = new AtomicDouble();
                var finalPriceResult = new AtomicDouble();

                var tripTickets = new ArrayList<JsonViewsPublic.TicketTypePrices.TicketType>();
                var rsTripTickets = new ArrayList<JsonViewsPublic.TicketTypePrices.TicketType>();
                for (var ticketType : ticketTypes) {
                    if (ticketType.getType() == TicketSubType.Special && ticketType.getSpecialType() == TicketSpecialType.Riga) {
                        rsTripTickets.add(new JsonViewsPublic.TicketTypePrices.TicketType(ticketType, ticketType.getPrice(), ticketType.getPrice(), 0.00, 0));
                    } else {
                        priceMatrixService.getRouteFinalPrices(fromRoute, ticketType,
                                discount, webDiscount, numberOfDays,
                                price, firstPreSurcharge, firstPostSurcharge,
                                null, null,
                                applyWebDiscount, false,
                                priceResult, finalPriceResult);

                        if (ticketType.getIsBaggage()) {
                            // round to 1 decimal place
                            finalPriceResult.set(BigDecimal.valueOf(finalPriceResult.get()).setScale(1, RoundingMode.HALF_UP).doubleValue());
                        }

                        tripTickets.add(new JsonViewsPublic.TicketTypePrices.TicketType(ticketType, finalPriceResult.get(), priceResult.get(), webDiscount.get(), numberOfDays.get()));
                    }
                }
                tripTickets.addAll(rsTripTickets);
                result.getTripPrice().add(new JsonViewsPublic.TicketTypePrices.TripPrice(fromRoute.getId(), startStation.getId(), crossStation.getId(), freeBus, tripTickets));
            }

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    @PostMapping(value = "/trip-cancellation")
    @Operation(
            summary = "Atcelt ceļojumu"
    )
    public JsonViewsPublic.Answer cancelTrip(@RequestBody JsonViewsPublic.TripCancellationRequest request,
                                             HttpServletResponse response) throws IOException {
        try {
            if (request == null) {
                throw new Exception("Wrong param request");
            }
            var result = refundTicketInfoService.cancelTrip(request.getTripId(), request.getRefundTickets());
            return new JsonViewsPublic.Answer(result);
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

}
