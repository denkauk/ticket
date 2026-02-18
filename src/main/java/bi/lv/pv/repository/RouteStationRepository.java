package bi.lv.pv.repository;

import bi.lv.pv.model.route.RouteStation;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;

public interface RouteStationRepository extends PagingAndSortingRepository<RouteStation, Long>, JpaSpecificationExecutor<RouteStation>, CrudRepository<RouteStation, Long> {

    @Query("""
        SELECT rs
        FROM RouteStation rs
        LEFT JOIN FETCH rs.station s
        WHERE rs.route.id = ?1
        ORDER BY rs.seq
    """)
    List<RouteStation> getRouteStationsForRoute(Long routeId);

}
