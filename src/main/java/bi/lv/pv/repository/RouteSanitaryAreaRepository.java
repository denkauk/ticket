package bi.lv.pv.repository;

import bi.lv.pv.model.routeSanitaryArea.RouteSanitaryArea;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RouteSanitaryAreaRepository extends PagingAndSortingRepository<RouteSanitaryArea, Long>, JpaSpecificationExecutor<RouteSanitaryArea>, CrudRepository<RouteSanitaryArea, Long> {

    @Query("""
        SELECT rsa FROM RouteSanitaryArea rsa
        WHERE (rsa.routes LIKE CONCAT('', ?1, ',%')
        OR rsa.routes LIKE CONCAT('%,', ?1, ',%')
        OR rsa.routes LIKE CONCAT('%,', ?1, '')
        OR rsa.routes = ?1)
        ORDER BY rsa.createdDateTime DESC
        LIMIT 1
    """)
    Optional<RouteSanitaryArea> findByRouteNo(@Param("routeNo") String routeNo);
}
