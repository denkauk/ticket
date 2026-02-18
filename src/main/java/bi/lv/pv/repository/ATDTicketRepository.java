package bi.lv.pv.repository;

import bi.lv.pv.model.ticket.ATDTicket;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ATDTicketRepository extends PagingAndSortingRepository<ATDTicket, Long>, JpaSpecificationExecutor<ATDTicket>, CrudRepository<ATDTicket, Long> {

    @Query("""
        SELECT atdt FROM ATDTicket atdt
        WHERE atdt.ticketCode = ?1
    """)
    Optional<ATDTicket> getByCode(String code);

    @Query("""
        SELECT atdt FROM ATDTicket atdt
        WHERE atdt.ticketCode = ?1
        AND DATE(atdt.validFromTime) <= ?2
        AND DATE(atdt.validToTime) >= ?2
    """)
    Optional<ATDTicket> findByTicketCodeAndDate(String code, LocalDate date);

    boolean existsByTicketCodeAndStationFromIdAndStationToId(String ticketCode, Long stationFromId, Long stationToId);

    @Query(value = """
        select at.*
        from routes r
        left join lines l on r.line_id = l.id
        left join line_stations ls on ls.line_id = l.id
        left join line_stations ls2 on ls2.line_id = l.id
        left join atd_tickets at on at.station_from_id = ls.station_id and at.station_to_id = ls2.station_id
        left join routes r2 on at.route_id = r2.id
        where at.added_date_time >= :syncDateTime
        and r.route_date = :departDate
        and r."number" = :number
        and ((at.route_id notnull and r2."number" = :number) or at.route_id isnull)
        and date(at.valid_from_time) <= r.route_date and date(at.valid_to_time) >= r.route_date
        and at.valid_to_time >= :currentDateTime
        and at.from_riga = :fromRiga
    """, nativeQuery = true)
    List<ATDTicket> findATDTickets(@Param("number") String number,
                                   @Param("departDate") LocalDate departDate,
                                   @Param("currentDateTime") LocalDateTime currentDateTime,
                                   @Param("fromRiga") boolean fromRiga,
                                   @Param("syncDateTime") LocalDateTime syncDateTime);

    @Query(value = """
        select at.*
        from routes r
        left join lines l on r.line_id = l.id
        left join line_stations ls on ls.line_id = l.id
        left join line_stations ls2 on ls2.line_id = l.id
        left join atd_tickets at on at.station_from_id = ls.station_id and at.station_to_id = ls2.station_id
        left join routes r2 on at.route_id = r2.id
        where r.route_date = :departDate
        and r."number" = :number
        and ((at.route_id notnull and r2."number" = :number) or at.route_id isnull)
        and date(at.valid_from_time) <= r.route_date and date(at.valid_to_time) >= r.route_date
        and at.valid_to_time >= :currentDateTime
        and at.from_riga = :fromRiga
    """, nativeQuery = true)
    List<ATDTicket> findATDTickets(@Param("number") String number,
                                   @Param("departDate") LocalDate departDate,
                                   @Param("currentDateTime") LocalDateTime currentDateTime,
                                   @Param("fromRiga") boolean fromRiga);

    void deleteByTicketCode(String ticketCode);
}
