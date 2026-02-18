package bi.lv.pv.service;

import bi.lv.pv.model.partnerRoutePlan.PartnerRoutePlan;
import bi.lv.pv.model.partnerRoutePlan.PartnerRoutePlanStatus;
import bi.lv.pv.repository.PartnerRoutePlanRepository;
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
public class PartnerRoutePlanService extends BaseService<PartnerRoutePlan, PartnerRoutePlanRepository>{

    public PartnerRoutePlanService(){
        super(PartnerRoutePlan.class, new ImmutableMap.Builder<String, SearchMapping<PartnerRoutePlan>>()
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

    public Iterable<PartnerRoutePlan> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<PartnerRoutePlan> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    @Transactional
    public void cancelChecked(List<Long> ids) {
        var routes = repository.findAllById(ids);
        routes.forEach(route -> {
            route.setRoutePlanStatus(PartnerRoutePlanStatus.CANCELLED);
            repository.save(route);
        });
    }

    @Transactional
    public void cancel(Long id, String reason){
        Optional<PartnerRoutePlan> routePlanDB = repository.findById(id);
        routePlanDB.ifPresent(routePlan -> {
            routePlan.setComment(reason);
            routePlan.setRoutePlanStatus(PartnerRoutePlanStatus.CANCELLED);
            repository.save(routePlan);
        });
    }

    public List<PartnerRoutePlan> getActiveOnDate(LocalDate now, LocalDate plannedDate){
        return repository.findAllActiveRoutePlans(now, plannedDate);
    }

    public PartnerRoutePlan generateCopyById(Long routePlanId){
        try {
            var dbRoutePlan = get(routePlanId);

            var clonedRoutePlan = (PartnerRoutePlan) dbRoutePlan.clone();
            clonedRoutePlan.setId(null);
            clonedRoutePlan.getStations().forEach(routePlanStation -> {
                routePlanStation.setId(null);
                routePlanStation.setPartnerRoutePlan(null);
            });

            return clonedRoutePlan;
        }catch (CloneNotSupportedException e){
            return new PartnerRoutePlan();
        }
    }

    @Transactional
    public boolean allowToSave(PartnerRoutePlan routePlan) {
        var daysOfWeek = routePlan.getDaysOfWeek().stream().map(Enum::name).collect(Collectors.joining(","));
        if (routePlan.getId() != null) {
            return repository.allowToSave(routePlan.getNumber(), routePlan.getDateFrom(), routePlan.getDateTo(), daysOfWeek, routePlan.getId());
        }
        return repository.allowToSave(routePlan.getNumber(), routePlan.getDateFrom(), routePlan.getDateTo(), daysOfWeek, 0L);
    }
}
