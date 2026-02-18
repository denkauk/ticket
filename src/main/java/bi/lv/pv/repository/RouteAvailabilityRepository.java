package bi.lv.pv.repository;

import bi.lv.pv.model.routeAvailability.RouteAvailability;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RouteAvailabilityRepository extends PagingAndSortingRepository<RouteAvailability, Long>, JpaSpecificationExecutor<RouteAvailability>, CrudRepository<RouteAvailability, Long> {

    @Query("""
        SELECT ra FROM RouteAvailability ra
        WHERE (ra.routes LIKE CONCAT('', ?1, ',%')
        OR ra.routes LIKE CONCAT('%,', ?1, ',%')
        OR ra.routes LIKE CONCAT('%,', ?1, '')
        OR ra.routes = ?1)
        AND (ra.days LIKE CONCAT('', ?2, ',%')
        OR ra.days LIKE CONCAT('%,', ?2, ',%')
        OR ra.days LIKE CONCAT('%,', ?2, '')
        OR ra.days = ?2)
        ORDER BY ra.createdDateTime DESC
        LIMIT 1
    """)
    Optional<RouteAvailability> findByRouteNoAndDay(@Param("routeNo") String routeNo, @Param("day") String day);
}
