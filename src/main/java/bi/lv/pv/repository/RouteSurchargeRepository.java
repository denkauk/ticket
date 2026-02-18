package bi.lv.pv.repository;

import bi.lv.pv.model.Surcharge;
import bi.lv.pv.model.dto.RouteSurchargeDTO;
import bi.lv.pv.model.route.RouteSurcharge;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface RouteSurchargeRepository extends ReadOnlyRepository<RouteSurcharge, Long>  {

    @Query(value = """
        select rs.value as value,
        rs.from_station_id as fromStationId,
        rs.to_station_id as toStationId
        from route_surcharges rs
        where rs.route_id = ?1
    """, nativeQuery = true)
    List<RouteSurchargeDTO> findByRouteId(Long routeId);

    @Query("""
        SELECT s FROM RouteSurcharge rs
        JOIN rs.surcharge s
        JOIN rs.route r
        WHERE r.routeDate = ?1
        AND r.number = ?2
        AND s.code IS NOT NULL AND s.code <> ''
    """)
    List<Surcharge> findByRouteDateAndNumber(LocalDate routeDate, String routeNo);

}
