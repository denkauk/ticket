package bi.lv.pv.repository;

import bi.lv.pv.model.dto.RouteDiscountDTO;
import bi.lv.pv.model.route.RouteDiscount;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface RouteDiscountRepository extends ReadOnlyRepository<RouteDiscount, Long>  {

    @Query(value = """
        select rd.percents as percents
        from route_discounts rd
        where rd.route_id = ?1
    """, nativeQuery = true)
    List<RouteDiscountDTO> findByRouteId(Long routeId);

}
