package bi.lv.pv.repository;

import bi.lv.pv.model.ticket.SpecialTicket;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface SpecialTicketRepository extends PagingAndSortingRepository<SpecialTicket, Long>, JpaSpecificationExecutor<SpecialTicket>, CrudRepository<SpecialTicket, Long> {

    @Query(value = """
        select st.* from special_tickets st
        left join tickets t on t.id = st.ticket_id
        where st.card_number = ?1
        and st.date = ?2
        and case when t.id is not null
        then t.is_cancelled = false
        else true
        end
    """, nativeQuery = true)
    List<SpecialTicket> findAllByCardNumberAndDate(String cardNumber, LocalDate date);

    @Query("""
        SELECT st FROM SpecialTicket st
        JOIN st.ticket t
        WHERE CAST(t.startDateTime AS DATE) = ?1 OR CAST(t.expirationDateTime AS DATE) = ?1
    """)
    List<SpecialTicket> findElectronicTicketsByDate(LocalDate date);

    @Query("""
        SELECT st FROM SpecialTicket st
        JOIN st.ticket t
        WHERE (CAST(t.startDateTime AS DATE) = ?1 OR CAST(t.expirationDateTime AS DATE) = ?1)
        AND st.addedDateTime >= ?2
    """)
    List<SpecialTicket> findElectronicTicketsByDateAndTimeStamp(LocalDate date, LocalDateTime syncDateTime);

    @Query("""
        SELECT st FROM SpecialTicket st
        WHERE CAST(st.addedDateTime AS DATE) = ?1
    """)
    List<SpecialTicket> findAllByAddedDateTime(LocalDate date);

    @Query("""
        SELECT st FROM SpecialTicket st
        WHERE CAST(st.addedDateTime AS DATE) = ?1
        AND st.addedDateTime >= ?2
    """)
    List<SpecialTicket> findAllByAddedDateTimeAndTimeStamp(LocalDate date, LocalDateTime syncDateTime);

    @Query("""
        SELECT st FROM SpecialTicket st
        WHERE st.addedDateTime >= ?1
    """)
    List<SpecialTicket> findAllByTimeStamp(LocalDateTime syncDateTime);

    @Query("""
        SELECT st FROM SpecialTicket st
        JOIN st.ticket t
        WHERE CAST(t.cancelledDateTime AS DATE) = ?1
        AND t.isCancelled = TRUE
    """)
    List<SpecialTicket> findCancelledElectronicTicketsByDate(LocalDate date);

    @Query("""
        SELECT st FROM SpecialTicket st
        JOIN st.ticket t
        WHERE CAST(t.cancelledDateTime AS DATE) = ?1
        AND t.cancelledDateTime >= ?2
        AND t.isCancelled = TRUE
    """)
    List<SpecialTicket> findCancelledElectronicTicketsByDateAndTimeStamp(LocalDate date, LocalDateTime syncDateTime);

    @Query("""
        SELECT st FROM SpecialTicket st
        JOIN st.ticket t
        WHERE t.cancelledDateTime >= ?1
        AND t.isCancelled = TRUE
    """)
    List<SpecialTicket> findCancelledElectronicTicketsByTimeStamp(LocalDateTime syncDateTime);
}
