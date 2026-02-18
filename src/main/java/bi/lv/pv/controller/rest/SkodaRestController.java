package bi.lv.pv.controller.rest;

import bi.lv.pv.model.Platform;
import bi.lv.pv.model.line.LineStations;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.ticket.*;
import bi.lv.pv.repository.*;
import bi.lv.pv.service.ATDTicketService;
import bi.lv.pv.service.PhysicalTicketService;
import bi.lv.pv.service.RouteService;
import bi.lv.pv.utils.Utils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

@Tag(name = "Skoda", description = "Škoda servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class SkodaRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(SkodaRestController.class);

    @Autowired
    private RouteService routeService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private ATDTicketService atdTicketService;

    @Autowired
    private PhysicalTicketService physicalTicketService;

    @Autowired
    private StationRepository stationRepository;

    @Autowired
    private ZoneTariffRepository zoneTariffRepository;

    @Autowired
    private LineRepository lineRepository;

    @Autowired
    private TicketValidationEventRepository ticketValidationEventRepository;

    @Autowired
    private TicketTypeRepository ticketTypeRepository;

    //SKODA - return stations in route
    @GetMapping(value = "/routeStations")
    @Operation(
            summary = "Škoda reisa stacijas"
    )
    public List<JsonViewsPublic.RouteStation> routeStations(@RequestParam String routeNo,
                                                            @RequestParam(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date) {
        var result = new ArrayList<JsonViewsPublic.RouteStation>();
        if (date == null) {
            date = LocalDate.now(ZoneId.of("Europe/Riga"));
        }

        var route = routeService.findCombinedRouteByDateAndNumber(date, routeNo);
        if (route != null) {
            var prevTime = new AtomicReference<LocalTime>();
            var tripStationDate = new AtomicReference<>(route.getRouteDate());
            route.getStations().forEach(tripStation -> {
                if (prevTime.get() != null && prevTime.get().isAfter(tripStation.getTimeFrom())) {
                    tripStationDate.set(tripStationDate.get().plusDays(1));
                }

                result.add(new JsonViewsPublic.RouteStation(tripStation, tripStationDate.get()));
                prevTime.set(tripStation.getTimeFrom());
            });
        }

        return result;
    }

    //SKODA - return valid tickets in current train
    @GetMapping(value = "/routeTickets")
    @Operation(
            summary = "Škoda reisa biļetes"
    )
    public JsonViewsPublic.RouteTicketWrapper routeTickets(@RequestParam String routeNo,
                                                           @RequestParam(required = false) Long syncTimeStamp,
                                                           HttpServletResponse response) throws IOException {
        try {
            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));

            LocalDate routeDate;
            if ((currentDateTime.toLocalTime().equals(LocalTime.of(0, 0, 0))
                    || currentDateTime.toLocalTime().isAfter(LocalTime.of(0, 0, 0)))
                    && currentDateTime.toLocalTime().isBefore(LocalTime.of(3, 0, 0))) {
                routeDate = currentDateTime.toLocalDate().minusDays(1);
            } else {
                routeDate = currentDateTime.toLocalDate();
            }

            var newTickets = new ArrayList<Ticket>();
            var newATDTickets = new ArrayList<ATDTicket>();
            var newPhysicalTickets = new ArrayList<PhysicalTicket>();

            var route = routeService.findByRouteDateAndNumber(routeDate, routeNo.trim());
            if (route == null) {
                route = routeService.findByRouteDateAndPartialNumber(routeDate, routeNo.trim());
                if (route == null) {
                    throw new Exception("Route with No. " + routeNo + " on " + routeDate + " doesn't exist");
                }
            }

            var fromRiga = routeService.isFromRiga(route.getLine(), route.getStationFrom().getId(), route.getStationTo().getId());
            if (syncTimeStamp == null) {
                var startTime = System.currentTimeMillis();
                newTickets.addAll(ticketRepository.findStandardTicketsByRouteNumber(route.getNumber(), route.getRouteDate()));
                var duration = System.currentTimeMillis() - startTime;
                LOGGER.debug("RouteNo: " + route.getNumber() + " - loaded PV (standard) tickets in " + duration + "ms");

                var routeDateTime = route.getRouteDate().atTime(route.getRouteTime());
                var lineId = route.getLine() != null ? route.getLine().getId() : 0L;

                startTime = System.currentTimeMillis();
                newTickets.addAll(ticketRepository.findSubscriptionTickets(routeDateTime, lineId));
                duration = System.currentTimeMillis() - startTime;
                LOGGER.debug("RouteNo: " + route.getNumber() + " - loaded PV (subscription) tickets in " + duration + "ms");

                startTime = System.currentTimeMillis();
                newATDTickets.addAll(atdTicketService.findATDTickets(route.getNumber(), route.getRouteDate(), currentDateTime, fromRiga));
                duration = System.currentTimeMillis() - startTime;
                LOGGER.debug("RouteNo: " + route.getNumber() + " - loaded ATD tickets in " + duration + "ms");

                startTime = System.currentTimeMillis();
                newPhysicalTickets.addAll(physicalTicketService.findPhysicalTickets(route.getNumber(), route.getRouteDate(), currentDateTime, fromRiga));
                duration = System.currentTimeMillis() - startTime;
                LOGGER.debug("RouteNo: " + route.getNumber() + " - loaded Paper tickets in " + duration + "ms");
            } else {
                var syncDateTime = Utils.epochSecondToLocalDateTime(syncTimeStamp);

                var startTime = System.currentTimeMillis();
                newTickets.addAll(ticketRepository.findStandardTicketsByRouteNumber(route.getNumber(), route.getRouteDate(), syncDateTime));
                var duration = System.currentTimeMillis() - startTime;
                LOGGER.debug("RouteNo: " + route.getNumber() + " - loaded PV (standard) tickets in " + duration + "ms");

                var routeDateTime = route.getRouteDate().atTime(route.getRouteTime());
                var lineId = route.getLine() != null ? route.getLine().getId() : 0L;

                startTime = System.currentTimeMillis();
                newTickets.addAll(ticketRepository.findSubscriptionTickets(routeDateTime, lineId, syncDateTime));
                duration = System.currentTimeMillis() - startTime;
                LOGGER.debug("RouteNo: " + route.getNumber() + " - loaded PV (subscription) tickets in " + duration + "ms");

                startTime = System.currentTimeMillis();
                newATDTickets.addAll(atdTicketService.findATDTickets(route.getNumber(), route.getRouteDate(), currentDateTime, fromRiga, syncDateTime));
                duration = System.currentTimeMillis() - startTime;
                LOGGER.debug("RouteNo: " + route.getNumber() + " - loaded ATD tickets in " + duration + "ms");

                startTime = System.currentTimeMillis();
                newPhysicalTickets.addAll(physicalTicketService.findPhysicalTickets(route.getNumber(), route.getRouteDate(), currentDateTime, fromRiga, syncDateTime));
                duration = System.currentTimeMillis() - startTime;
                LOGGER.debug("RouteNo: " + route.getNumber() + " - loaded Paper tickets in " + duration + "ms");
            }

            syncTimeStamp = Utils.localDateTimeToEpochSecond(currentDateTime);

            return new JsonViewsPublic.RouteTicketWrapper(newTickets, newATDTickets, newPhysicalTickets, fromRiga, syncTimeStamp);
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //SKODA - 3rd party sends in paper tickets
    @PostMapping(value = "/addPhysicalTicket")
    @Operation(
            summary = "Pievienot papīra biļetes"
    )
    public JsonViewsPublic.Answer addPhysicalTicket(@RequestBody JsonViewsPublic.PhysicalTicketWrapper physicalTicketWrapper,
                                                    HttpServletResponse response) throws IOException {
        try {
            var ticketType = ticketTypeRepository.getJurmalaTicketType();
            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            for (var physicalTicket : physicalTicketWrapper.getPhysicalTickets()) {
                if (physicalTicket.getStationFromId() != null && physicalTicket.getStationToId() != null) {
                    var stationFrom = stationRepository.findById(physicalTicket.getStationFromId());
                    if (stationFrom.isEmpty()) {
                        throw new Exception("StationFrom with ID: " + physicalTicket.getStationFromId() + " doesn't exist");
                    }

                    var stationTo = stationRepository.findById(physicalTicket.getStationToId());
                    if (stationTo.isEmpty()) {
                        throw new Exception("StationTo with ID: " + physicalTicket.getStationToId() + " doesn't exist");
                    }

                    var line = lineRepository.findFirstByStations(stationFrom.get().getId(), stationTo.get().getId());

                    switch (physicalTicket.getTicketType().intValue()) {
                        case 1, 2, 4, 21, 22, 27, 28, 29, 51, 81, 104  -> { // biļete vienam braucienam
                            long months = 0;
                            long minDays = 0;
                            long maxDays = 1;
                            var validFromTime = physicalTicket.getValidFromTime().toLocalTime().equals(LocalTime.of(0, 0, 0))
                                    ? physicalTicket.getValidFromTime().plusHours(3)
                                    : physicalTicket.getValidFromTime();

                            if (line == null) {
                                var newPhysicalTicket = new PhysicalTicket();
                                var crossStation = stationRepository.findById(1L).orElseThrow();
                                var fromRiga = false;
                                var fromLine = lineRepository.findFirstByStations(stationFrom.get().getId(), crossStation.getId());

                                newPhysicalTicket.setLine(fromLine);
                                newPhysicalTicket.setStationFrom(stationFrom.get());
                                newPhysicalTicket.setStationTo(crossStation);
                                setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                physicalTicketService.save(newPhysicalTicket);

                                newPhysicalTicket = new PhysicalTicket();
                                fromRiga = true;
                                var toLine = lineRepository.findFirstByStations(crossStation.getId(), stationTo.get().getId());

                                newPhysicalTicket.setLine(toLine);
                                newPhysicalTicket.setStationFrom(crossStation);
                                newPhysicalTicket.setStationTo(stationTo.get());
                                setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                physicalTicketService.save(newPhysicalTicket);
                            } else {
                                var newPhysicalTicket = new PhysicalTicket();
                                var lineStationFrom = line.getLineStations().stream()
                                        .filter(lineStation -> lineStation.getStation().getId().equals(stationFrom.get().getId()))
                                        .findFirst().orElseThrow();
                                var lineStationTo = line.getLineStations().stream()
                                        .filter(lineStation -> lineStation.getStation().getId().equals(stationTo.get().getId()))
                                        .findFirst().orElseThrow();
                                var fromRiga = lineStationFrom.getSeq() <= lineStationTo.getSeq();

                                newPhysicalTicket.setLine(line);
                                newPhysicalTicket.setStationFrom(stationFrom.get());
                                newPhysicalTicket.setStationTo(stationTo.get());
                                setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                physicalTicketService.save(newPhysicalTicket);

                                // Tukuma līnijas remonta darbu periods
                                if (newPhysicalTicket.getTicketType().equals(81L)) {
                                    var ticketDate = newPhysicalTicket.getValidFromTime().toLocalDate();

                                    // Starp stacijām Babīte – Vaivari (jūrmalniekiem)
                                    var repairDateFrom = LocalDate.of(2025, 12, 5);
                                    var repairDateTill = LocalDate.of(2026, 2, 27);
                                    if ((ticketDate.equals(repairDateFrom) || ticketDate.isAfter(repairDateFrom))
                                            && ticketDate.isBefore(repairDateTill) || ticketDate.isEqual(repairDateTill)) {
                                        var repairStationFrom = line.getLineStations().stream()
                                                .filter(lineStation -> lineStation.getStation().getId().equals(213L)).findFirst();
                                        var repairStationTo = line.getLineStations().stream()
                                                .filter(lineStation -> lineStation.getStation().getId().equals(393L)).findFirst();
                                        if (repairStationFrom.isPresent() && repairStationTo.isPresent()) {
                                            if (lineStationFrom.getSeq() < lineStationTo.getSeq()) {
                                                if (repairStationFrom.get().getSeq() <= lineStationFrom.getSeq() && lineStationTo.getSeq() <= repairStationTo.get().getSeq()) {
                                                    ticketValidationEventRepository.save(new TicketValidationEvent(null, newPhysicalTicket.getTicketCode(), ticketType.getId(), newPhysicalTicket.getValidFromTime().toLocalDate().atTime(23, 59, 59), null, Platform.KASE));
                                                }
                                            } else {
                                                if (repairStationFrom.get().getSeq() <= lineStationTo.getSeq() && lineStationFrom.getSeq() <= repairStationTo.get().getSeq()) {
                                                    ticketValidationEventRepository.save(new TicketValidationEvent(null, newPhysicalTicket.getTicketCode(), ticketType.getId(), newPhysicalTicket.getValidFromTime().toLocalDate().atTime(23, 59, 59), null, Platform.KASE));
                                                }
                                            }
                                        }
                                    }

                                    // Starp stacijām Babīte – Vaivari (jūrmalniekiem)
                                    repairDateFrom = LocalDate.of(2026, 2, 28);
                                    repairDateTill = LocalDate.of(2026, 4, 11);
                                    if ((ticketDate.equals(repairDateFrom) || ticketDate.isAfter(repairDateFrom))
                                            && ticketDate.isBefore(repairDateTill) || ticketDate.isEqual(repairDateTill)) {
                                        var repairStationFrom = line.getLineStations().stream()
                                                .filter(lineStation -> lineStation.getStation().getId().equals(392L)).findFirst();
                                        var repairStationTo = line.getLineStations().stream()
                                                .filter(lineStation -> lineStation.getStation().getId().equals(252L)).findFirst();
                                        if (repairStationFrom.isPresent() && repairStationTo.isPresent()) {
                                            if (lineStationFrom.getSeq() < lineStationTo.getSeq()) {
                                                if (repairStationFrom.get().getSeq() <= lineStationFrom.getSeq() && lineStationTo.getSeq() <= repairStationTo.get().getSeq()) {
                                                    ticketValidationEventRepository.save(new TicketValidationEvent(null, newPhysicalTicket.getTicketCode(), ticketType.getId(), newPhysicalTicket.getValidFromTime().toLocalDate().atTime(23, 59, 59), null, Platform.KASE));
                                                }
                                            } else {
                                                if (repairStationFrom.get().getSeq() <= lineStationTo.getSeq() && lineStationFrom.getSeq() <= repairStationTo.get().getSeq()) {
                                                    ticketValidationEventRepository.save(new TicketValidationEvent(null, newPhysicalTicket.getTicketCode(), ticketType.getId(), newPhysicalTicket.getValidFromTime().toLocalDate().atTime(23, 59, 59), null, Platform.KASE));
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        case 31 -> { // 1 dienas biļete
                            for (var i = 0; i <= 1; i++) {
                                long months = 0;
                                long minDays = 0;
                                long maxDays = 1;
                                var validFromTime = physicalTicket.getValidFromTime().plusHours(3);
                                var correctStationFrom = (i == 0) ? stationFrom.get() : stationTo.get();
                                var correctStationTo = (i == 0) ? stationTo.get() : stationFrom.get();

                                if (line == null) {
                                    var newPhysicalTicket = new PhysicalTicket();
                                    var crossStation = stationRepository.findById(1L).orElseThrow();
                                    var fromRiga = false;
                                    var fromLine = lineRepository.findFirstByStations(stationFrom.get().getId(), crossStation.getId());

                                    newPhysicalTicket.setLine(fromLine);
                                    newPhysicalTicket.setStationFrom(correctStationFrom);
                                    newPhysicalTicket.setStationTo(crossStation);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    physicalTicketService.save(newPhysicalTicket);

                                    newPhysicalTicket = new PhysicalTicket();
                                    fromRiga = true;
                                    var toLine = lineRepository.findFirstByStations(crossStation.getId(), stationTo.get().getId());

                                    newPhysicalTicket.setLine(toLine);
                                    newPhysicalTicket.setStationFrom(crossStation);
                                    newPhysicalTicket.setStationTo(correctStationTo);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    physicalTicketService.save(newPhysicalTicket);
                                } else {
                                    var newPhysicalTicket = new PhysicalTicket();
                                    var lineStationFrom = line.getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(correctStationFrom.getId()))
                                            .findFirst().orElseThrow();
                                    var lineStationTo = line.getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(correctStationTo.getId()))
                                            .findFirst().orElseThrow();
                                    var fromRiga = lineStationFrom.getSeq() <= lineStationTo.getSeq();

                                    newPhysicalTicket.setLine(line);
                                    newPhysicalTicket.setStationFrom(correctStationFrom);
                                    newPhysicalTicket.setStationTo(correctStationTo);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    physicalTicketService.save(newPhysicalTicket);
                                }
                            }
                        }
                        case 32, 44 -> { // 3 dienu biļete
                            for (var i = 0; i <= 1; i++) {
                                long months = 0;
                                long minDays = 2;
                                long maxDays = 3;
                                var validFromTime = physicalTicket.getValidFromTime().plusHours(3);
                                var correctStationFrom = (i == 0) ? stationFrom.get() : stationTo.get();
                                var correctStationTo = (i == 0) ? stationTo.get() : stationFrom.get();

                                if (line == null) {
                                    var newPhysicalTicket = new PhysicalTicket();
                                    var crossStation = stationRepository.findById(1L).orElseThrow();
                                    var fromRiga = false;
                                    var fromLine = lineRepository.findFirstByStations(stationFrom.get().getId(), crossStation.getId());

                                    newPhysicalTicket.setLine(fromLine);
                                    newPhysicalTicket.setStationFrom(correctStationFrom);
                                    newPhysicalTicket.setStationTo(crossStation);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    physicalTicketService.save(newPhysicalTicket);

                                    newPhysicalTicket = new PhysicalTicket();
                                    fromRiga = true;
                                    var toLine = lineRepository.findFirstByStations(crossStation.getId(), stationTo.get().getId());

                                    newPhysicalTicket.setLine(toLine);
                                    newPhysicalTicket.setStationFrom(crossStation);
                                    newPhysicalTicket.setStationTo(correctStationTo);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    physicalTicketService.save(newPhysicalTicket);
                                } else {
                                    var newPhysicalTicket = new PhysicalTicket();
                                    var lineStationFrom = line.getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(correctStationFrom.getId()))
                                            .findFirst().orElseThrow();
                                    var lineStationTo = line.getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(correctStationTo.getId()))
                                            .findFirst().orElseThrow();
                                    var fromRiga = lineStationFrom.getSeq() <= lineStationTo.getSeq();

                                    newPhysicalTicket.setLine(line);
                                    newPhysicalTicket.setStationFrom(correctStationFrom);
                                    newPhysicalTicket.setStationTo(correctStationTo);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    physicalTicketService.save(newPhysicalTicket);
                                }
                            }
                        }
                        case 34, 38, 46 -> { // 5 dienu biļete
                            for (var i = 0; i <= 1; i++) {
                                long months = 0;
                                long minDays = 4;
                                long maxDays = 5;
                                var validFromTime = physicalTicket.getValidFromTime().plusHours(3);
                                var correctStationFrom = (i == 0) ? stationFrom.get() : stationTo.get();
                                var correctStationTo = (i == 0) ? stationTo.get() : stationFrom.get();

                                if (line == null) {
                                    var newPhysicalTicket = new PhysicalTicket();
                                    var crossStation = stationRepository.findById(1L).orElseThrow();
                                    var fromRiga = false;
                                    var fromLine = lineRepository.findFirstByStations(stationFrom.get().getId(), crossStation.getId());

                                    newPhysicalTicket.setLine(fromLine);
                                    newPhysicalTicket.setStationFrom(correctStationFrom);
                                    newPhysicalTicket.setStationTo(crossStation);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    physicalTicketService.save(newPhysicalTicket);

                                    newPhysicalTicket = new PhysicalTicket();
                                    fromRiga = true;
                                    var toLine = lineRepository.findFirstByStations(crossStation.getId(), stationTo.get().getId());

                                    newPhysicalTicket.setLine(toLine);
                                    newPhysicalTicket.setStationFrom(crossStation);
                                    newPhysicalTicket.setStationTo(correctStationTo);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    physicalTicketService.save(newPhysicalTicket);
                                } else {
                                    var newPhysicalTicket = new PhysicalTicket();
                                    var lineStationFrom = line.getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(correctStationFrom.getId()))
                                            .findFirst().orElseThrow();
                                    var lineStationTo = line.getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(correctStationTo.getId()))
                                            .findFirst().orElseThrow();
                                    var fromRiga = lineStationFrom.getSeq() <= lineStationTo.getSeq();

                                    newPhysicalTicket.setLine(line);
                                    newPhysicalTicket.setStationFrom(correctStationFrom);
                                    newPhysicalTicket.setStationTo(correctStationTo);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    physicalTicketService.save(newPhysicalTicket);
                                }
                            }
                        }
                        case 101 -> { // 30 dienu biļete
                            for (var i = 0; i <= 1; i++) {
                                long months = 0;
                                long minDays = 30;
                                long maxDays = 30;
                                var validFromTime = physicalTicket.getValidFromTime().plusHours(3);
                                var correctStationFrom = (i == 0) ? stationFrom.get() : stationTo.get();
                                var correctStationTo = (i == 0) ? stationTo.get() : stationFrom.get();

                                if (line == null) {
                                    var newPhysicalTicket = new PhysicalTicket();
                                    var crossStation = stationRepository.findById(1L).orElseThrow();
                                    var fromRiga = false;
                                    var fromLine = lineRepository.findFirstByStations(stationFrom.get().getId(), crossStation.getId());

                                    newPhysicalTicket.setLine(fromLine);
                                    newPhysicalTicket.setStationFrom(correctStationFrom);
                                    newPhysicalTicket.setStationTo(crossStation);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    newPhysicalTicket.setValidToTime(newPhysicalTicket.getValidToTime().minusHours(3));
                                    physicalTicketService.save(newPhysicalTicket);

                                    newPhysicalTicket = new PhysicalTicket();
                                    fromRiga = true;
                                    var toLine = lineRepository.findFirstByStations(crossStation.getId(), stationTo.get().getId());

                                    newPhysicalTicket.setLine(toLine);
                                    newPhysicalTicket.setStationFrom(crossStation);
                                    newPhysicalTicket.setStationTo(correctStationTo);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    newPhysicalTicket.setValidToTime(newPhysicalTicket.getValidToTime().minusHours(3));
                                    physicalTicketService.save(newPhysicalTicket);
                                } else {
                                    var newPhysicalTicket = new PhysicalTicket();
                                    var lineStationFrom = line.getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(correctStationFrom.getId()))
                                            .findFirst().orElseThrow();
                                    var lineStationTo = line.getLineStations().stream()
                                            .filter(lineStation -> lineStation.getStation().getId().equals(correctStationTo.getId()))
                                            .findFirst().orElseThrow();
                                    var fromRiga = lineStationFrom.getSeq() <= lineStationTo.getSeq();

                                    newPhysicalTicket.setLine(line);
                                    newPhysicalTicket.setStationFrom(correctStationFrom);
                                    newPhysicalTicket.setStationTo(correctStationTo);
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    newPhysicalTicket.setValidToTime(newPhysicalTicket.getValidToTime().minusHours(3));
                                    physicalTicketService.save(newPhysicalTicket);
                                }
                            }
                        }
                    }
                } else {
                    var zoneTariff = zoneTariffRepository.findById(physicalTicket.getZoneTariffId());
                    if (zoneTariff.isEmpty()) {
                        throw new Exception("ZoneTariff with ID: " + physicalTicket.getZoneTariffId() + " doesn't exist");
                    }

                    switch (physicalTicket.getTicketType().intValue()) {
                        case 1, 2, 4, 21, 22, 27, 28, 29, 51, 81, 104  -> { // biļete vienam braucienam
                            var newPhysicalTicket = new PhysicalTicket();
                            long months = 0;
                            long minDays = 0;
                            long maxDays = 1;
                            boolean roundTrip = false;
                            var validFromTime = physicalTicket.getValidFromTime().toLocalTime().equals(LocalTime.of(0, 0, 0))
                                    ? physicalTicket.getValidFromTime().plusHours(3)
                                    : physicalTicket.getValidFromTime();

                            var line1 = zoneTariff.get().getLine1().trim();
                            var zone1 = zoneTariff.get().getZone1().trim();
                            var fromRiga1 = zoneTariff.get().getFromRiga1();
                            var fromRiga = fromRiga1 == 1L;

                            newPhysicalTicket.setZoneTariff(zoneTariff.get());
                            setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                            setPhysicalTicketStations(zoneTariff.get().getId(), line1, zone1, fromRiga1, newPhysicalTicket, roundTrip);
                            physicalTicketService.save(newPhysicalTicket);

                            if (StringUtils.isNotBlank(zoneTariff.get().getLine2()) && StringUtils.isNotBlank(zoneTariff.get().getZone2()) && zoneTariff.get().getFromRiga2() != null) {
                                newPhysicalTicket = new PhysicalTicket();
                                var line2 = zoneTariff.get().getLine2().trim();
                                var zone2 = zoneTariff.get().getZone2().trim();
                                var fromRiga2 = zoneTariff.get().getFromRiga2();
                                fromRiga = fromRiga2 == 1L;

                                newPhysicalTicket.setZoneTariff(zoneTariff.get());
                                setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                setPhysicalTicketStations(zoneTariff.get().getId(), line2, zone2, fromRiga2, newPhysicalTicket, roundTrip);
                                physicalTicketService.save(newPhysicalTicket);
                            }
                        }
                        case 31 -> { // 1 dienas biļete
                            for (var i = 0; i <= 1; i++) {
                                var newPhysicalTicket = new PhysicalTicket();
                                long months = 0;
                                long minDays = 0;
                                long maxDays = 1;
                                boolean roundTrip = i != 0;
                                var validFromTime = physicalTicket.getValidFromTime().plusHours(3);

                                var line1 = zoneTariff.get().getLine1().trim();
                                var zone1 = zoneTariff.get().getZone1().trim();
                                var fromRiga1 = zoneTariff.get().getFromRiga1();
                                var fromRiga = (i == 0) == (fromRiga1 == 1L);

                                newPhysicalTicket.setZoneTariff(zoneTariff.get());
                                setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                setPhysicalTicketStations(zoneTariff.get().getId(), line1, zone1, fromRiga1, newPhysicalTicket, roundTrip);
                                physicalTicketService.save(newPhysicalTicket);

                                if (StringUtils.isNotBlank(zoneTariff.get().getLine2()) && StringUtils.isNotBlank(zoneTariff.get().getZone2()) && zoneTariff.get().getFromRiga2() != null) {
                                    newPhysicalTicket = new PhysicalTicket();
                                    var line2 = zoneTariff.get().getLine2().trim();
                                    var zone2 = zoneTariff.get().getZone2().trim();
                                    var fromRiga2 = zoneTariff.get().getFromRiga2();
                                    fromRiga = (i == 0) == (fromRiga2 == 1L);

                                    newPhysicalTicket.setZoneTariff(zoneTariff.get());
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    setPhysicalTicketStations(zoneTariff.get().getId(), line2, zone2, fromRiga2, newPhysicalTicket, roundTrip);
                                    physicalTicketService.save(newPhysicalTicket);
                                }
                            }
                        }
                        case 32, 44 -> { // 3 dienu biļete
                            for (var i = 0; i <= 1; i++) {
                                var newPhysicalTicket = new PhysicalTicket();
                                long months = 0;
                                long minDays = 2;
                                long maxDays = 3;
                                boolean roundTrip = i != 0;
                                var validFromTime = physicalTicket.getValidFromTime().plusHours(3);

                                var line1 = zoneTariff.get().getLine1().trim();
                                var zone1 = zoneTariff.get().getZone1().trim();
                                var fromRiga1 = zoneTariff.get().getFromRiga1();
                                var fromRiga = (i == 0) == (fromRiga1 == 1L);

                                newPhysicalTicket.setZoneTariff(zoneTariff.get());
                                setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                setPhysicalTicketStations(zoneTariff.get().getId(), line1, zone1, fromRiga1, newPhysicalTicket, roundTrip);
                                physicalTicketService.save(newPhysicalTicket);

                                if (StringUtils.isNotBlank(zoneTariff.get().getLine2()) && StringUtils.isNotBlank(zoneTariff.get().getZone2()) && zoneTariff.get().getFromRiga2() != null) {
                                    newPhysicalTicket = new PhysicalTicket();
                                    var line2 = zoneTariff.get().getLine2().trim();
                                    var zone2 = zoneTariff.get().getZone2().trim();
                                    var fromRiga2 = zoneTariff.get().getFromRiga2();
                                    fromRiga = (i == 0) == (fromRiga2 == 1L);

                                    newPhysicalTicket.setZoneTariff(zoneTariff.get());
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    setPhysicalTicketStations(zoneTariff.get().getId(), line2, zone2, fromRiga2, newPhysicalTicket, roundTrip);
                                    physicalTicketService.save(newPhysicalTicket);
                                }
                            }
                        }
                        case 34, 38, 46 -> { // 5 dienu biļete
                            for (var i = 0; i <= 1; i++) {
                                var newPhysicalTicket = new PhysicalTicket();
                                long months = 0;
                                long minDays = 4;
                                long maxDays = 5;
                                boolean roundTrip = i != 0;
                                var validFromTime = physicalTicket.getValidFromTime().plusHours(3);

                                var line1 = zoneTariff.get().getLine1().trim();
                                var zone1 = zoneTariff.get().getZone1().trim();
                                var fromRiga1 = zoneTariff.get().getFromRiga1();
                                var fromRiga = (i == 0) == (fromRiga1 == 1L);

                                newPhysicalTicket.setZoneTariff(zoneTariff.get());
                                setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                setPhysicalTicketStations(zoneTariff.get().getId(), line1, zone1, fromRiga1, newPhysicalTicket, roundTrip);
                                physicalTicketService.save(newPhysicalTicket);

                                if (StringUtils.isNotBlank(zoneTariff.get().getLine2()) && StringUtils.isNotBlank(zoneTariff.get().getZone2()) && zoneTariff.get().getFromRiga2() != null) {
                                    newPhysicalTicket = new PhysicalTicket();
                                    var line2 = zoneTariff.get().getLine2().trim();
                                    var zone2 = zoneTariff.get().getZone2().trim();
                                    var fromRiga2 = zoneTariff.get().getFromRiga2();
                                    fromRiga = (i == 0) == (fromRiga2 == 1L);

                                    newPhysicalTicket.setZoneTariff(zoneTariff.get());
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    setPhysicalTicketStations(zoneTariff.get().getId(), line2, zone2, fromRiga2, newPhysicalTicket, roundTrip);
                                    physicalTicketService.save(newPhysicalTicket);
                                }
                            }
                        }
                        case 101 -> { // 30 dienu biļete
                            for (var i = 0; i <= 1; i++) {
                                var newPhysicalTicket = new PhysicalTicket();
                                long months = 0;
                                long minDays = 30;
                                long maxDays = 30;
                                boolean roundTrip = i != 0;
                                var validFromTime = physicalTicket.getValidFromTime().plusHours(3);

                                var line1 = zoneTariff.get().getLine1().trim();
                                var zone1 = zoneTariff.get().getZone1().trim();
                                var fromRiga1 = zoneTariff.get().getFromRiga1();
                                var fromRiga = (i == 0) == (fromRiga1 == 1L);

                                newPhysicalTicket.setZoneTariff(zoneTariff.get());
                                setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                newPhysicalTicket.setValidToTime(newPhysicalTicket.getValidToTime().minusHours(3));
                                setPhysicalTicketStations(zoneTariff.get().getId(), line1, zone1, fromRiga1, newPhysicalTicket, roundTrip);
                                physicalTicketService.save(newPhysicalTicket);

                                if (StringUtils.isNotBlank(zoneTariff.get().getLine2()) && StringUtils.isNotBlank(zoneTariff.get().getZone2()) && zoneTariff.get().getFromRiga2() != null) {
                                    newPhysicalTicket = new PhysicalTicket();
                                    var line2 = zoneTariff.get().getLine2().trim();
                                    var zone2 = zoneTariff.get().getZone2().trim();
                                    var fromRiga2 = zoneTariff.get().getFromRiga2();
                                    fromRiga = (i == 0) == (fromRiga2 == 1L);

                                    newPhysicalTicket.setZoneTariff(zoneTariff.get());
                                    setPhysicalTicket(newPhysicalTicket, physicalTicket, validFromTime, months, minDays, maxDays, fromRiga, currentDateTime);
                                    newPhysicalTicket.setValidToTime(newPhysicalTicket.getValidToTime().minusHours(3));
                                    setPhysicalTicketStations(zoneTariff.get().getId(), line2, zone2, fromRiga2, newPhysicalTicket, roundTrip);
                                    physicalTicketService.save(newPhysicalTicket);
                                }
                            }
                        }
                    }
                }
            }

            for (var ticketCode : physicalTicketWrapper.getRemoveTickets()) {
                physicalTicketService.delete(ticketCode);
            }

            return new JsonViewsPublic.Answer("Successfully added physical tickets");
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    private void setPhysicalTicket(PhysicalTicket newPhysicalTicket,
                                   JsonViewsPublic.PhysicalTicketWrapper.PhysicalTicket physicalTicket,
                                   LocalDateTime validFromTime, long months, long minDays, long maxDays,
                                   boolean fromRiga, LocalDateTime currentDateTime) throws Exception {
        newPhysicalTicket.setTicketCode(physicalTicket.getTicketCode());
        newPhysicalTicket.setTicketType(physicalTicket.getTicketType());
        newPhysicalTicket.setFromRiga(fromRiga);
        newPhysicalTicket.setQuantity(physicalTicket.getQuantity());
        newPhysicalTicket.setAddedDateTime(currentDateTime);
        newPhysicalTicket.setValidFromTime(validFromTime);
        if ((newPhysicalTicket.getValidFromTime().toLocalTime().equals(LocalTime.of(0, 0, 0))
                || newPhysicalTicket.getValidFromTime().toLocalTime().isAfter(LocalTime.of(0, 0, 0)))
                && newPhysicalTicket.getValidFromTime().toLocalTime().isBefore(LocalTime.of(3, 0, 0))) {
            newPhysicalTicket.setValidToTime(newPhysicalTicket.getValidFromTime()
                    .plusMonths(months).plusDays(minDays).withHour(2).withMinute(59).withSecond(59));
        } else {
            newPhysicalTicket.setValidToTime(newPhysicalTicket.getValidFromTime()
                    .plusMonths(months).plusDays(maxDays).withHour(2).withMinute(59).withSecond(59));
        }
    }

    private void setPhysicalTicketStations(Long zoneTariffId, String line, String zone, Long fromRiga,
                                           PhysicalTicket newPhysicalTicket, boolean roundTrip) throws Exception {
        var dbLine = line.equals("Sk") ? lineRepository.findByCode(line + "u") : lineRepository.findByCode(line);
        if (dbLine.isEmpty()) {
            throw new Exception(String.format("Line with Code: %s doesn't exist", line.equals("Sk") ? line + "u" : line));
        }

        Optional<LineStations> fromLineStation;
        Optional<LineStations> toLineStation;
        final String fromZone;
        final String toZone;

        if (fromRiga == 1) {
            if (roundTrip) {
                fromZone = String.valueOf(zone.charAt(zone.length() - 1));
                fromLineStation = dbLine.get().getLineStations().stream()
                        .sorted(Comparator.comparing(LineStations::getSeq).reversed())
                        .filter(lineStation -> StringUtils.isNotBlank(lineStation.getStation().getZone()) && lineStation.getStation().getZone().equals(fromZone))
                        .findFirst();

                toZone = String.valueOf(zone.charAt(0));
                toLineStation = dbLine.get().getLineStations().stream()
                        .filter(lineStation -> {
                            if (StringUtils.isNotBlank(lineStation.getStation().getZone())) {
                                if (StringUtils.isNotBlank(lineStation.getStation().getZone2()) && lineStation.getStation().getZone2().equals(toZone)) {
                                    return true;
                                }
                                return lineStation.getStation().getZone().equals(toZone);
                            }
                            return false;
                        })
                        .findFirst();
            } else {
                fromZone = String.valueOf(zone.charAt(0));
                fromLineStation = dbLine.get().getLineStations().stream()
                        .filter(lineStation -> {
                            if (StringUtils.isNotBlank(lineStation.getStation().getZone())) {
                                if (StringUtils.isNotBlank(lineStation.getStation().getZone2()) && lineStation.getStation().getZone2().equals(fromZone)) {
                                    return true;
                                }
                                return lineStation.getStation().getZone().equals(fromZone);
                            }
                            return false;
                        })
                        .findFirst();

                toZone = String.valueOf(zone.charAt(zone.length() - 1));
                toLineStation = dbLine.get().getLineStations().stream()
                        .sorted(Comparator.comparing(LineStations::getSeq).reversed())
                        .filter(lineStation -> StringUtils.isNotBlank(lineStation.getStation().getZone()) && lineStation.getStation().getZone().equals(toZone))
                        .findFirst();
            }
        } else {
            if (roundTrip) {
                fromZone = String.valueOf(zone.charAt(0));
                fromLineStation = dbLine.get().getLineStations().stream()
                        .filter(lineStation -> {
                            if (StringUtils.isNotBlank(lineStation.getStation().getZone())) {
                                if (StringUtils.isNotBlank(lineStation.getStation().getZone2()) && lineStation.getStation().getZone2().equals(fromZone)) {
                                    return true;
                                }
                                return lineStation.getStation().getZone().equals(fromZone);
                            }
                            return false;
                        })
                        .findFirst();

                toZone = String.valueOf(zone.charAt(zone.length() - 1));
                toLineStation = dbLine.get().getLineStations().stream()
                        .sorted(Comparator.comparing(LineStations::getSeq).reversed())
                        .filter(lineStation -> StringUtils.isNotBlank(lineStation.getStation().getZone()) && lineStation.getStation().getZone().equals(toZone))
                        .findFirst();
            } else {
                fromZone = String.valueOf(zone.charAt(zone.length() - 1));
                fromLineStation = dbLine.get().getLineStations().stream()
                        .sorted(Comparator.comparing(LineStations::getSeq).reversed())
                        .filter(lineStation -> StringUtils.isNotBlank(lineStation.getStation().getZone()) && lineStation.getStation().getZone().equals(fromZone))
                        .findFirst();

                toZone = String.valueOf(zone.charAt(0));
                toLineStation = dbLine.get().getLineStations().stream()
                        .filter(lineStation -> {
                            if (StringUtils.isNotBlank(lineStation.getStation().getZone())) {
                                if (StringUtils.isNotBlank(lineStation.getStation().getZone2()) && lineStation.getStation().getZone2().equals(toZone)) {
                                    return true;
                                }
                                return lineStation.getStation().getZone().equals(toZone);
                            }
                            return false;
                        })
                        .findFirst();
            }
        }

        if (fromLineStation.isEmpty()) {
            throw new Exception("Station with Zone: " + fromZone + " in ZoneTariff with ID: " + zoneTariffId + " doesn't exist");
        }

        if (toLineStation.isEmpty()) {
            throw new Exception("Station with Zone: " + toZone + " in ZoneTariff with ID: " + zoneTariffId + " doesn't exist");
        }

        newPhysicalTicket.setLine(dbLine.get());
        newPhysicalTicket.setStationFrom(fromLineStation.get().getStation());
        newPhysicalTicket.setStationTo(toLineStation.get().getStation());
    }
}
