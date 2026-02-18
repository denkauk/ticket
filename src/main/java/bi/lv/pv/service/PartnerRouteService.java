package bi.lv.pv.service;

import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.model.partnerRoute.PartnerRoute;
import bi.lv.pv.model.partnerRoute.PartnerRouteStation;
import bi.lv.pv.model.partnerRoute.PartnerRouteStatus;
import bi.lv.pv.model.partnerRoute.PartnerType;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.repository.PartnerRouteRepository;
import bi.lv.pv.utils.ClearCache;
import bi.lv.pv.utils.Formats;
import com.google.common.collect.ImmutableMap;
import jakarta.persistence.criteria.Predicate;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PartnerRouteService extends BaseService<PartnerRoute, PartnerRouteRepository>{

    @Autowired
    private PartnerRoutePlanService partnerRoutePlanService;

    @Autowired
    private DistributionStationService distributionStationService;

    @Autowired
    private PartnerPriceMatrixService partnerPriceMatrixService;

    @Value("${pv.distribution.link}")
    private String distributionLink;

    @Value("${pv.partner.link.elron}")
    private String elronLink;

    @Value("${pv.partner.link.ltg}")
    private String ltgLink;

    public PartnerRouteService(){
        super(PartnerRoute.class, new ImmutableMap.Builder<String, SearchMapping<PartnerRoute>>()
                .put("id", value -> (p, cq, cb) -> cb.equal(p.get("id"), Long.valueOf(value)))
                .put("number", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("number")), "%" + value.toLowerCase() + "%"))
                .put("stationFrom", value -> (p, cq, cb) -> cb.equal(p.get("stationFrom").get("id"), Long.valueOf(value)))
                .put("stationTo", value -> (p, cq, cb) -> cb.equal(p.get("stationTo").get("id"), Long.valueOf(value)))
                .put("routeStatus", value -> (p, cq, cb) -> cb.equal(p.get("routeStatus"), PartnerRouteStatus.valueOf(value)))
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

    public Iterable<PartnerRoute> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<PartnerRoute> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    public List<LocalDate> findMissingRouteDates(Long routePlanId, LocalDate[] dates) {
        List<Date> missingDates = repository.findMissingRouteDates(routePlanId, dates);
        return missingDates.stream().map(Date::toLocalDate).toList();
    }

    public List<PartnerRoute> findAllByRoutePlanId(Long routePlanId) {
        return repository.findAllByRoutePlanId(routePlanId);
    }

    public void save(final PartnerRoute route) {
        repository.save(route);
        ClearCache.clearWebCache();
    }

    public void update(final Long id, final PartnerRoute route) {
        if (route.getRouteStatus().equals(PartnerRouteStatus.CANCELLED)) {
            var dbRoute = repository.findById(id);
            dbRoute.ifPresent(value -> route.setComment(value.getComment()));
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
            route.setRouteStatus(PartnerRouteStatus.CANCELLED);
            repository.save(route);
        });
        ClearCache.clearWebCache();
    }

    @Transactional
    public void cancel(Long id, String reason){
        Optional<PartnerRoute> routeDB = repository.findById(id);
        routeDB.ifPresent(route -> {
            route.setComment(reason);
            route.setRouteStatus(PartnerRouteStatus.CANCELLED);
            repository.save(route);
        });
        ClearCache.clearWebCache();
    }

    public PartnerRoute generateCopyById(Long routeId){
        try {
            var dbRoute = get(routeId);

            var clonedRoute = (PartnerRoute) dbRoute.clone();
            clonedRoute.setId(null);
            clonedRoute.getStations().forEach(routeStation -> routeStation.setId(null));

            return clonedRoute;
        }catch (CloneNotSupportedException e){
            return new PartnerRoute();
        }
    }

    public Iterable<PartnerRoute> findAll(){
        return repository.findAll();
    }

    @Transactional
    public PartnerRoute generateRouteByPlan(Long routePlanId, LocalDate onDate) throws Exception {
        if (routePlanId == null)
            throw new Exception("Wrong param route plan");
        if (onDate == null)
            throw new Exception("Wrong param route date");

        var routePlan = partnerRoutePlanService.get(routePlanId);

        var newRoute = new PartnerRoute();
        newRoute.setNumber(routePlan.getNumber());
        newRoute.setRouteDate(onDate);
        newRoute.setStationFrom(routePlan.getStationFrom());
        newRoute.setStationTo(routePlan.getStationTo());
        newRoute.setRouteStatus(PartnerRouteStatus.OPEN);
        newRoute.setRoutePlan(routePlan);
        newRoute.setPartnerType(routePlan.getPartnerType());

        for (var routePlanStation : routePlan.getStations()) {
            var newRouteStation = new PartnerRouteStation();
            newRouteStation.setPartnerRoute(newRoute);
            newRouteStation.setStation(routePlanStation.getStation());
            newRouteStation.setSeq(routePlanStation.getSeq());
            newRouteStation.setTimeFrom(routePlanStation.getTimeFrom());
            newRouteStation.setTimeTo(routePlanStation.getTimeTo());

            if (routePlanStation.getSeq() == 0) {
                newRoute.setRouteTime(routePlanStation.getTimeTo());
            }

            newRoute.getStations().add(newRouteStation);
        }

        repository.save(newRoute);
        return newRoute;
    }

    @Transactional
    public JsonViewsPublic.PartnerWebRoutes getWebRoutes(Long startId, Long endId, LocalDate onDate) throws Exception {
        var result = new JsonViewsPublic.PartnerWebRoutes();
        result.setStartStopId(startId);
        result.setEndStopId(endId);
        result.setDepartureDate(onDate);

        var startStation = distributionStationService.get(startId);
        var endStation = distributionStationService.get(endId);

        var routes = repository.findValidRoutes(onDate, startId, endId);

        for (var route : routes) {
            result.getTrips().add(new JsonViewsPublic.PartnerWebRoutes.PartnerWebRouteWrapper(
                    createWebRoute(startStation, endStation, route)));
        }

        return result;
    }

    private Map.Entry<PartnerRouteStation, LocalDate> searchInList(Long stationId, Map<PartnerRouteStation, LocalDate> routeStations){
        if (routeStations == null || stationId == null)
            return null;

        return routeStations.entrySet().stream()
                .filter(routeStation -> routeStation.getKey().getStation().getId().equals(stationId))
                .findFirst().orElse(null);
    }

    private JsonViewsPublic.PartnerWebRoutes.PartnerWebRoute createWebRoute(DistributionStation startStation, DistributionStation endStation, PartnerRoute route) throws Exception {
        var webRoute = new JsonViewsPublic.PartnerWebRoutes.PartnerWebRoute();

        var startRouteStation = searchInList(startStation.getId(), listToMap(route));
        var endRouteStation = searchInList(endStation.getId(), listToMap(route));

        webRoute.setRouteId(route.getId());
        webRoute.setStartStopId(startStation.getId());
        webRoute.setEndStopId(endStation.getId());
        webRoute.setDeparture(startRouteStation.getKey().getTimeTo());
        webRoute.setArrival(endRouteStation.getKey().getTimeTo());
        webRoute.setRouteNo(route.getNumber());
        webRoute.setRouteStationFromId(route.getStationFrom().getId());
        webRoute.setRouteStationToId(route.getStationTo().getId());
        webRoute.setRouteNameLv(route.getStationFrom().getNameLv() + " - " + route.getStationTo().getNameLv());
        webRoute.setRouteNameEn(route.getStationFrom().getNameEn() + " - " + route.getStationTo().getNameEn());

        var startStationOpt = route.getStations().stream().filter(station -> station.getStation().getId().equals(startStation.getId())).findFirst();
        if (startStationOpt.isEmpty()) {
            throw new Exception("Start station's stationId is empty");
        }

        var endStationOpt = route.getStations().stream().filter(station -> station.getStation().getId().equals(endStation.getId())).findFirst();
        if (endStationOpt.isEmpty()) {
            throw new Exception("End station's stationId is empty");
        }

        String ticketCommerceType = null;
        String link = null;
        if (route.getPartnerType() == PartnerType.DISTRIBUTION) {
            ticketCommerceType = "distribusion";
            if (StringUtils.isNotBlank(startStation.getDistributionId()) && StringUtils.isNotBlank(endStation.getDistributionId())) {
                link = distributionLink
                        .replace("{date}", route.getRouteDate().toString())
                        .replace("{fromStation}", startStation.getDistributionId())
                        .replace("{toStation}", endStation.getDistributionId());
            }
        } else if (route.getPartnerType() == PartnerType.ELRON) {
            ticketCommerceType = "Elron";
            if (StringUtils.isNotBlank(startStation.getElronId()) && StringUtils.isNotBlank(endStation.getElronId())) {
                link = elronLink
                        .replace("{startName}", startStation.getElronId())
                        .replace("{endName}", endStation.getElronId())
                        .replace("{date}", route.getRouteDate().toString());
            }
        }
        webRoute.setTicketCommerceType(ticketCommerceType);
        webRoute.setLink(link);

        var price = partnerPriceMatrixService.getPricesBetweenStations(startStation.getId(), endStation.getId(), route.getPartnerType());
        if (price.isPresent()) {
            webRoute.setPrice(price.get().getPrice());
        } else {
            webRoute.setPrice(null);
        }

        for (var routeStation : route.getStations()) {
            if (routeStation.getSeq() >= startRouteStation.getKey().getSeq() && routeStation.getSeq() <= endRouteStation.getKey().getSeq()) {
                var tripRouteStation = new JsonViewsPublic.PartnerWebRoutes.PartnerWebRouteStation();
                tripRouteStation.setStationId(routeStation.getStation().getId());
                tripRouteStation.setName(routeStation.getStation().getNameLv());
                tripRouteStation.setArrivalTime(routeStation.getTimeFrom());
                tripRouteStation.setDepartureTime(routeStation.getTimeTo());
                webRoute.getStations().add(tripRouteStation);
            }
        }
        return webRoute;
    }

    public Map<PartnerRouteStation, LocalDate> getStations(PartnerRoute route, Long id) {
        Map<PartnerRouteStation, LocalDate> stations = listToMap(route);
        final Map.Entry<PartnerRouteStation, LocalDate> routeStation = searchInList(id, stations);
        return stations.entrySet().stream()
                .filter(routeStationEntry -> routeStationEntry.getKey().getSeq() > routeStation.getKey().getSeq())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private Map<PartnerRouteStation, LocalDate> listToMap(PartnerRoute route) {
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

    public boolean allowToSave(PartnerRoute route) {
        return repository.allowToSave(route.getNumber().trim(), route.getRouteDate(), route.getId() != null ? route.getId() : 0L);
    }

    public List<PartnerRoute> findByDateActive(LocalDate date){
        return repository.findByDateActive(date);
    }
}
