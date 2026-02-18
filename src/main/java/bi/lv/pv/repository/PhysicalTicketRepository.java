package bi.lv.pv.repository;

import bi.lv.pv.model.ticket.PhysicalTicket;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PhysicalTicketRepository extends PagingAndSortingRepository<PhysicalTicket, Long>, JpaSpecificationExecutor<PhysicalTicket>, CrudRepository<PhysicalTicket, Long> {

    @Query("""
        SELECT pt FROM PhysicalTicket pt
        WHERE pt.ticketCode = ?1
    """)
    Optional<PhysicalTicket> findByTicketCode(String code);

    @Query("""
        SELECT pt FROM PhysicalTicket pt
        WHERE pt.ticketCode = ?1
    """)
    List<PhysicalTicket> findAllByTicketCode(String code);

    @Query("""
        SELECT pt FROM PhysicalTicket pt
        WHERE pt.ticketCode = ?1
        AND DATE(pt.validFromTime) <= ?2
        AND DATE(pt.validToTime) >= ?2
    """)
    Optional<PhysicalTicket> findByTicketCodeAndDate(String code, LocalDate date);

    @Query(value = """
        select pt.*
        from routes r
        left join lines l on r.line_id = l.id
        left join line_stations ls on ls.line_id = l.id
        left join line_stations ls2 on ls2.line_id = l.id
        left join physical_tickets pt on pt.station_from_id = ls.station_id and pt.station_to_id = ls2.station_id
        where pt.added_date_time >= :syncDateTime
        and r.route_date = :departDate
        and r."number" = :number
        and date(pt.valid_from_time) <= r.route_date and date(pt.valid_to_time) >= r.route_date
        and pt.valid_to_time >= :currentDateTime
        and pt.from_riga = :fromRiga
    """, nativeQuery = true)
    List<PhysicalTicket> findPhysicalTickets(@Param("number") String number,
                                             @Param("departDate") LocalDate departDate,
                                             @Param("currentDateTime") LocalDateTime currentDateTime,
                                             @Param("fromRiga") boolean fromRiga,
                                             @Param("syncDateTime") LocalDateTime syncDateTime);

    @Query(value = """
        select pt.*
        from routes r
        left join lines l on r.line_id = l.id
        left join line_stations ls on ls.line_id = l.id
        left join line_stations ls2 on ls2.line_id = l.id
        left join physical_tickets pt on pt.station_from_id = ls.station_id and pt.station_to_id = ls2.station_id
        where r.route_date = :departDate
        and r."number" = :number
        and date(pt.valid_from_time) <= r.route_date and date(pt.valid_to_time) >= r.route_date
        and pt.valid_to_time >= :currentDateTime
        and pt.from_riga = :fromRiga
    """, nativeQuery = true)
    List<PhysicalTicket> findPhysicalTickets(@Param("number") String number,
                                             @Param("departDate") LocalDate departDate,
                                             @Param("currentDateTime") LocalDateTime currentDateTime,
                                             @Param("fromRiga") boolean fromRiga);

    void deleteByTicketCode(String ticketCode);

    @Query("""
        SELECT pt FROM PhysicalTicket pt
        WHERE CAST(pt.cancelledDateTime AS DATE) = ?1
        AND pt.isCancelled = TRUE
    """)
    List<PhysicalTicket> findCancelledPhysicalTicketsByDate(LocalDate date);

    @Query("""
        SELECT pt FROM PhysicalTicket pt
        WHERE CAST(pt.cancelledDateTime AS DATE) = ?1
        AND pt.cancelledDateTime >= ?2
        AND pt.isCancelled = TRUE
    """)
    List<PhysicalTicket> findCancelledPhysicalTicketsByDateAndTimeStamp(LocalDate date, LocalDateTime syncDateTime);

    @Query("""
        SELECT pt FROM PhysicalTicket pt
        WHERE pt.cancelledDateTime >= ?1
        AND pt.isCancelled = TRUE
    """)
    List<PhysicalTicket> findCancelledPhysicalTicketsByTimeStamp(LocalDateTime syncDateTime);
}
