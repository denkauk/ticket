package bi.lv.pv.service;

import bi.lv.pv.model.Platform;
import bi.lv.pv.model.dto.RouteDTO;
import bi.lv.pv.model.dto.RouteReplacementDTO;
import bi.lv.pv.model.dto.RouteStationDTO;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.route.*;
import bi.lv.pv.model.routePlan.*;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.model.vehicle.SkodaType;
import bi.lv.pv.repository.LineRepository;
import bi.lv.pv.repository.RouteRepository;
import bi.lv.pv.repository.RouteSeatOrderLTRepository;
import bi.lv.pv.utils.ClearCache;
import bi.lv.pv.utils.Formats;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.google.common.collect.ImmutableMap;
import jakarta.persistence.criteria.Predicate;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RouteService extends BaseService<Route, RouteRepository>{

    private static final Logger LOGGER = LoggerFactory.getLogger(RouteService.class);

    @Autowired
    private RoutePlanService routePlanService;

    @Autowired
    private LineRepository lineRepository;

    @Autowired
    private PlatformService platformService;

    @Autowired
    private PlatformExceptionService platformExceptionService;

    @Autowired
    private RouteSeatOrderLTRepository routeSeatOrderLTRepository;

    @Autowired
    private RouteAvailabilityService routeAvailabilityService;

    public RouteService(){
        super(Route.class, new ImmutableMap.Builder<String, SearchMapping<Route>>()
                .put("id", value -> (p, cq, cb) -> cb.equal(p.get("id"), Long.valueOf(value)))
                .put("number", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("number")), "%" + value.toLowerCase() + "%"))
                .put("stationFrom", value -> (p, cq, cb) -> cb.equal(p.get("stationFrom").get("id"), Long.valueOf(value)))
                .put("stationTo", value -> (p, cq, cb) -> cb.equal(p.get("stationTo").get("id"), Long.valueOf(value)))
                .put("routeStatus", value -> (p, cq, cb) -> cb.equal(p.get("routeStatus"), RouteStatus.valueOf(value)))
                .put("comment", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("comment")), "%" + value.toLowerCase() + "%"))
                .put("dateFrom", value -> (p, cq, cb) -> {
                    LocalDate filterDateFrom = LocalDate.parse(value, Formats.dateFormat);
                    LocalDateTime filterDateTimeFrom = LocalDateTime.of(filterDateFrom, LocalTime.of(3, 0, 0));
                    var exp = cb.concat(cb.concat(p.get("routeDate").as(String.class), " "), p.get("routeTime").as(String.class)).as(LocalDateTime.class);

                    Predicate pr1 = cb.greaterThan(exp, filterDateTimeFrom);
                    Predicate pr2 = cb.equal(exp, filterDateTimeFrom);

                    return cb.or(pr1, pr2);
                })
                .put("dateTo", value -> (p, cq, cb) -> {
                    LocalDate filterDateTo = LocalDate.parse(value, Formats.dateFormat);
                    LocalDateTime filterDateTimeTo = LocalDateTime.of(filterDateTo.plusDays(1), LocalTime.of(2, 59, 59));
                    var exp = cb.concat(cb.concat(p.get("routeDate").as(String.class), " "), p.get("routeTime").as(String.class)).as(LocalDateTime.class);

                    Predicate pr1 = cb.lessThan(exp, filterDateTimeTo);
                    Predicate pr2 = cb.equal(exp, filterDateTimeTo);

                    return cb.or(pr1, pr2);
                })
                .build());
    }

    public Iterable<Route> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<Route> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    public List<LocalDate> findMissingRouteDates(Long routePlanId, LocalDate[] dates) {
        List<Date> missingDates = repository.findMissingRouteDates(routePlanId, dates);
        return missingDates.stream().map(Date::toLocalDate).toList();
    }

    public Route findByRouteDateAndNumber(LocalDate date, String number) {
        return repository.findByRouteDateAndNumber(date, number);
    }

    public Route findByRouteDateAndPartialNumber(LocalDate date, String number) {
        return repository.findByRouteDateAndPartialNumber(date, number);
    }

    public Iterable<Route> findByDate(LocalDate date){
        return repository.findByRouteDateOrderByRouteTimeAsc(date);
    }

    public Route findAdditionalRouteFromRiga(LocalDateTime startDateTime, Long startStopId, Long endStopId) {
        return repository.findAdditionalRouteFromRiga(startDateTime, startStopId, endStopId);
    }

    public Route findAdditionalRouteToRiga(LocalDateTime startDateTime, Long startStopId, Long endStopId) {
        return repository.findAdditionalRouteToRiga(startDateTime, startStopId, endStopId);
    }

    public List<Route> findAllByRoutePlanId(Long routePlanId) {
        return repository.findAllByRoutePlanId(routePlanId);
    }

    public List<Route> findAllCurrentlyActive() {
        return repository.findAllCurrentlyActive();
    }

    public List<Route> findByDateLT(LocalDate date) {
        return repository.findByDateLT(date);
    }

    public Route findCombinedRouteByDateAndNumber(LocalDate date, String routeNo) {
        return repository.findCombinedRouteByDateAndNumber(date, routeNo);
    }

    public List<RouteDTO> findRoutesForNext10Days(Long stationId) {
        return repository.findRoutesForNext10Days(stationId);
    }

    public List<RouteDTO> findRoutesForSpecificDay(LocalDate routeDate, Long stationId, Boolean fromRiga) {
        return repository.findRoutesForSpecificDay(routeDate, stationId, fromRiga);
    }

    public List<RouteDTO> findRoutesForSpecificDay(LocalDate routeDate) {
        return repository.findRoutesForSpecificDay(routeDate);
    }

    public List<Route> findByDateActive(LocalDate date) {
        return repository.findByDateActive(date);
    }

    public List<Route> findAllActive() {
        return repository.findAllActive();
    }

    public void save(final Route route) {
        route.getStations().stream().max(Comparator.comparing(RouteStation::getSeq))
                .ifPresent(station -> route.setRouteTimeTo(station.getTimeFrom()));

        try {
            var fromRiga = isFromRiga(route.getLine(), route.getStationFrom().getId(), route.getStationTo().getId());
            route.setFromRiga(fromRiga);
        } catch (Exception e) {
            e.printStackTrace();
        }

        repository.save(route);
        ClearCache.clearWebCache();
    }

    public void update(final Long id, final Route route) {
        if (route.getRouteStatus().equals(RouteStatus.CANCELLED)) {
            var dbRoute = repository.findById(id);
            dbRoute.ifPresent(value -> route.setComment(value.getComment()));
        }

        route.getStations().stream().max(Comparator.comparing(RouteStation::getSeq))
                .ifPresent(station -> route.setRouteTimeTo(station.getTimeFrom()));

        try {
            var fromRiga = isFromRiga(route.getLine(), route.getStationFrom().getId(), route.getStationTo().getId());
            route.setFromRiga(fromRiga);
        } catch (Exception e) {
            e.printStackTrace();
        }

        repository.save(route);
        ClearCache.clearWebCache();
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
        ClearCache.clearWebCache();
    }

    @Transactional
    public void cancelChecked(List<Long> ids) {
        var routes = repository.findAllById(ids);
        routes.forEach(route -> {
            route.setRouteStatus(RouteStatus.CANCELLED);
            repository.save(route);
        });
        ClearCache.clearWebCache();
    }

    @Transactional
    public void cancel(Long id, String reason){
        Optional<Route> routeDB = repository.findById(id);
        routeDB.ifPresent(route -> {
            route.setComment(reason);
            route.setRouteStatus(RouteStatus.CANCELLED);
            repository.save(route);
        });
        ClearCache.clearWebCache();
    }

    public Route generateCopyById(Long routeId){
        try {
            Route dbRoute = get(routeId);

            Route clonedRoute = (Route) dbRoute.clone();
            clonedRoute.setId(null);
            clonedRoute.getRouteSeatLT().setId(null);
            clonedRoute.getRouteSeatLT().getRouteSeatOrderLTs().clear();
            clonedRoute.getStations().forEach(routeStation -> routeStation.setId(null));
            clonedRoute.getReplacements().forEach(routeReplacement -> routeReplacement.setId(null));
            clonedRoute.getDiscounts().forEach(routeDiscount -> routeDiscount.setId(null));
            clonedRoute.getSurcharges().forEach(routeSurcharge -> routeSurcharge.setId(null));
            clonedRoute.getReplacements().forEach(replacement -> replacement.setId(null));

            return clonedRoute;
        }catch (CloneNotSupportedException e){
            return new Route();
        }
    }

    public Iterable<Route> findAll(){
        return repository.findAll();
    }

    public Optional<Route> getById(Long id) {
        return repository.findById(id);
    }

    public Optional<Route> validRoute(LocalDate routeDate, Long validFromStationId, Long validToStationId) {
        return repository.validRoute(routeDate, validFromStationId, validToStationId);
    }

    @Transactional
    public Route generateRouteByPlan(Long routePlanId, LocalDate onDate) throws Exception {
        if (routePlanId == null)
            throw new Exception("Wrong param route plan");
        if (onDate == null)
            throw new Exception("Wrong param route date");

        RoutePlan routePlan = routePlanService.get(routePlanId);

        final Route newRoute = new Route();
        newRoute.setScheduleId(routePlan.getScheduleId());
        newRoute.setNumber(routePlan.getNumber());
        newRoute.setRouteDate(onDate);
        newRoute.setStationFrom(routePlan.getStationFrom());
        newRoute.setStationTo(routePlan.getStationTo());
        newRoute.setPlannedTrain(routePlan.getTrain());
        newRoute.setLine(routePlan.getLine());
        newRoute.setIsAccessCityCenter(routePlan.getIsAccessCityCenter());
        newRoute.setRouteStatus(RouteStatus.OPEN);
        newRoute.setRouteClass(routePlan.getRouteClass());
        newRoute.setRoutePlan(routePlan);
        newRoute.setIsBus(routePlan.getIsBus());
        newRoute.setDisallowTickets(routePlan.getDisallowTickets());
        newRoute.setDisableWebDiscount(routePlan.getDisableWebDiscount());
        newRoute.getRouteSeatLT().setTotal(routePlan.getTotalRouteSeatLT());
        newRoute.setIsRouteLT(routePlan.getIsRouteLT());
        newRoute.setTicketRegulation(routePlan.getTicketRegulation());

        var fromRiga = isFromRiga(routePlan.getLine(), routePlan.getStationFrom().getId(), routePlan.getStationTo().getId());
        newRoute.setFromRiga(fromRiga);

        var platformNumber = "";
        var platform = platformService.findByRoutePlanNumber(onDate, routePlan.getNumber());
        if (platform.isPresent()) {
            platformNumber = platform.get().getPlatformNumber();
        }
        newRoute.setPlatformNumber(platformNumber);

        for (RoutePlanStation routePlanStation : routePlan.getStations()) {
            RouteStation newRouteStation = new RouteStation();
            newRouteStation.setRoute(newRoute);
            newRouteStation.setStation(routePlanStation.getStation());
            newRouteStation.setSeq(routePlanStation.getSeq());
            newRouteStation.setTimeFrom(routePlanStation.getTimeFrom());
            newRouteStation.setTimeTo(routePlanStation.getTimeTo());

            if (routePlanStation.getSeq() == 0) {
                newRoute.setRouteTime(routePlanStation.getTimeTo());
            }
            newRoute.setRouteTimeTo(routePlanStation.getTimeFrom());

            newRoute.getStations().add(newRouteStation);
        }

        for (RoutePlanReplacement routePlanReplacement : routePlan.getReplacements()) {
            RouteReplacement newRouteReplacement = new RouteReplacement();
            newRouteReplacement.setRoute(newRoute);
            newRouteReplacement.setFromStation(routePlanReplacement.getFromStation());
            newRouteReplacement.setToStation(routePlanReplacement.getToStation());
            newRouteReplacement.setAction(routePlanReplacement.getAction());
            newRouteReplacement.setType(routePlanReplacement.getType());
            newRouteReplacement.setFuel(routePlanReplacement.getFuel());

            newRoute.getReplacements().add(newRouteReplacement);
        }

        for (RoutePlanDiscount routePlanDiscount : routePlan.getDiscounts()) {
            RouteDiscount newRouteDiscount = new RouteDiscount();
            newRouteDiscount.setRoute(newRoute);
            newRouteDiscount.setDiscount(routePlanDiscount.getDiscount());
            newRouteDiscount.setPercents(routePlanDiscount.getPercents());

            newRoute.getDiscounts().add(newRouteDiscount);
        }

        for (RoutePlanSurcharge routePlanSurcharge : routePlan.getSurcharges()) {
            RouteSurcharge newRouteSurcharge = new RouteSurcharge();
            newRouteSurcharge.setRoute(newRoute);
            newRouteSurcharge.setSurcharge(routePlanSurcharge.getSurcharge());
            newRouteSurcharge.setValue(routePlanSurcharge.getValue());
            newRouteSurcharge.setFromStation(routePlanSurcharge.getFromStation());
            newRouteSurcharge.setToStation(routePlanSurcharge.getToStation());

            newRoute.getSurcharges().add(newRouteSurcharge);
        }

        repository.save(newRoute);
        return newRoute;
    }

    @Transactional
    public List<Long> getCrossStations(Long startId, Long endId) {
        var stationsOnSameLine = lineRepository.existsStationsOnSameLine(startId, endId);

        if (!stationsOnSameLine) {
            var fromLine = lineRepository.findFirstByStations(startId, 1L);
            var toLine = lineRepository.findFirstByStations(1L, endId);

            if (fromLine != null && toLine != null && !fromLine.getId().equals(toLine.getId())) {
                return fromLine.getLineStations().stream()
                        .filter(fromStation -> toLine.getLineStations().stream()
                                .anyMatch(toStation -> fromStation.getStation().getId().equals(toStation.getStation().getId())))
                        .map(lineStation -> lineStation.getStation().getId())
                        .distinct()
                        .sorted(Collections.reverseOrder())
                        .collect(Collectors.toCollection(ArrayList::new));
            }
        }
        return new ArrayList<>();
    }

    @Transactional
    public JsonViewsPublic.Route getRoute(String routeNo) throws Exception {
        var result = new JsonViewsPublic.Route();

        var route = repository.findByNumberAndRouteDate(routeNo, LocalDate.now(ZoneId.of("Europe/Riga")));
        if (route == null) {
            throw new Exception("Route with No: " + routeNo.trim() + " for today doesn't exist");
        }

        var startRouteStation = searchInList(route.getStationFrom().getId(), listToMap(route));
        var endRouteStation = searchInList(route.getStationTo().getId(), listToMap(route));

        result.setRouteId(route.getId());
        result.setRouteNo(route.getNumber());
        result.setStartStopId(route.getStationFrom().getId());
        result.setEndStopId(route.getStationTo().getId());
        result.setDeparture(startRouteStation != null ? startRouteStation.getKey().getTimeTo() : null);
        result.setArrival(endRouteStation != null ? endRouteStation.getKey().getTimeFrom() : null);

        var platformNumber = route.getPlatformNumber();
        var platformException = platformExceptionService.findByRoutePlanNumberCached(Formats.format(route.getRouteDate()), route.getNumber());
        if (platformException.isPresent()) {
            platformNumber = platformException.get().getPlatformNumber();
        }
        result.setTrackNumber(platformNumber);
        result.setRouteName(route.getStationFrom().getNameLv() + " - " + route.getStationTo().getNameLv());

        for (var routeStation : route.getStations()) {
            if (startRouteStation != null && endRouteStation != null
                    && routeStation.getSeq() >= startRouteStation.getKey().getSeq() && routeStation.getSeq() <= endRouteStation.getKey().getSeq()) {
                var trainRouteStation = new JsonViewsPublic.Route.RouteStation();
                trainRouteStation.setStationId(routeStation.getStation().getId());
                trainRouteStation.setName(routeStation.getStation().getNameLv());
                trainRouteStation.setArrivalTime(routeStation.getTimeFrom());
                result.getStations().add(trainRouteStation);
            }
        }

        return result;
    }

    private Map.Entry<RouteStation, LocalDate> searchInList(Long stationId, Map<RouteStation, LocalDate> routeStations){
        if (routeStations == null || stationId == null)
            return null;

        return routeStations.entrySet().stream()
                .filter(routeStation -> routeStation.getKey().getStation().getId().equals(stationId))
                .findFirst().orElse(null);
    }

    public Map<RouteStation, LocalDate> getStations(Route route, Long id) {
        Map<RouteStation, LocalDate> stations = listToMap(route);
        final Map.Entry<RouteStation, LocalDate> routeStation = searchInList(id, stations);
        return stations.entrySet().stream()
                .filter(routeStationEntry -> routeStationEntry.getKey().getSeq() > routeStation.getKey().getSeq())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public boolean isInSurchargeRange(Route route, Station surchargeStationFrom, Station surchargeStationTo, Long startStopId, Long endStopId) {
        if (surchargeStationFrom == null && surchargeStationTo == null) {
            return true;
        }

        if (surchargeStationFrom == null || surchargeStationTo == null) {
            return false;
        }

        var currentStartSeq = route.getStations().stream()
                .filter(station -> station.getStation().getId().equals(startStopId))
                .map(RouteStation::getSeq).findFirst().orElseThrow();
        var currentEndSeq = route.getStations().stream()
                .filter(station -> station.getStation().getId().equals(endStopId))
                .map(RouteStation::getSeq).findFirst().orElseThrow();

        var startSeq = route.getStations().stream()
                .filter(station -> station.getStation().getId().equals(surchargeStationFrom.getId()))
                .map(RouteStation::getSeq).findFirst().orElse(-1);
        var endSeq = route.getStations().stream()
                .filter(station -> station.getStation().getId().equals(surchargeStationTo.getId()))
                .map(RouteStation::getSeq).findFirst().orElse(-1);

        return startSeq > -1 && endSeq > -1 && currentStartSeq >= startSeq && currentStartSeq <= endSeq
                && currentEndSeq >= startSeq && currentEndSeq <= endSeq;
    }

    public Double preSurcharge(Route route, Long startStopId, Long endStopId) {
        var currentStartSeq = route.getStations().stream()
                .filter(station -> station.getStation().getId().equals(startStopId))
                .map(RouteStation::getSeq).findFirst().orElseThrow();
        var currentEndSeq = route.getStations().stream()
                .filter(station -> station.getStation().getId().equals(endStopId))
                .map(RouteStation::getSeq).findFirst().orElseThrow();
        return route.getSurcharges().stream()
                .filter(surcharge -> surcharge.getFromStation() != null && surcharge.getToStation() != null)
                .map(surcharge -> {
                    var startSeq = route.getStations().stream()
                            .filter(station -> station.getStation().getId().equals(surcharge.getFromStation().getId()))
                            .map(RouteStation::getSeq).findFirst().orElse(-1);
                    var endSeq = route.getStations().stream()
                            .filter(station -> station.getStation().getId().equals(surcharge.getToStation().getId()))
                            .map(RouteStation::getSeq).findFirst().orElse(-1);

                    if (startSeq > -1 && endSeq > -1 && currentStartSeq >= startSeq && currentStartSeq <= endSeq
                            && currentEndSeq >= startSeq && currentEndSeq <= endSeq) {
                        return surcharge.getValue();
                    }
                    return 0d;
                })
                .reduce(0d, Double::sum);
    }

    public Double postSurcharge(Route route) {
        return route.getSurcharges().stream()
                .filter(surcharge -> surcharge.getFromStation() == null && surcharge.getToStation() == null)
                .map(RouteSurcharge::getValue)
                .reduce(0d, Double::sum);
    }

    public Boolean isFromRiga(Line line, Long startStationId, Long endStationId) throws Exception {
        var fromLineStation = line.getLineStations().stream()
                .filter(lineStation -> lineStation.getStation().getId().equals(startStationId))
                .findFirst();
        var toLineStation = line.getLineStations().stream()
                .filter(lineStation -> lineStation.getStation().getId().equals(endStationId))
                .findFirst();

        if (fromLineStation.isEmpty()) {
            throw new Exception("Line with ID=" + line.getId() + " doesn't have station with ID=" + startStationId);
        }

        if (toLineStation.isEmpty()) {
            throw new Exception("Line with ID=" + line.getId() + " doesn't have station with ID=" + endStationId);
        }

        return fromLineStation.get().getSeq() <= toLineStation.get().getSeq();
    }

    private Map<RouteStation, LocalDate> listToMap(Route route) {
        final AtomicReference<LocalTime> prevTime = new AtomicReference<>();
        final AtomicReference<LocalDate> stationDate = new AtomicReference<>(route.getRouteDate());
        return route.getStations()
                .stream().collect(Collectors.toMap(Function.identity(), o -> {
                    if (prevTime.get() != null && prevTime.get().isAfter(o.getTimeFrom())) {
                        stationDate.set(stationDate.get().plusDays(1));
                        return stationDate.get();
                    }
                    prevTime.set(o.getTimeFrom());
                    return stationDate.get();
                }));
    }

    public boolean allowToSave(Route route) {
        return repository.allowToSave(route.getNumber().trim(), route.getRouteDate(), route.getId() != null ? route.getId() : 0L);
    }

    public List<Route> possibleSubscriptionTicketRoutes(Long validFromStationId, Long validToStationId, LocalDate routeDate) {
        return possibleSubscriptionTicketRoutes(validFromStationId, validToStationId, -1L, -1L, routeDate);
    }

    public List<Route> possibleSubscriptionTicketRoutes(Long validFromStationId, Long validToStationId,
                                                        Long fromStationId, Long toStationId, LocalDate routeDate) {
        return repository.possibleSubscriptionTicketRoutes(validFromStationId, validToStationId, fromStationId, toStationId, routeDate);
    }

    public List<Route> possibleStandardTicketRoutes(Long validFromStationId, Long validToStationId, LocalDate routeDate, Long routeId) {
        return possibleStandardTicketRoutes(validFromStationId, validToStationId, -1L, -1L, routeDate, routeId, null);
    }

    public List<Route> possibleStandardTicketRoutes(Long validFromStationId, Long validToStationId, LocalDate routeDate, Long routeId, Long additionalRouteId) {
        return possibleStandardTicketRoutes(validFromStationId, validToStationId, -1L, -1L, routeDate, routeId, additionalRouteId);
    }

    public List<Route> possibleStandardTicketRoutes(Long validFromStationId, Long validToStationId,
                                                    Long fromStationId, Long toStationId, LocalDate routeDate,
                                                    Long routeId, Long additionalRouteId) {
        if (additionalRouteId == null) {
            return repository.possibleStandardTicketRoute(validFromStationId, validToStationId, fromStationId, toStationId, routeDate, routeId);
        }
        return repository.possibleStandardTicketRoutes(validFromStationId, validToStationId, fromStationId, toStationId, routeDate, routeId, additionalRouteId);
    }

    @Transactional
    public void deleteRouteSeatOrderLT(Long id) {
        routeSeatOrderLTRepository.deleteById(id);
    }

    @Transactional
    public void deleteRouteSeatOrderLT(Long id, Platform platform) {
        routeSeatOrderLTRepository.deleteByIdAndPlatform(id, platform);
    }

    @Cacheable(value = "webRoutes", key = "#stationId + ':' + #routeDate + ':' + #fromRiga")
    public List<JsonViewsPublic.WebRouteTemplate> webRoutesCached(Long stationId, LocalDate routeDate, Boolean fromRiga) {
        var result = new ArrayList<JsonViewsPublic.WebRouteTemplate>();
        var routes = findRoutesForSpecificDay(routeDate, stationId, fromRiga);
        var index = 1;
        for (var route : routes) {
            LOGGER.debug("{} -> {}[{}/{}] : YES", stationId, route.getRouteNumber(), index, routes.size());

            var webRouteTemplate = setWebRouteTemplate(route);

            result.add(webRouteTemplate);
            index++;
        }

        return result;
    }

    @Cacheable(value = "webRoutes", key = "#station.id + ':' + #routeDate + ':' + #fromRiga")
    public List<JsonViewsPublic.WebRouteTemplate> createWebRoutesCache(Station station, LocalDate routeDate, Boolean fromRiga,
                                                                       List<RouteDTO> routes, int stationIndex, int stationSize) {
        var result = new ArrayList<JsonViewsPublic.WebRouteTemplate>();
        var routeIndex = 1;
        for (var route : routes) {
            LOGGER.debug("{}:{}:{}[{}/{}] -> {}[{}/{}]", station.getNameLv(), routeDate, fromRiga, stationIndex, stationSize,
                    route.getRouteNumber(), routeIndex, routes.size());

            var webRouteTemplate = setWebRouteTemplate(route);

            result.add(webRouteTemplate);
            routeIndex++;
        }

        return result;
    }

    private JsonViewsPublic.WebRouteTemplate setWebRouteTemplate(RouteDTO route) {
        var webRouteTemplate = new JsonViewsPublic.WebRouteTemplate();
        webRouteTemplate.setRouteId(route.getId());
        webRouteTemplate.setScheduleId(route.getScheduleId());
        webRouteTemplate.setRouteDate(route.getRouteDate());
        webRouteTemplate.setRouteTimeFrom(route.getRouteTimeFrom());
        webRouteTemplate.setRouteTimeTo(route.getRouteTimeTo());
        webRouteTemplate.setLineId(route.getLineId());
        webRouteTemplate.setRouteStationFromId(route.getStationFromId());
        webRouteTemplate.setRouteStationToId(route.getStationToId());
        webRouteTemplate.setFromRiga(route.getFromRiga());
        webRouteTemplate.setIsComfort(route.getRouteClass() == RouteClass.A);
        webRouteTemplate.setIsRouteLT(route.getIsRouteLT());
        webRouteTemplate.setRouteNo(route.getRouteNumber());
        webRouteTemplate.setRouteName(route.getStationFromNameLv() + " - " + route.getStationToNameLv());
        webRouteTemplate.setRouteClass(route.getRouteClass());
        webRouteTemplate.setDisableWebDiscount(route.getDisableWebDiscount());
        webRouteTemplate.setComfort(route.getRouteClass() == RouteClass.A ? 1 : 0);
        webRouteTemplate.setBus(route.getIsBus() ? 1 : 0);
        webRouteTemplate.setDisallowTickets(route.getDisallowTickets());
        webRouteTemplate.setIsWifi(routeAvailabilityService.isWifi());
        webRouteTemplate.setIsConductor(routeAvailabilityService.isConductor());
        webRouteTemplate.setIsPet(routeAvailabilityService.isPet());
        webRouteTemplate.setTrainId(route.getTrainId());
        webRouteTemplate.setTrainNo(route.getTrainNumber());
        webRouteTemplate.setPlatformNumber(route.getPlatformNumber());
        webRouteTemplate.setFuelType(route.getTrainType().name().charAt(0));
        webRouteTemplate.setIsSkoda(route.getVehicleSerie() != null
                && (route.getVehicleSerie().equals(SkodaType.SKODA_16Ev.getValue())
                || route.getVehicleSerie().equals(SkodaType.SKODA_Ev16.getValue())));

        if (StringUtils.isNotBlank(route.getTicketRegulationNameLv()) || StringUtils.isNotBlank(route.getTicketRegulationNameEn())) {
            webRouteTemplate.setTicketRegulation(new JsonViewsPublic.WebRouteTemplate.WebRouteTicketRegulationTemplate(route.getTicketRegulationNameLv(), route.getTicketRegulationNameEn()));
        }

        webRouteTemplate.setRouteSeatId(route.getRouteSeatId());

        webRouteTemplate.setIsBicycleStand(route.getIsBicycleHolder());
        webRouteTemplate.setIsBusReplacement(routeAvailabilityService.isBusReplacement(route.getReplacements() == null || (route.getReplacements() != null && route.getReplacements().isEmpty())));
        webRouteTemplate.setIsTransportationOfBicycle(routeAvailabilityService.isTransportationOfBicycle(route.getReplacements() == null || route.getReplacements().isEmpty()));

        var mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .setSerializationInclusion(JsonInclude.Include.NON_NULL);
        var routeReplacements = route.getReplacements() != null
                ? route.getReplacements().stream().map(map -> mapper.convertValue(map, RouteReplacementDTO.class)).toList()
                : new ArrayList<RouteReplacementDTO>();
        for (var replacement : routeReplacements) {
            var webRouteChange = new JsonViewsPublic.WebRouteTemplate.WebRouteTrainChangeTemplate();
            webRouteChange.setFromStopId(replacement.getFromStationId());
            webRouteChange.setToStopId(replacement.getToStationId());
            webRouteChange.setType(replacement.getType());
            webRouteChange.setAction(replacement.getAction());
            webRouteChange.setFuel(replacement.getFuel());

            webRouteTemplate.getChanges().add(webRouteChange);
        }

        var isReplacementInZone = false;
        var fillComment = false;
        var routeStations = route.getStations() != null
                ? route.getStations().stream().map(map -> mapper.convertValue(map, RouteStationDTO.class)).toList()
                : new ArrayList<RouteStationDTO>();
        for (var routeStation : routeStations) {
            for (var replacement : routeReplacements) {
                if (isReplacementInZone) {
                    if (replacement.getToStationId().equals(routeStation.getStationId())) {
                        isReplacementInZone = false;
                        break;
                    }
                } else {
                    if (replacement.getFromStationId().equals(routeStation.getStationId())) {
                        isReplacementInZone = true;
                        fillComment = true;
                        break;
                    } else {
                        fillComment = false;
                    }
                }
            }

            var tripRouteStation = new JsonViewsPublic.WebRouteTemplate.WebRouteStationTemplate();
            tripRouteStation.setStationId(routeStation.getStationId());
            tripRouteStation.setName(routeStation.getNameLv());
            tripRouteStation.setArrivalTime(routeStation.getTimeFrom());
            tripRouteStation.setDepartureTime(routeStation.getTimeTo());
            tripRouteStation.setSeq(routeStation.getSeq());
            tripRouteStation.setZone(routeStation.getZone());
            tripRouteStation.setZone2(routeStation.getZone2());
            if (fillComment) {
                tripRouteStation.setIsBus(true);
                tripRouteStation.setCommentLv(routeStation.getCommentLv());
                tripRouteStation.setCommentEng(routeStation.getCommentEng());
            } else {
                tripRouteStation.setIsBus(false);
                tripRouteStation.setCommentLv(null);
                tripRouteStation.setCommentEng(null);
            }
            webRouteTemplate.getStations().add(tripRouteStation);
        }

        return webRouteTemplate;
    }
}
