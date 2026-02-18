package bi.lv.pv.repository;

import bi.lv.pv.model.partnerRoute.PartnerRoute;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

public interface PartnerRouteRepository extends PagingAndSortingRepository<PartnerRoute, Long>, JpaSpecificationExecutor<PartnerRoute>, CrudRepository<PartnerRoute, Long> {

    @Query(value = """
        select unnest(:dates) as missingDates
        except
        select r.route_date
        from partner_routes r
        where r.partner_route_plan_id = :routePlanId
        order by missingDates asc
    """, nativeQuery = true)
    List<Date> findMissingRouteDates(@Param("routePlanId") Long routePlanId,
                                     @Param("dates") LocalDate[] dates);

    List<PartnerRoute> findAllByRoutePlanId(Long routePlanId);

    @Query(value = """
        select r.*
        from partner_routes r
        left join partner_route_stations rs on rs.partner_route_id = r.id and rs.distribution_station_id = :startId
        left join partner_route_stations rs2 on rs2.partner_route_id = r.id and rs2.distribution_station_id = :endId
        where (case when rs.time_to >= '00:00' and rs.time_to < '03:00'
        	then r.route_date = cast(:routeDate as date) - 1
        	else r.route_date = :routeDate
        end)
        and rs.seq < rs2.seq
        and r.route_status <> 'CANCELLED'
        order by rs.time_to
    """, nativeQuery = true)
    List<PartnerRoute> findValidRoutes(@Param("routeDate") LocalDate routeDate,
                                       @Param("startId") Long startId,
                                       @Param("endId") Long endId);

    @Query(value = """
        select case when count(*) > 0
        	then false
        	else true
        end
        from routes r
        where trim(r.number) = :number
        and r.route_status <> 'CANCELLED'
        and r.route_date = :date
        and r.id <> :id
    """, nativeQuery = true)
    boolean allowToSave(@Param("number") String number,
                        @Param("date") LocalDate date,
                        @Param("id") Long id);

    @Query("""
        SELECT pr FROM PartnerRoute pr
        WHERE pr.routeDate = ?1
        AND pr.routeStatus <> bi.lv.pv.model.partnerRoute.PartnerRouteStatus.CANCELLED
    """)
    List<PartnerRoute> findByDateActive(LocalDate date);
}
