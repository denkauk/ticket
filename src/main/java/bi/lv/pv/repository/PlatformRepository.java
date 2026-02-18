package bi.lv.pv.repository;

import bi.lv.pv.model.platform.Platform;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PlatformRepository extends PagingAndSortingRepository<Platform, Long>, JpaSpecificationExecutor<Platform>, CrudRepository<Platform, Long> {

    @Query("""
        SELECT p FROM Platform p
        WHERE p.dateFrom <= ?1 AND p.dateTo >= ?1
        AND (p.routes LIKE CONCAT('', ?2, ',%')
        OR p.routes LIKE CONCAT('%,', ?2, ',%')
        OR p.routes LIKE CONCAT('%,', ?2, '')
        OR p.routes = ?2)
        ORDER BY p.createdDateTime DESC
        LIMIT 1
    """)
    Optional<Platform> findByRoutePlanNumber(LocalDate onDate, String routePlanNumber);

    @Query(value = """
        select unnest(:routeNumbers) as routeNumbers
        except
        select distinct on (rp."number") rp."number"
        from route_plans rp
        where rp.date_from <= :dateTo
        and rp.date_to >= :dateFrom
    """, nativeQuery = true)
    List<String> findMissingRouteNumbers(@Param("dateFrom") LocalDate dateFrom,
                                         @Param("dateTo") LocalDate dateTo,
                                         @Param("routeNumbers") String[] routeNumbers);

}
