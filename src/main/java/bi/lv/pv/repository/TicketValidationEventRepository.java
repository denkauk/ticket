package bi.lv.pv.repository;

import bi.lv.pv.model.dto.TicketValidationDTO;
import bi.lv.pv.model.ticket.TicketValidationEvent;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketValidationEventRepository extends PagingAndSortingRepository<TicketValidationEvent, Long>,
        JpaSpecificationExecutor<TicketValidationEvent>, CrudRepository<TicketValidationEvent, Long> {

    @Query("""
        SELECT tve FROM TicketValidationEvent tve
        WHERE tve.validationDateTime >= ?2 AND tve.validationDateTime <= ?3
        AND tve.routeNumber = ?1
        AND tve.isValidated = TRUE
    """)
    List<TicketValidationEvent> findAllByRouteNumber(String routeNo, LocalDateTime fromDateTime, LocalDateTime toDateTime);

    @Query(value = """
        select tve.ticket_code as code,
        st.added_date_time as addedDateTime,
        max(tve.validation_date_time) as validationDateTime
        from ticket_validation_events tve
        join special_tickets st on cast(st.physical_ticket_id as text) = tve.ticket_code
        where st.physical_ticket_id is not null
        and cast(tve.validation_date_time as date) = ?1
        and tve.is_validated = true
        and length(tve.ticket_code) in (18)
        group by tve.ticket_code, st.added_date_time
    """, nativeQuery = true)
    List<TicketValidationDTO> findPhysicalTicketsByDate(LocalDate date);

    @Query(value = """
        select tve.ticket_code as code,
        st.added_date_time as addedDateTime,
        max(tve.validation_date_time) as validationDateTime
        from ticket_validation_events tve
        join special_tickets st on cast(st.physical_ticket_id as text) = tve.ticket_code
        where st.physical_ticket_id is not null
        and cast(tve.validation_date_time as date) = ?1
        and tve.validation_date_time >= ?2
        and tve.is_validated = true
        and length(tve.ticket_code) in (18)
        group by tve.ticket_code, st.added_date_time
    """, nativeQuery = true)
    List<TicketValidationDTO> findPhysicalTicketsByDateAndTimeStamp(LocalDate date, LocalDateTime syncDateTime);

    @Query(value = """
        select tve.ticket_code as code,
        st.added_date_time as addedDateTime,
        max(tve.validation_date_time) as validationDateTime
        from ticket_validation_events tve
        join special_tickets st on cast(st.physical_ticket_id as text) = tve.ticket_code
        where st.physical_ticket_id is not null
        and tve.validation_date_time >= ?1
        and tve.is_validated = true
        and length(tve.ticket_code) in (18)
        group by tve.ticket_code, st.added_date_time
    """, nativeQuery = true)
    List<TicketValidationDTO> findPhysicalTicketsByTimeStamp(LocalDateTime syncDateTime);

    @Query(value = """
        select t.code as code,
        st.added_date_time as addedDateTime,
        b.validation_date_time as validationDateTime
        from special_tickets st
        join tickets t on t.id = st.ticket_id
        join lateral (
            select tve.validation_date_time as validation_date_time
        	from ticket_validation_events tve
        	where tve.ticket_code = t.code
        	and tve.is_validated = true
            and cast(tve.validation_date_time as date) = ?1
        	order by tve.validation_date_time desc
        	limit 1
        ) b on true
        where t.code is not null
        and cast(t.start_date_time as date) = ?1 or cast(t.expiration_date_time as date) = ?1
    """, nativeQuery = true)
    List<TicketValidationDTO> findElectronicTicketsByDate(LocalDate date);

    @Query(value = """
        select t.code as code,
        st.added_date_time as addedDateTime,
        b.validation_date_time as validationDateTime
        from special_tickets st
        join tickets t on t.id = st.ticket_id
        join lateral (
            select tve.validation_date_time as validation_date_time
        	from ticket_validation_events tve
        	where tve.ticket_code = t.code
        	and tve.is_validated = true
        	and tve.validation_date_time >= ?2
        	order by tve.validation_date_time desc
        	limit 1
        ) b on true
        where t.code is not null
        and cast(t.start_date_time as date) = ?1 or cast(t.expiration_date_time as date) = ?1
    """, nativeQuery = true)
    List<TicketValidationDTO> findElectronicTicketsByDateAndTimeStamp(LocalDate date, LocalDateTime syncDateTime);

    @Query(value = """
        select t.code as code,
        st.added_date_time as addedDateTime,
        b.validation_date_time as validationDateTime
        from special_tickets st
        join tickets t on t.id = st.ticket_id
        join lateral (
            select tve.validation_date_time as validation_date_time
        	from ticket_validation_events tve
        	where tve.ticket_code = t.code
        	and tve.is_validated = true
        	and tve.validation_date_time >= ?1
        	order by tve.validation_date_time desc
        	limit 1
        ) b on true
        where t.code is not null
        and cast(t.start_date_time as date) = cast(?1 as date) or cast(t.expiration_date_time as date) = cast(?1 as date)
    """, nativeQuery = true)
    List<TicketValidationDTO> findElectronicTicketsByTimeStamp(LocalDateTime syncDateTime);

    @Query(value = """
        select tve.*
        from ticket_validation_events tve
        where tve.ticket_code = ?1
        and tve.is_validated = true
        limit 1
    """, nativeQuery = true)
    Optional<TicketValidationEvent> findValidatedByTicketCode(String ticketCode);
}
