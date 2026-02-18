package bi.lv.pv.service;

import bi.lv.pv.model.routePlan.RoutePlan;
import bi.lv.pv.model.routePlan.RoutePlanStation;
import bi.lv.pv.model.routePlan.RoutePlanStatus;
import bi.lv.pv.model.routePlan.RoutePlanSurcharge;
import bi.lv.pv.repository.RoutePlanRepository;
import bi.lv.pv.utils.Formats;
import com.google.common.collect.ImmutableMap;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class RoutePlanService extends BaseService<RoutePlan, RoutePlanRepository>{

    public RoutePlanService(){
        super(RoutePlan.class, new ImmutableMap.Builder<String, SearchMapping<RoutePlan>>()
                .put("number", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("number")), "%" + value.toLowerCase() + "%"))
                .put("stationFrom", value -> (p, cq, cb) -> cb.equal(p.get("stationFrom").get("id"), Long.valueOf(value)))
                .put("stationTo", value -> (p, cq, cb) -> cb.equal(p.get("stationTo").get("id"), Long.valueOf(value)))
                .put("dateFrom", value -> (p, cq, cb) -> {
                    LocalDate filterDateFrom = LocalDate.parse(value, Formats.dateFormat);
                    LocalDateTime filterDateTimeFrom = LocalDateTime.of(filterDateFrom, LocalTime.of(3, 0, 0));
                    var exp = cb.concat(cb.concat(p.get("dateFrom").as(String.class), " "), p.get("timeFrom").as(String.class)).as(LocalDateTime.class);

                    Predicate pr1 = cb.greaterThan(exp, filterDateTimeFrom);
                    Predicate pr2 = cb.equal(exp, filterDateTimeFrom);

                    return cb.or(pr1, pr2);
                })
                .put("dateTo", value -> (p, cq, cb) -> {
                    LocalDate filterDateTo = LocalDate.parse(value, Formats.dateFormat);
                    LocalDateTime filterDateTimeTo = LocalDateTime.of(filterDateTo.plusDays(1), LocalTime.of(2, 59, 59));
                    var exp = cb.concat(cb.concat(p.get("dateFrom").as(String.class), " "), p.get("timeFrom").as(String.class)).as(LocalDateTime.class);

                    Predicate pr1 = cb.lessThan(exp, filterDateTimeTo);
                    Predicate pr2 = cb.equal(exp, filterDateTimeTo);

                    return cb.or(pr1, pr2);
                })
                .put("dateExcept", value -> (p, cq, cb) -> cb.like(p.get("dateExcept"), "%" + value + "%"))
                .build());
    }

    public Iterable<RoutePlan> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<RoutePlan> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    public List<RoutePlan> findAllActive() {
        return repository.findAllActive();
    }

    public List<RoutePlan> findAllActiveByTimeStamp(LocalDateTime syncDateTime) {
        return repository.findAllActiveByTimeStamp(syncDateTime);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    @Transactional
    public void cancelChecked(List<Long> ids) {
        var routes = repository.findAllById(ids);
        routes.forEach(route -> {
            route.setRoutePlanStatus(RoutePlanStatus.CANCELLED);
            repository.save(route);
        });
    }

    @Transactional
    public void cancel(Long id, String reason){
        Optional<RoutePlan> routePlanDB = repository.findById(id);
        routePlanDB.ifPresent(routePlan -> {
            routePlan.setComment(reason);
            routePlan.setRoutePlanStatus(RoutePlanStatus.CANCELLED);
            repository.save(routePlan);
        });
    }

    public List<RoutePlan> getActiveOnDate(LocalDate now, LocalDate plannedDate){
        return repository.findAllActiveRoutePlans(now, plannedDate);
    }

    public RoutePlan generateCopyById(Long routePlanId){
        try {
            RoutePlan dbRoutePlan = get(routePlanId);

            RoutePlan clonedRoutePlan = (RoutePlan) dbRoutePlan.clone();
            clonedRoutePlan.setId(null);
            clonedRoutePlan.getStations().forEach(routePlanStation -> {
                routePlanStation.setId(null);
                routePlanStation.setRoutePlan(null);
            });
            clonedRoutePlan.getReplacements().forEach(routeReplacement -> {
                routeReplacement.setId(null);
                routeReplacement.setRoutePlan(null);
            });
            clonedRoutePlan.getDiscounts().forEach(routePlanDiscount -> {
                routePlanDiscount.setId(null);
                routePlanDiscount.setRoutePlan(null);
            });
            clonedRoutePlan.getSurcharges().forEach(routePlanSurcharge -> {
                routePlanSurcharge.setId(null);
                routePlanSurcharge.setRoutePlan(null);
            });

            return clonedRoutePlan;
        }catch (CloneNotSupportedException e){
            return new RoutePlan();
        }
    }

    @Transactional
    public boolean allowToSave(RoutePlan routePlan) {
        var daysOfWeek = routePlan.getDaysOfWeek().stream().map(Enum::name).collect(Collectors.joining(","));
        if (routePlan.getId() != null) {
            return repository.allowToSave(routePlan.getNumber(), routePlan.getDateFrom(), routePlan.getDateTo(), daysOfWeek, routePlan.getId());
        }
        return repository.allowToSave(routePlan.getNumber(), routePlan.getDateFrom(), routePlan.getDateTo(), daysOfWeek, 0L);
    }

    public Double preSurcharge(RoutePlan routePlan, Long startStopId, Long endStopId) {
        var currentStartSeq = routePlan.getStations().stream()
                .filter(station -> station.getStation().getId().equals(startStopId))
                .map(RoutePlanStation::getSeq).findFirst().orElseThrow();
        var currentEndSeq = routePlan.getStations().stream()
                .filter(station -> station.getStation().getId().equals(endStopId))
                .map(RoutePlanStation::getSeq).findFirst().orElseThrow();
        return routePlan.getSurcharges().stream()
                .filter(surcharge -> surcharge.getFromStation() != null && surcharge.getToStation() != null)
                .map(surcharge -> {
                    var startSeq = routePlan.getStations().stream()
                            .filter(station -> station.getStation().getId().equals(surcharge.getFromStation().getId()))
                            .map(RoutePlanStation::getSeq).findFirst().orElse(-1);
                    var endSeq = routePlan.getStations().stream()
                            .filter(station -> station.getStation().getId().equals(surcharge.getToStation().getId()))
                            .map(RoutePlanStation::getSeq).findFirst().orElse(-1);

                    if (startSeq > -1 && endSeq > -1 && currentStartSeq >= startSeq && currentStartSeq <= endSeq
                            && currentEndSeq >= startSeq && currentEndSeq <= endSeq) {
                        return surcharge.getValue();
                    }
                    return 0d;
                })
                .reduce(0d, Double::sum);
    }

    public Double postSurcharge(RoutePlan routePlan) {
        return routePlan.getSurcharges().stream()
                .filter(surcharge -> surcharge.getFromStation() == null && surcharge.getToStation() == null)
                .map(RoutePlanSurcharge::getValue)
                .reduce(0d, Double::sum);
    }
}
