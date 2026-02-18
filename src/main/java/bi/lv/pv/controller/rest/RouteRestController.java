package bi.lv.pv.controller.rest;

import bi.lv.pv.model.dto.RouteDiscountDTO;
import bi.lv.pv.model.dto.RouteSurchargeDTO;
import bi.lv.pv.model.priceMatrix.Price;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.route.Route;
import bi.lv.pv.model.route.RouteDiscount;
import bi.lv.pv.model.route.RouteStation;
import bi.lv.pv.model.route.RouteSurcharge;
import bi.lv.pv.model.routePlan.RouteClass;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.model.ticketType.FamilyType;
import bi.lv.pv.model.ticketType.TicketSpecialType;
import bi.lv.pv.model.ticketType.TicketSubType;
import bi.lv.pv.model.ticketType.TicketType;
import bi.lv.pv.model.vehicle.SkodaType;
import bi.lv.pv.repository.PriceMatrixRepository;
import bi.lv.pv.repository.RouteDiscountRepository;
import bi.lv.pv.repository.RouteSeatLTRepository;
import bi.lv.pv.repository.RouteSurchargeRepository;
import bi.lv.pv.service.*;
import bi.lv.pv.utils.Formats;
import com.google.common.util.concurrent.AtomicDouble;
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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

@Tag(name = "Route", description = "Reisu servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class RouteRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(RouteRestController.class);

    // Iekļaut vilcienus 830 ja (Rīga - Sigulda); 845 ja (Sigulda - Rīga); 865 ja (Valmiera - Rīga)
    private static final LocalDate repairDateFrom = LocalDate.of(2025, 11, 21);
    private static final LocalDate repairDateTill = LocalDate.of(2026, 2, 11);

    @Autowired
    private RouteService routeService;

    @Autowired
    private PriceMatrixRepository priceMatrixRepository;

    @Autowired
    private LineService lineService;

    @Autowired
    private PriceMatrixService priceMatrixService;

    @Autowired
    private TicketTypeService ticketTypeService;

    @Autowired
    private PlatformExceptionService platformExceptionService;

    @Autowired
    private RouteAvailabilityService routeAvailabilityService;

    @Autowired
    private StationService stationService;

    @Autowired
    private RouteSeatLTRepository routeSeatLTRepository;

    @Autowired
    private RouteDiscountRepository routeDiscountRepository;

    @Autowired
    private RouteSurchargeRepository routeSurchargeRepository;

    @Autowired
    private SecondPriceConstantService  secondPriceConstantService;

    @GetMapping(value = {"/getschedule/{scheduleId}/{date}", "/getschedule/{scheduleId}"})
    @Operation(
            summary = "Atgriež reisa stacijas"
    )
    public List<JsonViewsPublic.RouteStation> getRouteStations(@PathVariable Long scheduleId,
                                                               @PathVariable(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date){
        List<JsonViewsPublic.RouteStation> result = new ArrayList<>();

        Optional<Route> route = routeService.getById(scheduleId);
        if (route.isPresent()) {
            final AtomicReference<LocalTime> prevTime = new AtomicReference<>();
            final AtomicReference<LocalDate> tripStationDate = new AtomicReference<>(route.get().getRouteDate());
            route.get().getStations().forEach(tripStation -> {
                if (prevTime.get() != null && prevTime.get().isAfter(tripStation.getTimeFrom())) {
                    tripStationDate.set(tripStationDate.get().plusDays(1));
                }

                result.add(new JsonViewsPublic.RouteStation(tripStation, tripStationDate.get()));
                prevTime.set(tripStation.getTimeFrom());
            });
        }

        return result;
    }

    @GetMapping({"/gettrains/gettrainsByDate/{date}", "/gettrains"})
    @Operation(
            summary = "Atgriež reisus"
    )
    public List<JsonViewsPublic.RouteTrain> getTrains(@PathVariable(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date){
        List<JsonViewsPublic.RouteTrain> result = new ArrayList<>();
        Iterable<Route> trips = date != null ? routeService.findByDateActive(date) : routeService.findAllActive();
        trips.forEach(trip -> result.add(new JsonViewsPublic.RouteTrain(trip)));

        return result;
    }

    @GetMapping(value = {"/getpricelist/{date}", "/getpricelist"})
    @Operation(
            summary = "Atgriež cenas"
    )
    public List<JsonViewsPublic.RoutePriceList> getPriceList(@PathVariable(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date) throws Exception {
        List<JsonViewsPublic.RoutePriceList> result = new ArrayList<>();
        List<JsonViewsPublic.RoutePriceList.RouteTrip> routeTrips = new ArrayList<>();

        if (date == null) {
            date = LocalDate.now(ZoneId.of("Europe/Riga"));
        }

        var routes = routeService.findByDate(date);
        for (var route : routes) {
            var fromRiga = routeService.isFromRiga(route.getLine(), route.getStationFrom().getId(), route.getStationTo().getId());
            var discount = route.getDiscounts().stream()
                    .map(RouteDiscount::getPercents)
                    .filter(Objects::nonNull)
                    .reduce(0d, Double::sum);
            var surcharge = route.getSurcharges().stream()
                    .map(RouteSurcharge::getValue)
                    .filter(Objects::nonNull)
                    .reduce(0d, Double::sum);
            var postSurcharge = routeService.postSurcharge(route);

            var index = 1;
            for (var routeStation: route.getStations()) {
                for (var nextRouteStation : route.getStations().subList(index, route.getStations().size())) {
                    Price price;
                    if (fromRiga) {
                        price = priceMatrixRepository.getByFromStationIdAndToStationIdByDate(routeStation.getStation().getId(), nextRouteStation.getStation().getId(), date);
                    } else {
                        price = priceMatrixRepository.getByFromStationIdAndToStationIdByDate(nextRouteStation.getStation().getId(), routeStation.getStation().getId(), date); // invert
                    }

                    if (price != null) {
                        var preSurcharge = routeService.preSurcharge(route, routeStation.getStation().getId(), nextRouteStation.getStation().getId());
                        var grandPrice = BigDecimal.valueOf(price.getPrice()).add(BigDecimal.valueOf(preSurcharge));
                        grandPrice = grandPrice
                                .subtract(grandPrice
                                        .multiply(BigDecimal.valueOf(discount))
                                        .divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP));
                        grandPrice = grandPrice.add(BigDecimal.valueOf(postSurcharge)).setScale(2, RoundingMode.HALF_UP);

                        routeTrips.add(new JsonViewsPublic.RoutePriceList.RouteTrip(routeStation.getStation(), nextRouteStation.getStation(), grandPrice.doubleValue()));
                    }
                }
                index++;
            }
            var routePrice = new JsonViewsPublic.RoutePriceList(route, discount, surcharge);
            routePrice.getRoute().addAll(routeTrips);
            result.add(routePrice);
            routeTrips.clear();
        }

        return result;
    }

    @GetMapping(value = {"/cross-stations"})
    @Operation(
            summary = "Atgriež salikto reisu pārsēšanās stacijas"
    )
    public List<Long> getCrossStations(@RequestParam Long startId, @RequestParam Long endId,
                                       HttpServletResponse response) throws IOException {
        try {
            if (startId == null) {
                throw new Exception("Invalid param startId!");
            }

            if (endId == null) {
                throw new Exception("Invalid param endId!");
            }

            return routeService.getCrossStations(startId, endId);
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    @GetMapping(value = {"/getRoute"})
    @Operation(
            summary = "Atgriež reisu"
    )
    public JsonViewsPublic.Route getRoute(@RequestParam String routeNo,
                                          HttpServletResponse response) throws IOException {
        try {
            if (routeNo == null || routeNo.isBlank())
                throw new Exception("Invalid param routeNo!");

            return routeService.getRoute(routeNo);
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    @GetMapping(value = {"/web-routes"})
    @Operation(
            summary = "Atgriež WEB reisus"
    )
    public JsonViewsPublic.WebRoutes getWebRoutes(@RequestParam Long startId, @RequestParam Long endId,
                                                  @RequestParam(required = false) Long crossId,
                                                  @RequestParam(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate onDate,
                                                  HttpServletResponse response) throws IOException {
        try {
            if (startId == null) {
                throw new Exception("Invalid param startId!");
            }

            if (endId == null) {
                throw new Exception("Invalid param endId!");
            }

            if (onDate == null) {
                onDate = LocalDate.now(ZoneId.of("Europe/Riga"));
            }

            var result = new JsonViewsPublic.WebRoutes();
            result.setStartStopId(startId);
            result.setEndStopId(endId);
            result.setDepartureDate(onDate);
            result.setCrossStationId(crossId);

            if (crossId == null) {
                var startStation = stationService.findByIdCached(startId);
                var endStation = stationService.findByIdCached(endId);
                var fromRiga = lineService.isFromRiga(startId, endId);
                if (fromRiga == null) {
                    throw new Exception(String.format("Can't determine if start station with ID=%s and end station with ID=%s is from/to Riga", startId, endId));
                }
                var fromStationRoutes = routeService.webRoutesCached(startId, onDate, fromRiga);
                var toStationRoutes = routeService.webRoutesCached(endId, onDate, fromRiga);
                var ticketTypes = ticketTypeService.getStandardAndBaggageAndFamilyTicketTypesExcludeLT_WebRoute();
                var price = priceMatrixService.getPricesBetweenStations(startId, endId).getPrice();
                var allowSellRVBTicket = ticketTypeService.allowSellRVBTicket_WebRoute(Formats.format(onDate));
                var isStartZoneA = startStation.getZone() != null && startStation.getZone().equals("A");
                var isEndZoneA = endStation.getZone() != null && endStation.getZone().equals("A");
                result.setAllowRVBTicket(isStartZoneA && isEndZoneA && allowSellRVBTicket);

                var routes = fromStationRoutes.stream()
                        .filter(fromStationRoute -> toStationRoutes.stream()
                                .anyMatch(toStationRoute -> toStationRoute.getRouteId().equals(fromStationRoute.getRouteId())))
                        .collect(Collectors.toList());

                // Iekļaut vilcienus 830 ja (Rīga - Sigulda); 845 ja (Sigulda - Rīga); 865 ja (Valmiera - Rīga)
                if ((onDate.isEqual(repairDateFrom) || onDate.isAfter(repairDateFrom))
                        && (onDate.isBefore(repairDateTill) || onDate.isEqual(repairDateTill))) {
                    var line = lineService.get(17L);
                    var startLineStation = line.getLineStations().stream().filter(st -> st.getStation().getId().equals(startId)).findFirst();
                    var endLineStation = line.getLineStations().stream().filter(st -> st.getStation().getId().equals(endId)).findFirst();
                    var sigulda = line.getLineStations().stream().filter(st -> st.getStation().getId().equals(408L)).findFirst();
                    var valmiera = line.getLineStations().stream().filter(st -> st.getStation().getId().equals(432L)).findFirst();

                    var additionalRoutes = new ArrayList<Route>();
                    if (startLineStation.isPresent() && endLineStation.isPresent() && sigulda.isPresent() && valmiera.isPresent()) {
                        if (startLineStation.get().getStation().getId().equals(1L) && !endLineStation.get().getStation().getId().equals(400L)) {
                            if (endLineStation.get().getSeq() <= sigulda.get().getSeq()) {
                                additionalRoutes.add(routeService.findByRouteDateAndNumber(onDate, "830"));
                            }
                        } else if (endLineStation.get().getStation().getId().equals(1L) && !startLineStation.get().getStation().getId().equals(400L)) {
                            if (startLineStation.get().getSeq() <= sigulda.get().getSeq()) {
                                additionalRoutes.add(routeService.findByRouteDateAndNumber(onDate, "865"));
                            } else if (startLineStation.get().getSeq() <= valmiera.get().getSeq()) {
                                additionalRoutes.add(routeService.findByRouteDateAndNumber(onDate, "865"));
                            }
                        }
                    }

                    for (var route : additionalRoutes) {
                        if (route != null) {
                            var webRouteTemplate = new JsonViewsPublic.WebRouteTemplate();
                            webRouteTemplate.setRouteId(route.getId());
                            webRouteTemplate.setScheduleId(route.getScheduleId());
                            webRouteTemplate.setRouteDate(route.getRouteDate());
                            webRouteTemplate.setRouteTimeFrom(route.getRouteTime());
                            webRouteTemplate.setRouteTimeTo(route.getRouteTimeTo());
                            webRouteTemplate.setLineId(route.getLine().getId());
                            webRouteTemplate.setRouteStationFromId(route.getStationFrom().getId());
                            webRouteTemplate.setRouteStationToId(route.getStationTo().getId());
                            webRouteTemplate.setFromRiga(route.getFromRiga());
                            webRouteTemplate.setIsComfort(route.getRouteClass() == RouteClass.A);
                            webRouteTemplate.setIsRouteLT(route.getIsRouteLT());
                            webRouteTemplate.setRouteNo(route.getNumber());
                            webRouteTemplate.setRouteName(route.getStationFrom().getNameLv() + " - " + route.getStationTo().getNameLv());
                            webRouteTemplate.setRouteClass(route.getRouteClass());
                            webRouteTemplate.setDisableWebDiscount(route.getDisableWebDiscount());
                            webRouteTemplate.setComfort(route.getRouteClass() == RouteClass.A ? 1 : 0);
                            webRouteTemplate.setBus(route.getIsBus() ? 1 : 0);
                            webRouteTemplate.setDisallowTickets(route.getDisallowTickets());
                            webRouteTemplate.setIsWifi(routeAvailabilityService.isWifi());
                            webRouteTemplate.setIsConductor(routeAvailabilityService.isConductor());
                            webRouteTemplate.setIsPet(routeAvailabilityService.isPet());
                            webRouteTemplate.setTrainId(route.getPlannedTrain().getId());
                            webRouteTemplate.setTrainNo(route.getPlannedTrain().getNumber());
                            webRouteTemplate.setPlatformNumber(route.getPlatformNumber());
                            webRouteTemplate.setFuelType(route.getPlannedTrain().getType().name().charAt(0));
                            webRouteTemplate.setIsSkoda(route.getVehicle() != null && route.getVehicle().getVehicleSerie() != null
                                    && (route.getVehicle().getVehicleSerie().equals(SkodaType.SKODA_16Ev.getValue())
                                    || route.getVehicle().getVehicleSerie().equals(SkodaType.SKODA_Ev16.getValue())));

                            if (route.getTicketRegulation() != null && (StringUtils.isNotBlank(route.getTicketRegulation().getNameLv()) || StringUtils.isNotBlank(route.getTicketRegulation().getNameEn()))) {
                                webRouteTemplate.setTicketRegulation(new JsonViewsPublic.WebRouteTemplate.WebRouteTicketRegulationTemplate(route.getTicketRegulation().getNameLv(), route.getTicketRegulation().getNameEn()));
                            }

                            webRouteTemplate.setRouteSeatId(route.getRouteSeatLT().getId());

                            webRouteTemplate.setIsBicycleStand(route.getVehicle() != null && route.getVehicle().getCarriages().stream().anyMatch(c -> c.getBicycleHolderCount() > 0));
                            webRouteTemplate.setIsBusReplacement(routeAvailabilityService.isBusReplacement(route.getReplacements() == null || (route.getReplacements() != null && route.getReplacements().isEmpty())));
                            webRouteTemplate.setIsTransportationOfBicycle(routeAvailabilityService.isTransportationOfBicycle(route.getReplacements() == null || route.getReplacements().isEmpty()));

                            for (var replacement : route.getReplacements()) {
                                var webRouteChange = new JsonViewsPublic.WebRouteTemplate.WebRouteTrainChangeTemplate();
                                webRouteChange.setFromStopId(replacement.getFromStation().getId());
                                webRouteChange.setToStopId(replacement.getToStation().getId());

                                webRouteTemplate.getChanges().add(webRouteChange);
                            }

                            var routeStationsSorted = route.getStations().stream().sorted(Comparator.comparing(RouteStation::getSeq)).toList();
                            var isReplacementInZone = false;
                            var fillComment = false;
                            for (var routeStation : routeStationsSorted) {
                                for (var replacement : route.getReplacements()) {
                                    if (isReplacementInZone) {
                                        if (replacement.getToStation().getId().equals(routeStation.getStation().getId())) {
                                            isReplacementInZone = false;
                                            break;
                                        }
                                    } else {
                                        if (replacement.getFromStation().getId().equals(routeStation.getStation().getId())) {
                                            isReplacementInZone = true;
                                            fillComment = true;
                                            break;
                                        } else {
                                            fillComment = false;
                                        }
                                    }
                                }

                                var tripRouteStation = new JsonViewsPublic.WebRouteTemplate.WebRouteStationTemplate();
                                tripRouteStation.setStationId(routeStation.getStation().getId());
                                tripRouteStation.setName(routeStation.getStation().getNameLv());
                                tripRouteStation.setArrivalTime(routeStation.getTimeFrom());
                                tripRouteStation.setDepartureTime(routeStation.getTimeTo());
                                tripRouteStation.setSeq(routeStation.getSeq());
                                tripRouteStation.setZone(routeStation.getStation().getZone());
                                tripRouteStation.setZone2(routeStation.getStation().getZone2());
                                if (fillComment) {
                                    tripRouteStation.setIsBus(true);
                                    tripRouteStation.setCommentLv(routeStation.getStation().getCommentLv());
                                    tripRouteStation.setCommentEng(routeStation.getStation().getCommentEng());
                                } else {
                                    tripRouteStation.setIsBus(false);
                                    tripRouteStation.setCommentLv(null);
                                    tripRouteStation.setCommentEng(null);
                                }
                                webRouteTemplate.getStations().add(tripRouteStation);
                            }

                            routes.add(webRouteTemplate);
                        }
                    }
                }

                for (var route : routes) {
                    setWebRoute(result, route, startStation, endStation, ticketTypes, price, allowSellRVBTicket);
                }

                result.getTrips().sort(Comparator.comparing(trip -> {
                    var route = trip.getTripRoutes().get(0);
                    if (route.getRouteTime().isAfter(route.getStations().get(0).getDepartureTime())) {
                        return LocalDateTime.of(route.getRouteDate().plusDays(1), route.getStations().get(0).getDepartureTime());
                    }
                    return LocalDateTime.of(route.getRouteDate(), route.getStations().get(0).getDepartureTime());
                }));
            } else {
                var startStation = stationService.findByIdCached(startId);
                var endStation = stationService.findByIdCached(endId);
                var crossStation = stationService.findByIdCached(crossId);
                var fromStationRoutes = routeService.webRoutesCached(startId, onDate, false);
                var fromCrossStationRoutes = routeService.webRoutesCached(crossId, onDate, false);
                var toCrossStationRoutes = routeService.webRoutesCached(crossId, onDate, true);
                var toStationRoutes = routeService.webRoutesCached(endId, onDate, true);
                var ticketTypes = ticketTypeService.getStandardTicketTypeExcludeLT_WebRoute();
                var allowSellRVBTicket = ticketTypeService.allowSellRVBTicket_WebRoute(Formats.format(onDate));
                var isStartZoneA = startStation.getZone() != null && startStation.getZone().equals("A");
                var isEndZoneA = endStation.getZone() != null && endStation.getZone().equals("A");
                var secondPriceConstant = secondPriceConstantService.findDefault();
                result.setAllowRVBTicket(isStartZoneA && isEndZoneA && allowSellRVBTicket);

                var fromRoutes = fromStationRoutes.stream()
                        .filter(fromStationRoute -> fromCrossStationRoutes.stream()
                                .anyMatch(fromCrossStationRoute -> fromCrossStationRoute.getRouteId().equals(fromStationRoute.getRouteId())))
                        .sorted(Comparator.comparing(route -> {
                            if ((route.getRouteTimeTo().equals(LocalTime.of(0, 0, 0))
                                    || route.getRouteTimeTo().isAfter(LocalTime.of(0, 0, 0)))
                                    && route.getRouteTimeTo().isBefore(LocalTime.of(3, 0, 0))) {
                                return LocalDateTime.of(route.getRouteDate().plusDays(1), route.getRouteTimeTo());
                            }
                            return LocalDateTime.of(route.getRouteDate(), route.getRouteTimeTo());
                        }))
                        .collect(Collectors.toList());
                var toRoutes = toCrossStationRoutes.stream()
                        .filter(toCrossStationRoute -> toStationRoutes.stream()
                                .anyMatch(toStationRoute -> toStationRoute.getRouteId().equals(toCrossStationRoute.getRouteId())))
                        .collect(Collectors.toList());

                var firstHalfPrice = priceMatrixService.getPricesBetweenStations(startStation, crossStation).getPrice();
                var secondHalfPrice = priceMatrixService.getPricesBetweenStations(crossStation, endStation).getPrice();
                if (secondPriceConstant.isPresent()) {
                    secondHalfPrice = BigDecimal.valueOf(secondHalfPrice).add(BigDecimal.valueOf(secondPriceConstant.get().getValue())).doubleValue();
                }

                var index = 0;
                for (var fromRoute : fromRoutes) {
                    var nextFromRoute = index + 1 < fromRoutes.size() ? fromRoutes.get(index + 1) : null;
                    var arrival = getStationDateTime(onDate, fromRoute.getStations(), crossId);

                    var toRouteIter = toRoutes.iterator();
                    while (toRouteIter.hasNext()) {
                        var toRoute = toRouteIter.next();
                        var departure = getStationDateTime(onDate, toRoute.getStations(), crossId);

                        if (arrival.isBefore(departure)) {
                            var firstHalfDiscount = new AtomicDouble();
                            var finalFirstHalfPriceResult = new AtomicDouble();

                            if (nextFromRoute != null) {
                                var nextArrival = getStationDateTime(onDate, nextFromRoute.getStations(), crossId);

                                if (departure.isBefore(nextArrival)) {
                                    setWebRoutes(result, fromRoute, toRoute,
                                            startStation, endStation, crossStation, ticketTypes,
                                            firstHalfDiscount, firstHalfPrice,
                                            secondHalfPrice, finalFirstHalfPriceResult,
                                            allowSellRVBTicket);

                                    toRouteIter.remove();
                                } else {
                                    if (result.getTrips().isEmpty() || !result.getTrips().get(result.getTrips().size() - 1).getTripRoutes().get(0).getRouteId().equals(fromRoute.getRouteId())) {
                                        setWebRoutes(result, fromRoute, toRoute,
                                                startStation, endStation, crossStation, ticketTypes,
                                                firstHalfDiscount, firstHalfPrice,
                                                secondHalfPrice, finalFirstHalfPriceResult,
                                                allowSellRVBTicket);
                                    }
                                }
                            } else {
                                setWebRoutes(result, fromRoute, toRoute,
                                        startStation, endStation, crossStation, ticketTypes,
                                        firstHalfDiscount, firstHalfPrice,
                                        secondHalfPrice, finalFirstHalfPriceResult,
                                        allowSellRVBTicket);

                                toRouteIter.remove();
                            }
                        } else {
                            toRouteIter.remove();
                        }
                    }
                    index++;
                }

                result.getTrips().sort(Comparator.comparing(trip -> {
                    var route = ((JsonViewsPublic.WebRoutes.WebRouteWrapper) trip).getTripRoutes().get(0);
                    if (route.getRouteTime().isAfter(route.getStations().get(0).getDepartureTime())) {
                        return LocalDateTime.of(route.getRouteDate().plusDays(1), route.getStations().get(0).getDepartureTime());
                    }
                    return LocalDateTime.of(route.getRouteDate(), route.getStations().get(0).getDepartureTime());
                }).thenComparing(trip -> {
                    var route = ((JsonViewsPublic.WebRoutes.WebRouteWrapper) trip).getTripRoutes().get(1);
                    if (route.getRouteTime().isAfter(route.getStations().get(route.getStations().size() - 1).getArrivalTime())) {
                        return LocalDateTime.of(route.getRouteDate().plusDays(1), route.getStations().get(route.getStations().size() - 1).getArrivalTime());
                    }
                    return LocalDateTime.of(route.getRouteDate(), route.getStations().get(route.getStations().size() - 1).getArrivalTime());
                }));
            }

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    @PostMapping(value = {"/web-routes-free-seats"})
    @Operation(
            summary = "Atgriež reisu brīvās vietas"
    )
    public JsonViewsPublic.WebRoutesFreeSeatsWrapper getWebRoutesFreeSeats(@RequestBody JsonViewsPublic.WebRoutes.WebRouteWrapper routes,
                                                                           HttpServletResponse response) throws IOException {
        try {
            var result = new JsonViewsPublic.WebRoutesFreeSeatsWrapper();

            for (var route : routes.getTripRoutes()) {
                if (route.getIsRouteLT()) {
                    var newRoute = new JsonViewsPublic.WebRoutesFreeSeatsWrapper.WebRoutesFreeSeats();
                    newRoute.setId(route.getRouteId());

                    var routeStationsReversed = new ArrayList<>(route.getStations());
                    Collections.reverse(routeStationsReversed);

                    var startStation = route.getStations().get(0);
                    var endStation = route.getStations().get(route.getStations().size() - 1);

                    String startZone;
                    if (StringUtils.isNotBlank(startStation.getZone())) {
                        if (route.getFromRiga()) {
                            if (StringUtils.isNotBlank(startStation.getZone2())) {
                                startZone = startStation.getZone2();
                            } else {
                                startZone = startStation.getZone();
                            }
                        } else {
                            startZone = startStation.getZone();
                        }
                    } else {
                        startZone = null;
                    }

                    String stopZone;
                    if (StringUtils.isNotBlank(endStation.getZone())) {
                        if (route.getFromRiga()) {
                            stopZone = endStation.getZone();
                        } else {
                            if (StringUtils.isNotBlank(endStation.getZone2())) {
                                stopZone = endStation.getZone2();
                            } else {
                                stopZone = endStation.getZone();
                            }
                        }
                    } else {
                        stopZone = null;
                    }

                    JsonViewsPublic.WebRoutes.WebRouteStation validStartStation;
                    JsonViewsPublic.WebRoutes.WebRouteStation validEndStation;
                    if (StringUtils.isNotBlank(startZone) && StringUtils.isNotBlank(stopZone)) {
                        if (route.getFromRiga()) {
                            if (StringUtils.isNotBlank(startStation.getZone2())) {
                                validStartStation = route.getStations().stream()
                                        .filter(routeStation -> startStation.getZone2().equals(routeStation.getZone())
                                                || startStation.getZone2().equals(routeStation.getZone2()))
                                        .findFirst().orElseThrow();
                            } else {
                                validStartStation = route.getStations().stream()
                                        .filter(routeStation -> startStation.getZone().equals(routeStation.getZone())
                                                || startStation.getZone().equals(routeStation.getZone2()))
                                        .findFirst().orElseThrow();
                            }

                            validEndStation = routeStationsReversed.stream()
                                    .filter(routeStation -> endStation.getZone().equals(routeStation.getZone()))
                                    .findFirst().orElseThrow();
                        } else {
                            validStartStation = route.getStations().stream()
                                    .filter(routeStation -> startStation.getZone().equals(routeStation.getZone()))
                                    .findFirst().orElseThrow();

                            if (StringUtils.isNotBlank(endStation.getZone2())) {
                                validEndStation = routeStationsReversed.stream()
                                        .filter(routeStation -> endStation.getZone2().equals(routeStation.getZone())
                                                || endStation.getZone2().equals(routeStation.getZone2()))
                                        .findFirst().orElseThrow();
                            } else {
                                validEndStation = routeStationsReversed.stream()
                                        .filter(routeStation -> endStation.getZone().equals(routeStation.getZone())
                                                || endStation.getZone().equals(routeStation.getZone2()))
                                        .findFirst().orElseThrow();
                            }
                        }
                    } else {
                        validStartStation = route.getStations().stream()
                                .filter(routeStation -> startStation.getStationId().equals(routeStation.getStationId()))
                                .findFirst().orElseThrow();
                        validEndStation = route.getStations().stream()
                                .filter(routeStation -> endStation.getStationId().equals(routeStation.getStationId()))
                                .findFirst().orElseThrow();
                    }

                    var occupied = 0L;
                    var routeSeat = routeSeatLTRepository.findById(route.getRouteSeatId());
                    if (routeSeat.isPresent()) {
                        occupied = routeSeat.get().getRouteSeatOrderLTs().stream().filter(routeSeatOrder -> {
                            var orderStartSeq = routeSeatOrder.getFromSeq();
                            var orderEndSeq = routeSeatOrder.getToSeq();
                            return (orderStartSeq < validEndStation.getSeq() && orderEndSeq > validStartStation.getSeq());
                        }).count();

                        var freeSeats = Math.toIntExact(routeSeat.get().getTotal() - occupied);
                        newRoute.setFreeSeats(freeSeats);
                    }

                    result.getRoutes().add(newRoute);
                }
            }

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    private LocalDateTime getStationDateTime(LocalDate routeDate, List<JsonViewsPublic.WebRouteTemplate.WebRouteStationTemplate> routeStations, Long stationId) {
        var prevTime = new AtomicReference<LocalTime>();
        var stationDate = new AtomicReference<>(routeDate);
        var arrivalStation = routeStations.stream().collect(Collectors.toMap(Function.identity(), o -> {
                    if (prevTime.get() != null && prevTime.get().isAfter(o.getArrivalTime())) {
                        prevTime.set(o.getArrivalTime());
                        stationDate.set(stationDate.get().plusDays(1));
                        return stationDate.get();
                    }
                    prevTime.set(o.getArrivalTime());
                    return stationDate.get();
                })).entrySet().stream()
                .filter(routeStation -> routeStation.getKey().getStationId().equals(stationId))
                .findFirst().orElse(null);
        return LocalDateTime.of(arrivalStation.getValue(), arrivalStation.getKey().getArrivalTime());
    }

    private void setWebRoute(JsonViewsPublic.WebRoutes result, JsonViewsPublic.WebRouteTemplate webRouteTemplate,
                             Station startStation, Station endStation, List<TicketType> ticketTypes, Double price,
                             boolean allowSellRVBTicket) {
        var routeDiscounts = routeDiscountRepository.findByRouteId(webRouteTemplate.getRouteId());
        var routeSurcharges = routeSurchargeRepository.findByRouteId(webRouteTemplate.getRouteId());

        // Iekļaut vilcienus 830 ja (Rīga - Sigulda); 845 ja (Sigulda - Rīga); 865 ja (Valmiera - Rīga)
        var startStationId = startStation.getId();
        var endStationId = endStation.getId();
        if ((result.getDepartureDate().isEqual(repairDateFrom) || result.getDepartureDate().isAfter(repairDateFrom))
                && (result.getDepartureDate().isBefore(repairDateTill) || result.getDepartureDate().isEqual(repairDateTill))) {
            if (webRouteTemplate.getRouteNo().equals("830")) {
                if (startStationId.equals(1L)) {
                    startStationId = 400L;
                }
            } else if (webRouteTemplate.getRouteNo().equals("865")) {
                if (endStationId.equals(1L)) {
                    endStationId = 400L;
                }
            }
        }

        var preSurcharge = preSurcharge(webRouteTemplate.getStations(), routeSurcharges, startStationId, endStationId);
        var postSurcharge = postSurcharge(routeSurcharges);
        var extraSurcharge = BigDecimal.valueOf(preSurcharge).add(BigDecimal.valueOf(postSurcharge)).doubleValue();
        var numberOfDays = new AtomicInteger();
        var discount = new AtomicDouble();
        var finalPriceResult = new AtomicDouble();
        var finalBaggagePriceResult = new AtomicDouble();
        var finalFamily50PriceResult = new AtomicDouble();
        var finalFamily90PriceResult = new AtomicDouble();
        var applyWebDiscount = !webRouteTemplate.getDisableWebDiscount() && webRouteTemplate.getRouteClass() != RouteClass.A;

        for (var ticketType : ticketTypes) {
            if (ticketType.getType() == TicketSubType.Standard) {
                if (!ticketType.getIsBaggage()) {
                    if (ticketType.getFamilyDiscountType() == FamilyType.None) {
                        getRouteFinalPrices(routeDiscounts, ticketType, discount, numberOfDays,
                                price, preSurcharge, postSurcharge,
                                null, null,
                                applyWebDiscount, false,
                                null, finalPriceResult);
                    } else if (ticketType.getFamilyDiscountType() == FamilyType.Family50) {
                        getRouteFinalPrices(routeDiscounts, ticketType, discount, numberOfDays,
                                price, preSurcharge, postSurcharge,
                                null, null,
                                applyWebDiscount, false,
                                null, finalFamily50PriceResult);
                    } else if (ticketType.getFamilyDiscountType() == FamilyType.Family90) {
                        getRouteFinalPrices(routeDiscounts, ticketType, discount, numberOfDays,
                                price, preSurcharge, postSurcharge,
                                null, null,
                                applyWebDiscount, false,
                                null, finalFamily90PriceResult);
                    }
                } else {
                    getRouteFinalPrices(routeDiscounts, ticketType, null, numberOfDays,
                            price, preSurcharge, postSurcharge,
                            null, null,
                            applyWebDiscount, false,
                            null, finalBaggagePriceResult);

                    // round to 1 decimal place
                    finalBaggagePriceResult.set(BigDecimal.valueOf(finalBaggagePriceResult.get()).setScale(1, RoundingMode.HALF_UP).doubleValue());
                }
            }
        }

        var webRoutes = new ArrayList<JsonViewsPublic.WebRoutes.WebRoute>();
        webRoutes.add(
                createWebRoute(webRouteTemplate, startStation, endStation, routeSurcharges,
                        finalPriceResult.get(), discount.get(), extraSurcharge,
                        finalBaggagePriceResult.get(), finalFamily50PriceResult.get(), finalFamily90PriceResult.get(),
                        allowSellRVBTicket)
        );
        result.getTrips().add(new JsonViewsPublic.WebRoutes.WebRouteWrapper(webRoutes));
    }

    private void setWebRoutes(JsonViewsPublic.WebRoutes result,
                              JsonViewsPublic.WebRouteTemplate fromWebRouteTemplate,
                              JsonViewsPublic.WebRouteTemplate toWebRouteTemplate,
                              Station startStation, Station endStation, Station crossStation, List<TicketType> ticketTypes,
                              AtomicDouble firstHalfDiscount, Double firstHalfPrice,
                              Double secondHalfPrice, AtomicDouble finalFirstHalfPriceResult,
                              boolean allowSellRVBTicket) {
        var fromRouteDiscounts = routeDiscountRepository.findByRouteId(fromWebRouteTemplate.getRouteId());
        var fromRouteSurcharges = routeSurchargeRepository.findByRouteId(fromWebRouteTemplate.getRouteId());
        var firstPreSurcharge = preSurcharge(fromWebRouteTemplate.getStations(), fromRouteSurcharges, startStation.getId(), crossStation.getId());
        var firstPostSurcharge = postSurcharge(fromRouteSurcharges);
        var firstExtraSurcharge = BigDecimal.valueOf(firstPreSurcharge).add(BigDecimal.valueOf(firstPostSurcharge)).doubleValue();

        var toRouteDiscounts = routeDiscountRepository.findByRouteId(toWebRouteTemplate.getRouteId());
        var toRouteSurcharges = routeSurchargeRepository.findByRouteId(toWebRouteTemplate.getRouteId());
        var secondPreSurcharge = preSurcharge(toWebRouteTemplate.getStations(), toRouteSurcharges, crossStation.getId(), endStation.getId());
        var secondPostSurcharge = postSurcharge(toRouteSurcharges);
        var secondExtraSurcharge = BigDecimal.valueOf(secondPreSurcharge).add(BigDecimal.valueOf(secondPostSurcharge)).doubleValue();

        var secondHalfDiscount = new AtomicDouble();
        var finalSecondHalfPriceResult = new AtomicDouble();
        var numberOfDays = new AtomicInteger();
        var applyFromWebDiscount = !fromWebRouteTemplate.getDisableWebDiscount() && fromWebRouteTemplate.getRouteClass() != RouteClass.A;
        var applyToWebDiscount = !toWebRouteTemplate.getDisableWebDiscount() && toWebRouteTemplate.getRouteClass() != RouteClass.A;
        var applyWebDiscount = applyFromWebDiscount && applyToWebDiscount;

        var startInZone = StringUtils.isNotBlank(startStation.getZone());
        var endInZone = StringUtils.isNotBlank(endStation.getZone());

        for (var ticketType : ticketTypes) {
            if (startInZone || endInZone) {
                getRouteFinalPrices(fromRouteDiscounts, ticketType, firstHalfDiscount, numberOfDays,
                        firstHalfPrice, firstPreSurcharge, firstPostSurcharge,
                        secondHalfPrice, secondPreSurcharge,
                        applyWebDiscount, true,
                        null, finalFirstHalfPriceResult);
                getRouteFinalPrices(toRouteDiscounts, ticketType, secondHalfDiscount, numberOfDays,
                        secondHalfPrice, secondPreSurcharge, secondPostSurcharge,
                        firstHalfPrice, firstPreSurcharge,
                        applyWebDiscount, true,
                        null, finalSecondHalfPriceResult);
            } else {
                getRouteFinalPrices(fromRouteDiscounts, ticketType, firstHalfDiscount, numberOfDays,
                        firstHalfPrice, firstPreSurcharge, firstPostSurcharge,
                        null, null,
                        applyFromWebDiscount, true,
                        null, finalFirstHalfPriceResult);
                getRouteFinalPrices(toRouteDiscounts, ticketType, secondHalfDiscount, numberOfDays,
                        secondHalfPrice, secondPreSurcharge, secondPostSurcharge,
                        null, null,
                        applyToWebDiscount, true,
                        null, finalSecondHalfPriceResult);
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
        }

        var webRoutes = new ArrayList<JsonViewsPublic.WebRoutes.WebRoute>();
        webRoutes.add(
                createWebRoute(fromWebRouteTemplate, startStation, crossStation, fromRouteSurcharges,
                        finalFirstHalfPriceResult.get(), firstHalfDiscount.get(), firstExtraSurcharge,
                        null, null, null,
                        allowSellRVBTicket)
        );
        webRoutes.add(
                createWebRoute(toWebRouteTemplate, crossStation, endStation, toRouteSurcharges,
                        finalSecondHalfPriceResult.get(), secondHalfDiscount.get(), secondExtraSurcharge,
                        null, null, null,
                        allowSellRVBTicket)
        );
        result.getTrips().add(new JsonViewsPublic.WebRoutes.WebRouteWrapper(webRoutes));
    }

    private JsonViewsPublic.WebRoutes.WebRoute createWebRoute(JsonViewsPublic.WebRouteTemplate webRouteTemplate,
                                                              Station startStation, Station endStation,
                                                              List<RouteSurchargeDTO> routeSurcharges,
                                                              Double price, Double discount, Double extraSurcharge,
                                                              Double baggagePrice, Double family50Price, Double family90Price,
                                                              boolean allowSellRVBTicket) {
        var webRoute = new JsonViewsPublic.WebRoutes.WebRoute();
        webRoute.setRouteId(webRouteTemplate.getRouteId());
        webRoute.setScheduleId(webRouteTemplate.getScheduleId());
        webRoute.setRouteDate(webRouteTemplate.getRouteDate());
        webRoute.setRouteTime(webRouteTemplate.getRouteTimeFrom());
        webRoute.setLineId(webRouteTemplate.getLineId());
        webRoute.setFromRiga(webRouteTemplate.getFromRiga());
        webRoute.setTrainId(webRouteTemplate.getTrainId());
        webRoute.setTrainNo(webRouteTemplate.getTrainNo());
        webRoute.setRouteStationFromId(webRouteTemplate.getRouteStationFromId());
        webRoute.setRouteStationToId(webRouteTemplate.getRouteStationToId());
        webRoute.setIsSkoda(webRouteTemplate.getIsSkoda());
        webRouteTemplate.getChanges().forEach(change -> webRoute.getChanges()
                .add(new JsonViewsPublic.WebRoutes.WebRouteTrainChange(change)));
        webRoute.setIsComfort(webRouteTemplate.getIsComfort());
        webRoute.setIsRouteLT(webRouteTemplate.getIsRouteLT());
        webRoute.setRouteNo(webRouteTemplate.getRouteNo());
        webRoute.setRouteName(webRouteTemplate.getRouteName());
        webRoute.setRouteClass(webRouteTemplate.getRouteClass().name());
        webRoute.setComfort(webRouteTemplate.getComfort());
        webRoute.setBus(webRouteTemplate.getBus());
        webRoute.setFuelType(webRouteTemplate.getFuelType());
        webRoute.setDisallowTickets(webRouteTemplate.getDisallowTickets());

        var platformException = platformExceptionService.findByRoutePlanNumberCached(Formats.format(webRouteTemplate.getRouteDate()), webRouteTemplate.getRouteNo());
        var platformNumber = platformException.isPresent() ? platformException.get().getPlatformNumber() : webRouteTemplate.getPlatformNumber();
        webRoute.setTrackNumber(platformNumber);

        var routeAvailability = routeAvailabilityService.findByRouteNoAndDayCached(webRouteTemplate.getRouteNo(), webRouteTemplate.getRouteDate().getDayOfWeek().getValue());
        var compositionType = routeAvailability.isPresent() ? routeAvailability.get().getType() : routeAvailabilityService.getDefaultCompositionType(webRouteTemplate.getRouteNo());
        webRoute.setCompositionType(compositionType);

        webRoute.setIsHoist(routeAvailabilityService.isHoist(routeAvailability, compositionType, webRouteTemplate.getRouteNo(), startStation, endStation));
        webRoute.setIsForDisabledPeople(routeAvailabilityService.isForDisabledPeople(routeAvailability, compositionType, webRouteTemplate.getRouteNo(), startStation, endStation));
        var isBusReplacementStartPoint = webRouteTemplate.getChanges().stream().anyMatch(change -> change.getFromStopId().equals(endStation.getId()));
        webRoute.setIsBusReplacement(isBusReplacementStartPoint ? false : webRouteTemplate.getIsBusReplacement());
        webRoute.setIsTransportationOfBicycle(webRouteTemplate.getIsTransportationOfBicycle());
        webRoute.setIsBicycleStand(webRouteTemplate.getIsBicycleStand());
        webRoute.setIsWc(routeAvailabilityService.isWc(webRoute, compositionType, webRouteTemplate.getRouteNo()));
        webRoute.setIsWifi(webRouteTemplate.getIsWifi());
        webRoute.setIsConditioner(routeAvailabilityService.isConditioner(compositionType));
        webRoute.setIsConductor(webRouteTemplate.getIsConductor());
        webRoute.setIsPet(webRouteTemplate.getIsPet());

        var isAvailableRouteSeatLT = webRouteTemplate.getIsRouteLT() && routeSeatLTRepository.isAvailableRouteSeatLT(webRouteTemplate.getRouteId());
        webRoute.setIsAvailableRouteSeatsLT(isAvailableRouteSeatLT);

        if (webRouteTemplate.getTicketRegulation() != null) {
            webRoute.setTicketRegulation(new JsonViewsPublic.WebRoutes.WebRouteTicketRegulation(webRouteTemplate.getTicketRegulation()));
        }

        var isStartZoneA = startStation.getZone() != null && startStation.getZone().equals("A");
        var isEndZoneA = endStation.getZone() != null && endStation.getZone().equals("A");
        webRoute.setIsInZoneA(isStartZoneA && isEndZoneA && allowSellRVBTicket);
        webRoute.setStartStopId(startStation.getId());
        webRoute.setEndStopId(endStation.getId());
        webRoute.setFromZone(webRouteTemplate.getFromRiga() && StringUtils.isNotBlank(startStation.getZone2())
                ? startStation.getZone2()
                : startStation.getZone());
        webRoute.setToZone(!webRouteTemplate.getFromRiga() && StringUtils.isNotBlank(endStation.getZone2())
                ? endStation.getZone2()
                : endStation.getZone());
        webRoute.setFreeBus(startStation.getFreeBus() || endStation.getFreeBus());
        webRoute.setDiscount(discount);
        webRoute.setExtraCharge(extraSurcharge);
        webRoute.setPrice(price);
        webRoute.setBaggagePrice(baggagePrice);
        webRoute.setFamily50Price(family50Price);
        webRoute.setFamily90Price(family90Price);
        webRoute.setRouteSeatId(webRouteTemplate.getRouteSeatId());

        // Iekļaut vilcienus 830 ja (Rīga - Sigulda); 845 ja (Sigulda - Rīga); 865 ja (Valmiera - Rīga)
        var startStationId = startStation.getId();
        var endStationId = endStation.getId();
        if ((webRoute.getRouteDate().isEqual(repairDateFrom) || webRoute.getRouteDate().isAfter(repairDateFrom))
                && (webRoute.getRouteDate().isBefore(repairDateTill) || webRoute.getRouteDate().isEqual(repairDateTill))) {
            if (webRouteTemplate.getRouteNo().equals("830")) {
                if (startStationId.equals(1L)) {
                    startStationId = 400L;
                    webRoute.setStartStopId(startStationId);
                }
            } else if (webRouteTemplate.getRouteNo().equals("865")) {
                if (endStationId.equals(1L)) {
                    endStationId = 400L;
                    webRoute.setEndStopId(endStationId);
                }
            }
        }

        var routeStations = webRouteTemplate.getStations();
        var fromStationCaptured = false;
        var toStationCaptured = false;
        for (var routeStation : routeStations) {
            if (!fromStationCaptured) {
                if (routeStation.getStationId().equals(startStationId)) {
                    fromStationCaptured = true;
                    webRoute.setDeparture(routeStation.getDepartureTime());

                    var webRouteStation = new JsonViewsPublic.WebRoutes.WebRouteStation();
                    webRouteStation.setStationId(routeStation.getStationId());
                    webRouteStation.setName(routeStation.getName());
                    webRouteStation.setArrivalTime(routeStation.getArrivalTime());
                    webRouteStation.setDepartureTime(routeStation.getDepartureTime());
                    webRouteStation.setSeq(routeStation.getSeq());
                    webRouteStation.setZone(routeStation.getZone());
                    webRouteStation.setZone2(routeStation.getZone2());
                    webRouteStation.setIsBus(routeStation.getIsBus());
                    webRouteStation.setCommentLv(routeStation.getCommentLv());
                    webRouteStation.setCommentEng(routeStation.getCommentEng());
                    webRoute.getStations().add(webRouteStation);
                }
            } else if (!toStationCaptured) {
                if (routeStation.getStationId().equals(endStationId)) {
                    toStationCaptured = true;
                    webRoute.setArrival(routeStation.getArrivalTime());
                }

                var webRouteStation = new JsonViewsPublic.WebRoutes.WebRouteStation();
                webRouteStation.setStationId(routeStation.getStationId());
                webRouteStation.setName(routeStation.getName());
                webRouteStation.setArrivalTime(routeStation.getArrivalTime());
                webRouteStation.setDepartureTime(routeStation.getDepartureTime());
                webRouteStation.setSeq(routeStation.getSeq());
                webRouteStation.setZone(routeStation.getZone());
                webRouteStation.setZone2(routeStation.getZone2());
                webRouteStation.setIsBus(routeStation.getIsBus());
                webRouteStation.setCommentLv(routeStation.getCommentLv());
                webRouteStation.setCommentEng(routeStation.getCommentEng());
                webRoute.getStations().add(webRouteStation);
            }
        }

        if (webRoute.getChanges().stream().anyMatch(change -> change.getToStopId().equals(webRoute.getStations().get(0).getStationId()))) {
            webRoute.getStations().get(0).setIsBus(false);
            webRoute.getStations().get(0).setCommentLv(null);
            webRoute.getStations().get(0).setCommentEng(null);
        } else if (webRoute.getChanges().stream().anyMatch(change -> change.getFromStopId().equals(webRoute.getStations().get(webRoute.getStations().size() - 1).getStationId()))) {
            webRoute.getStations().get(webRoute.getStations().size() - 1).setIsBus(false);
            webRoute.getStations().get(webRoute.getStations().size() - 1).setCommentLv(null);
            webRoute.getStations().get(webRoute.getStations().size() - 1).setCommentEng(null);
        }

        routeSurcharges.forEach(surcharge -> webRoute.getSurcharges()
                .add(new JsonViewsPublic.WebRoutes.WebRouteSurcharge(surcharge.getValue(), surcharge.getFromStationId(), surcharge.getToStationId())));

        return webRoute;
    }

    private Double preSurcharge(List<JsonViewsPublic.WebRouteTemplate.WebRouteStationTemplate> webRouteStations, List<RouteSurchargeDTO> routeSurcharges, Long startId, Long endId) {
        var currentStartSeq = webRouteStations.stream()
                .filter(station -> station.getStationId().equals(startId))
                .map(JsonViewsPublic.WebRouteTemplate.WebRouteStationTemplate::getSeq).findFirst().orElseThrow();
        var currentEndSeq = webRouteStations.stream()
                .filter(station -> station.getStationId().equals(endId))
                .map(JsonViewsPublic.WebRouteTemplate.WebRouteStationTemplate::getSeq).findFirst().orElseThrow();
        return routeSurcharges.stream()
                .filter(surcharge -> surcharge.getFromStationId() != null && surcharge.getToStationId() != null)
                .map(surcharge -> {
                    var startSeq = webRouteStations.stream()
                            .filter(station -> station.getStationId().equals(surcharge.getFromStationId()))
                            .map(JsonViewsPublic.WebRouteTemplate.WebRouteStationTemplate::getSeq).findFirst().orElse(-1);
                    var endSeq = webRouteStations.stream()
                            .filter(station -> station.getStationId().equals(surcharge.getToStationId()))
                            .map(JsonViewsPublic.WebRouteTemplate.WebRouteStationTemplate::getSeq).findFirst().orElse(-1);

                    if (startSeq > -1 && endSeq > -1 && currentStartSeq >= startSeq && currentStartSeq <= endSeq
                        && currentEndSeq >= startSeq && currentEndSeq <= endSeq) {
                        return surcharge.getValue();
                    }
                    return 0d;
                })
                .reduce(0d, Double::sum);
    }

    private Double postSurcharge(List<RouteSurchargeDTO> routeSurcharges) {
        return routeSurcharges.stream()
                .filter(surcharge -> surcharge.getFromStationId() == null && surcharge.getToStationId() == null)
                .map(RouteSurchargeDTO::getValue)
                .reduce(0d, Double::sum);
    }

    private void getRouteFinalPrices(List<RouteDiscountDTO> routeDiscounts, TicketType ticketType, AtomicDouble discount, AtomicInteger numberOfDays,
                                     Double firstHalfPrice, Double firstPreSurcharge, Double firstPostSurcharge,
                                     Double secondHalfPrice, Double secondPreSurcharge,
                                     boolean applyWebDiscount, boolean isSecondRoute,
                                     AtomicDouble price, AtomicDouble finalPrice) {
        var priceWithoutDiscount = BigDecimal.valueOf(firstHalfPrice);
        var resultPrice = priceWithoutDiscount;
        var secondResultPrice = secondHalfPrice != null ? BigDecimal.valueOf(secondHalfPrice) : BigDecimal.ZERO;
        var webDiscount = BigDecimal.ZERO;
        var fullWebDiscount = BigDecimal.ZERO;


        if (TicketSubType.Standard.equals(ticketType.getType())) {
            if (!ticketType.getIsBaggage()) {
                // apply preSurcharges
                resultPrice = resultPrice.add(BigDecimal.valueOf(firstPreSurcharge));
                secondResultPrice = secondResultPrice.add(secondPreSurcharge != null ? BigDecimal.valueOf(secondPreSurcharge) : BigDecimal.ZERO);

                if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            secondResultPrice = secondResultPrice.subtract(discountAmount);

                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            secondResultPrice = secondResultPrice.subtract(discountAmount);

                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            secondResultPrice = secondResultPrice.subtract(discountAmount);

                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else {
                    BigDecimal discountAmount;
                    double routeDiscount = routeDiscounts.stream().map(RouteDiscountDTO::getPercents).reduce(0d, Double::sum);

                    // apply route discount
                    if (!isSecondRoute) {
                        fullWebDiscount = fullWebDiscount.add(BigDecimal.valueOf(routeDiscount));
                        discountAmount = resultPrice.multiply(BigDecimal.valueOf(routeDiscount)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount
                        fullWebDiscount = fullWebDiscount.add(webDiscount);
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                }

                // apply postSurcharges
                resultPrice = resultPrice.add(BigDecimal.valueOf(firstPostSurcharge));
            } else {
                if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                }

                var discountAmount = resultPrice.multiply(BigDecimal.valueOf(ticketType.getDiscount())).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                resultPrice = resultPrice.subtract(discountAmount);
                priceWithoutDiscount = priceWithoutDiscount.subtract(discountAmount);

                if (applyWebDiscount) {
                    if (secondHalfPrice != null) {
                        discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(ticketType.getDiscount())).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        secondResultPrice = secondResultPrice.subtract(discountAmount);

                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                    } else {
                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                    }

                    // apply web discount
                    discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                }
            }
        } else if (TicketSubType.Time.equals(ticketType.getType())) {
            if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                resultPrice = resultPrice.subtract(discountAmount);
            } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                resultPrice = resultPrice.subtract(discountAmount);
            } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                resultPrice = resultPrice.subtract(discountAmount);
            }

            numberOfDays.set(ticketType.getNumberOfDays());

            var koef = ticketType.getNumberOfTrips();
            if (koef != null && koef > 0.) {
                resultPrice = resultPrice.multiply(BigDecimal.valueOf(koef));
            }
        } else if (TicketSubType.Special.equals(ticketType.getType())) {
            if (TicketSpecialType.Riga.equals(ticketType.getSpecialType())) {

                //TODO

            } else if (TicketSpecialType.Jurmala.equals(ticketType.getSpecialType())) {
                // apply preSurcharges
                resultPrice = resultPrice.add(BigDecimal.valueOf(firstPreSurcharge));

                if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount && !isSecondRoute) {
                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount && !isSecondRoute) {
                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount && !isSecondRoute) {
                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else {
                    BigDecimal discountAmount;
                    var routeDiscount = 15d;

                    // apply route discount
                    if (!isSecondRoute) {
                        fullWebDiscount = fullWebDiscount.add(BigDecimal.valueOf(routeDiscount));
                        discountAmount = resultPrice.multiply(BigDecimal.valueOf(routeDiscount)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                }

                // apply postSurcharges
                priceWithoutDiscount = resultPrice.add(BigDecimal.valueOf(firstPostSurcharge));
                resultPrice = BigDecimal.ZERO;
            } else if (TicketSpecialType.Lietuva.equals(ticketType.getSpecialType())) {
                if (!ticketType.getIsBaggage()) {
                    // apply preSurcharges
                    resultPrice = resultPrice.add(BigDecimal.valueOf(firstPreSurcharge));
                    secondResultPrice = secondResultPrice.add(secondPreSurcharge != null ? BigDecimal.valueOf(secondPreSurcharge) : BigDecimal.ZERO);

                    if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);

                        if (applyWebDiscount) {
                            if (secondHalfPrice != null) {
                                discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                                secondResultPrice = secondResultPrice.subtract(discountAmount);

                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            } else {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            }

                            // apply web discount
                            discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }
                    } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);

                        if (applyWebDiscount) {
                            if (secondHalfPrice != null) {
                                discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                                secondResultPrice = secondResultPrice.subtract(discountAmount);

                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            } else {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            }

                            // apply web discount
                            discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }
                    } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);

                        if (applyWebDiscount) {
                            if (secondHalfPrice != null) {
                                discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                                secondResultPrice = secondResultPrice.subtract(discountAmount);

                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            } else {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            }

                            // apply web discount
                            discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }
                    } else {
                        BigDecimal discountAmount;
                        double routeDiscount = routeDiscounts.stream().map(RouteDiscountDTO::getPercents).reduce(0d, Double::sum);

                        // apply route discount
                        if (!isSecondRoute) {
                            fullWebDiscount = fullWebDiscount.add(BigDecimal.valueOf(routeDiscount));
                            discountAmount = resultPrice.multiply(BigDecimal.valueOf(routeDiscount)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }

                        if (applyWebDiscount) {
                            if (secondHalfPrice != null) {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            } else {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            }

                            // apply web discount
                            fullWebDiscount = fullWebDiscount.add(webDiscount);
                            discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }
                    }

                    // apply postSurcharges
                    resultPrice = resultPrice.add(BigDecimal.valueOf(firstPostSurcharge));
                } else {
                    if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }

                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(ticketType.getDiscount())).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                    priceWithoutDiscount = priceWithoutDiscount.subtract(discountAmount);

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(ticketType.getDiscount())).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            secondResultPrice = secondResultPrice.subtract(discountAmount);

                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                }
            }
        }


        if (discount != null) {
            discount.set(fullWebDiscount.doubleValue());
        }

        if (price != null) {
            if (TicketSubType.Standard.equals(ticketType.getType())) {
                if (firstPreSurcharge != null) {
                    priceWithoutDiscount = priceWithoutDiscount.add(BigDecimal.valueOf(firstPreSurcharge));
                }

                if (firstPostSurcharge != null) {
                    priceWithoutDiscount = priceWithoutDiscount.add(BigDecimal.valueOf(firstPostSurcharge));
                }
            }
            price.set(priceWithoutDiscount.doubleValue());
        }

        finalPrice.set(resultPrice.doubleValue());
    }
}
