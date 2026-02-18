package bi.lv.pv.repository;

import bi.lv.pv.model.platform_exception.PlatformException;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PlatformExceptionRepository extends PagingAndSortingRepository<PlatformException, Long>, JpaSpecificationExecutor<PlatformException>, CrudRepository<PlatformException, Long> {

    @Query("""
        SELECT pe FROM PlatformException pe
        WHERE pe.dates LIKE CONCAT('%', ?1, '%')
        AND (pe.routes LIKE CONCAT('', ?2, ',%')
        OR pe.routes LIKE CONCAT('%,', ?2, ',%')
        OR pe.routes LIKE CONCAT('%,', ?2, '')
        OR pe.routes = ?2)
        ORDER BY pe.createdDateTime DESC
        LIMIT 1
    """)
    Optional<PlatformException> findByRoutePlanNumber(String onDate, String routePlanNumber);

    @Query(value = """
        select unnest(:routeNumbers) as routeNumbers
        except
        select distinct on (rp."number") rp."number"
        from route_plans rp
        where rp.date_from <= any(:dates)
        and rp.date_to >= any(:dates)
    """, nativeQuery = true)
    List<String> findMissingRouteNumbers(@Param("dates") LocalDate[] dates,
                                         @Param("routeNumbers") String[] routeNumbers);

}
