package bi.lv.pv.repository;

import bi.lv.pv.model.dto.TicketDTO;
import bi.lv.pv.model.ticket.Ticket;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends PagingAndSortingRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket>, CrudRepository<Ticket, Long> {

    @Query("""
        SELECT t FROM Ticket t
        WHERE t.code = ?1
    """)
    Optional<Ticket> getByCode(String code);

    @Query("""
        SELECT t FROM Ticket t
        WHERE t.code = ?1
        AND DATE(t.startDateTime) <= ?2
        AND DATE(t.expirationDateTime) >= ?2
    """)
    Optional<Ticket> getByCodeAndDate(String code, LocalDate date);

    @Query("""
        SELECT t FROM Ticket t
        WHERE t.purchaseTime >= ?3
        AND ((t.route.routeDate = ?2 AND t.route.number = ?1)
        OR (t.additionalRoute.routeDate = ?2 AND t.additionalRoute.number = ?1))
        AND t.route IS NOT NULL
        AND t.isCancelled = FALSE
        AND t.type = 'PV'
    """)
    List<Ticket> findStandardTicketsByRouteNumber(String routeNo, LocalDate routeDate, LocalDateTime syncDateTime);

    @Query("""
        SELECT t FROM Ticket t
        WHERE ((t.route.routeDate = ?2 AND t.route.number = ?1)
        OR (t.additionalRoute.routeDate = ?2 AND t.additionalRoute.number = ?1))
        AND t.route IS NOT NULL
        AND t.isCancelled = FALSE
        AND t.type = 'PV'
    """)
    List<Ticket> findStandardTicketsByRouteNumber(String routeNo, LocalDate routeDate);

    @Query(value = """
        select t.*
        from tickets t
        where t.purchase_time >= :syncDateTime
        and t.expiration_date_time >= :routeDateTime
        and t.start_date_time <= :routeDateTime
        and (case when :lineId in (4,5,6,11,12,14,15,16)
        	then t.line_id in (4,5,6,11,12,14,15,16)
        	when :lineId in (7,10)
        	then t.line_id in (7,10)
        	when :lineId in (3,9,17,18)
        	then t.line_id in (3,9,17,18)
        	else t.line_id = :lineId
        	end)
        and t.route_id is null
        and t.is_cancelled = false
        and t.type = 'PV'
    """, nativeQuery = true)
    List<Ticket> findSubscriptionTickets(@Param("routeDateTime") LocalDateTime routeDateTime,
                                         @Param("lineId") Long lineId,
                                         @Param("syncDateTime") LocalDateTime syncDateTime);

    @Query(value = """
        select t.*
        from tickets t
        where t.expiration_date_time >= :routeDateTime
        and t.start_date_time <= :routeDateTime
        and (case when t.start_station_id = 386 or t.stop_station_id = 386
            then (case when :lineId in (4,5,6,11,12,14,15,16)
                then t.line_id in (4,5,6,11,12,14,15,16)
                when :lineId in (7,8,10)
                then t.line_id in (7,8,10)
                when :lineId in (3,9,17,18)
                then t.line_id in (3,9,17,18)
                else t.line_id = :lineId
            end)
            when t.start_station_id = 400 or t.stop_station_id = 400
            then (case when :lineId in (4,5,6,11,12,14,15,16)
                then t.line_id in (4,5,6,11,12,14,15,16)
                when :lineId in (7,10)
                then t.line_id in (7,10)
                when :lineId in (2,3,9,17,18)
                then t.line_id in (2,3,9,17,18)
                else t.line_id = :lineId
            end)
            else (case when :lineId in (4,5,6,11,12,14,15,16)
                then t.line_id in (4,5,6,11,12,14,15,16)
                when :lineId in (7,10)
                then t.line_id in (7,10)
                when :lineId in (3,9,17,18)
                then t.line_id in (3,9,17,18)
                else t.line_id = :lineId
            end)
        end)
        and t.route_id is null
        and t.is_cancelled = false
        and t.type = 'PV'
    """, nativeQuery = true)
    List<Ticket> findSubscriptionTickets(@Param("routeDateTime") LocalDateTime routeDateTime,
                                         @Param("lineId") Long lineId);

    @Query(value = """
        SELECT
            t.code AS ticketCode,
            CAST(t.start_date_time AS DATE) AS startDate,
            t.valid_from_station_id as stationFromId,
            t.valid_to_station_id as stationToId,
            t.start_date_time as validFromTime,
            t.expiration_date_time as validToTime,
            CASE
                WHEN (t.start_station_id = 386 AND t.stop_station_id = 1) OR (t.start_station_id = 1 AND t.stop_station_id = 386) THEN 'Tuk,Jel'
                WHEN (t.start_station_id = 400 AND t.stop_station_id = 1) OR (t.start_station_id = 1 AND t.stop_station_id = 400) THEN 'Sig,Sk'
                ELSE
                    CASE
                        WHEN LEFT(l.name2_lv, 3) = 'Sku' THEN 'Sk'
                        ELSE LEFT(l.name2_lv, 3)
                    END
            END AS lineCode,
            vld.validation_date_time AS validationDateTime,
            vld.route_number AS validationRouteNumber,
            ctr.control_date_time AS controlDateTime,
            ctr.route_number AS controlRouteNumber,
            CAST(tt.id AS TEXT) AS ticketTypeId,
            t.price AS price,
            pa.priceAdjustments AS priceAdjustments,
            CASE
                WHEN tt.type = 'Special' AND tt.special_type = 'Riga' THEN 'RS'
                WHEN tt.type = 'Standard' OR (tt.type = 'Special' AND tt.special_type = 'Jurmala') THEN 'PV_S'
                ELSE 'PV_T'
            END AS type,
            tt.controller_attention AS controllerAttention
        FROM tickets t
        LEFT JOIN ticket_types tt ON tt.id = t.ticket_type_id
        LEFT JOIN routes r on r.id = t.route_id
        LEFT JOIN routes r2 on r2.id = t.additional_route_id
        LEFT JOIN lines l ON l.id = t.line_id
        LEFT JOIN LATERAL (
            SELECT tve.validation_date_time, tve.route_number
            FROM ticket_validation_events tve
            WHERE tve.ticket_code = t.code AND tve.is_validated = TRUE
            ORDER BY tve.validation_date_time DESC
            LIMIT 1
        ) vld ON TRUE
        LEFT JOIN LATERAL (
            SELECT tce.control_date_time, tce.route_number
            FROM ticket_control_events tce
            WHERE tce.ticket_code = t.code
            ORDER BY tce.control_date_time DESC
            LIMIT 1
        ) ctr ON TRUE
        LEFT JOIN LATERAL (
            SELECT json_agg(jsonb_build_object('code', tpa.code, 'adjustmentType', tpa.adjustment_type)) AS priceAdjustments
            FROM ticket_price_adjustments tpa
            WHERE tpa.ticket_id = t.id
        ) pa ON TRUE
        WHERE CASE WHEN r.id IS NULL
            THEN CASE WHEN tt.type = 'Special' AND tt.special_type = 'Riga'
                THEN CAST(t.start_date_time AS DATE) = :routeDate
                ELSE :routeDate between CAST(t.start_date_time AS DATE) and CAST(t.expiration_date_time AS DATE)
            END
            AND length(t.code) > 6
            AND (CASE WHEN t.start_station_id = 386 OR t.stop_station_id = 386
                THEN (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN t.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,8,10)
                    THEN t.line_id in (7,8,10)
                    WHEN :lineId in (3,9,17,18)
                    THEN t.line_id in (3,9,17,18)
                    ELSE t.line_id = :lineId
                END)
                WHEN t.start_station_id = 400 or t.stop_station_id = 400
                THEN (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN t.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,10)
                    THEN t.line_id in (7,10)
                    WHEN :lineId in (2,3,9,17,18)
                    THEN t.line_id in (2,3,9,17,18)
                    ELSE t.line_id = :lineId
                END)
                ELSE (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN t.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,10)
                    THEN t.line_id in (7,10)
                    WHEN :lineId in (3,9,17,18)
                    THEN t.line_id in (3,9,17,18)
                    ELSE t.line_id = :lineId
                END)
            END)
            ELSE (r.route_date = :routeDate AND r.number = :routeNo) OR (r2.route_date = :routeDate AND r2.number = :routeNo)
        END
        AND t.type = 'PV'
        UNION ALL
        SELECT
            at.ticket_code AS ticketCode,
            CAST(at.valid_from_time AS DATE) AS startDate,
            at.station_from_id as stationFromId,
            at.station_to_id as stationToId,
            at.valid_from_time as validFromTime,
            at.valid_to_time as validToTime,
            CASE
                WHEN (at.station_from_id = 386 AND at.station_to_id = 1) OR (at.station_from_id = 1 AND at.station_to_id = 386) THEN 'Tuk,Jel'
                WHEN (at.station_from_id = 400 AND at.station_to_id = 1) OR (at.station_from_id = 1 AND at.station_to_id = 400) THEN 'Sig,Sk'
                ELSE
                    CASE
                        WHEN l.id IS NULL THEN NULL
                        WHEN LEFT(l.name2_lv, 3) = 'Sku' THEN 'Sk'
                        ELSE LEFT(l.name2_lv, 3)
                    END
            END AS lineCode,
            vld.validation_date_time AS validationDateTime,
            vld.route_number AS validationRouteNumber,
            ctr.control_date_time AS controlDateTime,
            ctr.route_number AS controlRouteNumber,
            at.ticket_type AS ticketTypeId,
            NULL AS price,
            NULL AS priceAdjustments,
            'ATD' AS type,
            false AS controllerAttention
        FROM atd_tickets at
        LEFT JOIN routes r on r.id = at.route_id
        LEFT JOIN lines l ON l.id = r.line_id
        LEFT JOIN LATERAL (
            SELECT tve.validation_date_time, tve.route_number
            FROM ticket_validation_events tve
            WHERE tve.ticket_code = at.ticket_code AND tve.is_validated = TRUE
            ORDER BY tve.validation_date_time DESC
            LIMIT 1
        ) vld ON TRUE
        LEFT JOIN LATERAL (
            SELECT tce.control_date_time, tce.route_number
            FROM ticket_control_events tce
            WHERE tce.ticket_code = at.ticket_code
            ORDER BY tce.control_date_time DESC
            LIMIT 1
        ) ctr ON TRUE
        WHERE CASE WHEN r.id IS NULL
            THEN CAST(at.valid_from_time AS DATE) = :routeDate
            AND (CASE WHEN at.station_from_id = 386 OR at.station_to_id = 386
                THEN (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN at.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,8,10)
                    THEN at.line_id in (7,8,10)
                    WHEN :lineId in (3,9,17,18)
                    THEN at.line_id in (3,9,17,18)
                    ELSE at.line_id = :lineId
                END)
                WHEN at.station_from_id = 400 or at.station_to_id = 400
                THEN (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN at.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,10)
                    THEN at.line_id in (7,10)
                    WHEN :lineId in (2,3,9,17,18)
                    THEN at.line_id in (2,3,9,17,18)
                    ELSE at.line_id = :lineId
                END)
                ELSE (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN at.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,10)
                    THEN at.line_id in (7,10)
                    WHEN :lineId in (3,9,17,18)
                    THEN at.line_id in (3,9,17,18)
                    ELSE at.line_id = :lineId
                END)
            END)
            ELSE r.route_date = :routeDate AND r.number = :routeNo
        END
    """, nativeQuery = true)
    List<TicketDTO> findTicketsWithValidationAndRegistration(@Param("routeDate") LocalDate routeDate,
                                                             @Param("routeNo") String routeNo,
                                                             @Param("lineId") Long lineId);

    @Query(value = """
        SELECT
            t.code AS ticketCode,
            CAST(t.start_date_time AS DATE) AS startDate,
            t.valid_from_station_id as stationFromId,
            t.valid_to_station_id as stationToId,
            t.start_date_time as validFromTime,
            t.expiration_date_time as validToTime,
            CASE
                WHEN (t.start_station_id = 386 AND t.stop_station_id = 1) OR (t.start_station_id = 1 AND t.stop_station_id = 386) THEN 'Tuk,Jel'
                WHEN (t.start_station_id = 400 AND t.stop_station_id = 1) OR (t.start_station_id = 1 AND t.stop_station_id = 400) THEN 'Sig,Sk'
                ELSE
                    CASE
                        WHEN LEFT(l.name2_lv, 3) = 'Sku' THEN 'Sk'
                        ELSE LEFT(l.name2_lv, 3)
                    END
            END AS lineCode,
            vld.validation_date_time AS validationDateTime,
            vld.route_number AS validationRouteNumber,
            ctr.control_date_time AS controlDateTime,
            ctr.route_number AS controlRouteNumber,
            CAST(tt.id AS TEXT) AS ticketTypeId,
            t.price AS price,
            pa.priceAdjustments AS priceAdjustments,
            CASE
                WHEN tt.type = 'Special' AND tt.special_type = 'Riga' THEN 'RS'
                WHEN tt.type = 'Standard' OR (tt.type = 'Special' AND tt.special_type = 'Jurmala') THEN 'PV_S'
                ELSE 'PV_T'
            END AS type,
            tt.controller_attention AS controllerAttention
        FROM tickets t
        LEFT JOIN ticket_types tt ON tt.id = t.ticket_type_id
        LEFT JOIN routes r on r.id = t.route_id
        LEFT JOIN routes r2 on r2.id = t.additional_route_id
        LEFT JOIN lines l ON l.id = t.line_id
        LEFT JOIN LATERAL (
            SELECT tve.validation_date_time, tve.route_number
            FROM ticket_validation_events tve
            WHERE tve.ticket_code = t.code AND tve.is_validated = TRUE
            ORDER BY tve.validation_date_time DESC
            LIMIT 1
        ) vld ON TRUE
        LEFT JOIN LATERAL (
            SELECT tce.control_date_time, tce.route_number
            FROM ticket_control_events tce
            WHERE tce.ticket_code = t.code
            ORDER BY tce.control_date_time DESC
            LIMIT 1
        ) ctr ON TRUE
        LEFT JOIN LATERAL (
            SELECT json_agg(jsonb_build_object('code', tpa.code, 'adjustmentType', tpa.adjustment_type)) AS priceAdjustments
            FROM ticket_price_adjustments tpa
            WHERE tpa.ticket_id = t.id
        ) pa ON TRUE
        WHERE CASE WHEN r.id IS NULL
            THEN CASE WHEN tt.type = 'Special' AND tt.special_type = 'Riga'
                THEN CAST(t.start_date_time AS DATE) = :routeDate
                ELSE :routeDate between CAST(t.start_date_time AS DATE) and CAST(t.expiration_date_time AS DATE)
            END
            AND length(t.code) > 6
            AND (CASE WHEN t.start_station_id = 386 OR t.stop_station_id = 386
                THEN (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN t.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,8,10)
                    THEN t.line_id in (7,8,10)
                    WHEN :lineId in (3,9,17,18)
                    THEN t.line_id in (3,9,17,18)
                    ELSE t.line_id = :lineId
                END)
                WHEN t.start_station_id = 400 or t.stop_station_id = 400
                THEN (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN t.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,10)
                    THEN t.line_id in (7,10)
                    WHEN :lineId in (2,3,9,17,18)
                    THEN t.line_id in (2,3,9,17,18)
                    ELSE t.line_id = :lineId
                END)
                ELSE (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN t.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,10)
                    THEN t.line_id in (7,10)
                    WHEN :lineId in (3,9,17,18)
                    THEN t.line_id in (3,9,17,18)
                    ELSE t.line_id = :lineId
                END)
            END)
            ELSE (r.route_date = :routeDate AND r.number = :routeNo) OR (r2.route_date = :routeDate AND r2.number = :routeNo)
        END
        AND t.type = 'PV'
        AND (
          t.purchase_time >= :syncDateTime
          OR vld.validation_date_time >= :syncDateTime
          OR ctr.control_date_time >= :syncDateTime
        )
        UNION ALL
        SELECT
            at.ticket_code AS ticketCode,
            CAST(at.valid_from_time AS DATE) AS startDate,
            at.station_from_id as stationFromId,
            at.station_to_id as stationToId,
            at.valid_from_time as validFromTime,
            at.valid_to_time as validToTime,
            CASE
                WHEN (at.station_from_id = 386 AND at.station_to_id = 1) OR (at.station_from_id = 1 AND at.station_to_id = 386) THEN 'Tuk,Jel'
                WHEN (at.station_from_id = 400 AND at.station_to_id = 1) OR (at.station_from_id = 1 AND at.station_to_id = 400) THEN 'Sig,Sk'
                ELSE
                    CASE
                        WHEN l.id IS NULL THEN NULL
                        WHEN LEFT(l.name2_lv, 3) = 'Sku' THEN 'Sk'
                        ELSE LEFT(l.name2_lv, 3)
                    END
            END AS lineCode,
            vld.validation_date_time AS validationDateTime,
            vld.route_number AS validationRouteNumber,
            ctr.control_date_time AS controlDateTime,
            ctr.route_number AS controlRouteNumber,
            at.ticket_type AS ticketTypeId,
            NULL AS price,
            NULL AS priceAdjustments,
            'ATD' AS type,
            false AS controllerAttention
        FROM atd_tickets at
        LEFT JOIN routes r on r.id = at.route_id
        LEFT JOIN lines l ON l.id = r.line_id
        LEFT JOIN LATERAL (
            SELECT tve.validation_date_time, tve.route_number
            FROM ticket_validation_events tve
            WHERE tve.ticket_code = at.ticket_code AND tve.is_validated = TRUE
            ORDER BY tve.validation_date_time DESC
            LIMIT 1
        ) vld ON TRUE
        LEFT JOIN LATERAL (
            SELECT tce.control_date_time, tce.route_number
            FROM ticket_control_events tce
            WHERE tce.ticket_code = at.ticket_code
            ORDER BY tce.control_date_time DESC
            LIMIT 1
        ) ctr ON TRUE
        WHERE CASE WHEN r.id IS NULL
            THEN CAST(at.valid_from_time AS DATE) = :routeDate
            AND (CASE WHEN at.station_from_id = 386 OR at.station_to_id = 386
                THEN (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN at.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,8,10)
                    THEN at.line_id in (7,8,10)
                    WHEN :lineId in (3,9,17,18)
                    THEN at.line_id in (3,9,17,18)
                    ELSE at.line_id = :lineId
                END)
                WHEN at.station_from_id = 400 or at.station_to_id = 400
                THEN (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN at.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,10)
                    THEN at.line_id in (7,10)
                    WHEN :lineId in (2,3,9,17,18)
                    THEN at.line_id in (2,3,9,17,18)
                    ELSE at.line_id = :lineId
                END)
                ELSE (CASE WHEN :lineId in (4,5,6,11,12,14,15,16)
                    THEN at.line_id in (4,5,6,11,12,14,15,16)
                    WHEN :lineId in (7,10)
                    THEN at.line_id in (7,10)
                    WHEN :lineId in (3,9,17,18)
                    THEN at.line_id in (3,9,17,18)
                    ELSE at.line_id = :lineId
                END)
            END)
            ELSE r.route_date = :routeDate AND r.number = :routeNo
        END
        AND (
          at.added_date_time >= :syncDateTime
          OR vld.validation_date_time >= :syncDateTime
          OR ctr.control_date_time >= :syncDateTime
        )
    """, nativeQuery = true)
    List<TicketDTO> findTicketsWithValidationAndRegistration(@Param("routeDate") LocalDate routeDate,
                                                             @Param("routeNo") String routeNo,
                                                             @Param("lineId") Long lineId,
                                                             @Param("syncDateTime") LocalDateTime syncDateTime);

    Optional<Ticket> findFirstByCodeOrderByStartDateTime(String code);

    Optional<Ticket> findFirstByTripIdAndTicketRefId(Long tripId, String ticketRefId);

}
