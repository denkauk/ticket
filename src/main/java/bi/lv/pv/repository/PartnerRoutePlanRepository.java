package bi.lv.pv.repository;

import bi.lv.pv.model.partnerRoutePlan.PartnerRoutePlan;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface PartnerRoutePlanRepository extends PagingAndSortingRepository<PartnerRoutePlan, Long>, JpaSpecificationExecutor<PartnerRoutePlan>, CrudRepository<PartnerRoutePlan, Long> {

    @Query("""
        SELECT rp FROM PartnerRoutePlan rp
        WHERE rp.routePlanStatus = 'OPEN'
        AND rp.dateTo >= ?1 AND rp.dateFrom <= ?2
    """)
    List<PartnerRoutePlan> findAllActiveRoutePlans(LocalDate now, LocalDate plannedDate);

    @Query(value = """
        select case when count(*) > 0
        	then false
        	else true
        end
        from partner_route_plans rp
        where rp."number" = :routePlanNumber
        and rp.route_plan_status = 'OPEN'
        and ((rp.date_from >= :dateFrom and rp.date_to >= :dateFrom and rp.date_from <= :dateTo and rp.date_to >= :dateTo)
        or (rp.date_from <= :dateFrom and rp.date_to >= :dateFrom and rp.date_from <= :dateTo and rp.date_to >= :dateTo)
        or (rp.date_from <= :dateFrom and rp.date_to >= :dateFrom and rp.date_from <= :dateTo and rp.date_to <= :dateTo)
        or (rp.date_from >= :dateFrom and rp.date_to >= :dateFrom and rp.date_from <= :dateTo and rp.date_to <= :dateTo))
        and (string_to_array(rp.days_of_week, ',') && string_to_array(:daysOfWeek, ','))
        and rp.id <> :routePlanId
    """, nativeQuery = true)
    boolean allowToSave(@Param("routePlanNumber") String routePlanNumber,
                        @Param("dateFrom") LocalDate dateFrom,
                        @Param("dateTo") LocalDate dateTo,
                        @Param("daysOfWeek") String daysOfWeek,
                        @Param("routePlanId") Long routePlanId);

}
