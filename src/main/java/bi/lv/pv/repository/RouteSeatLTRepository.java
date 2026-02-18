package bi.lv.pv.repository;

import bi.lv.pv.model.route.RouteSeatLT;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RouteSeatLTRepository extends CrudRepository<RouteSeatLT, Long> {

    @Query(value = """
        select rsl.total - rsol.ordered > 0
        from routes r
        join route_seats_lt rsl on rsl.id = r.route_seat_lt_id and r.id = ?1
        left join lateral (
            select count(*) as ordered
            from route_seat_orders_lt rsol
            where rsl.id = rsol.route_seat_lt_id
        ) rsol on true;
    """, nativeQuery = true)
    boolean isAvailableRouteSeatLT(Long routeId);

    @Query(value = """
        select rs.total - subq.reserved
        from routes r
        join route_seats_lt rs on rs.id = r.route_seat_lt_id
        left join lateral (
            select count(rso.id) as reserved
            from route_seat_orders_lt rso
            where rso.route_seat_lt_id = rs.id
        ) subq on true
        where r.id = ?1
    """, nativeQuery = true)
    Integer freeSeats(Long routeId);

}
