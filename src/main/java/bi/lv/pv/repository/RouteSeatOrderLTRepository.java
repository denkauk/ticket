package bi.lv.pv.repository;

import bi.lv.pv.model.Platform;
import bi.lv.pv.model.route.RouteSeatOrderLT;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RouteSeatOrderLTRepository extends CrudRepository<RouteSeatOrderLT, Long> {

    List<RouteSeatOrderLT> findAllByReservationTillBefore(LocalDateTime dateTime);

    RouteSeatOrderLT findByIdAndPlatform(Long id, Platform platform);

    void deleteByIdAndPlatform(Long id, Platform platform);

    @Query(value = """
        select rso.*
        from routes r
        join route_seats_lt rs on rs.id = r.route_seat_lt_id
        join route_seat_orders_lt rso on rso.route_seat_lt_id = rs.id
        where r.route_date = ?1
        and r.number = ?2
        and r.is_route_lt = true
        and r.route_status <> 'CANCELLED'
        and rso.reservation_till isnull
    """, nativeQuery = true)
    List<RouteSeatOrderLT> findByRouteDateAndRouteNumber(LocalDate routeDate, String routeNumber);

}
