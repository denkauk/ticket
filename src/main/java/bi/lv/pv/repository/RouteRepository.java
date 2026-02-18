package bi.lv.pv.repository;

import bi.lv.pv.model.route.Route;
import bi.lv.pv.model.dto.RouteDTO;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface RouteRepository extends PagingAndSortingRepository<Route, Long>, JpaSpecificationExecutor<Route>, CrudRepository<Route, Long> {

    @Query(value = """
        select unnest(:dates) as missingDates
        except
        select r.route_date
        from routes r
        where r.route_plan_id = :routePlanId
        order by missingDates asc
    """, nativeQuery = true)
    List<Date> findMissingRouteDates(@Param("routePlanId") Long routePlanId,
                                     @Param("dates") LocalDate[] dates);

    Route findByNumberAndRouteDate(String number, LocalDate date);

    @Query("""
        SELECT r FROM Route r
        WHERE r.routeDate = ?1
        AND r.number = ?2
        AND r.routeStatus <> 'CANCELLED'
    """)
    Route findByRouteDateAndNumber(LocalDate date, String number);

    @Query("""
        SELECT r FROM Route r
        WHERE r.routeDate = ?1
        AND (r.number LIKE CONCAT('', ?2, '-%')
        OR r.number LIKE CONCAT('%-', ?2, ''))
        AND r.routeStatus <> 'CANCELLED'
    """)
    Route findByRouteDateAndPartialNumber(LocalDate date, String number);

    Iterable<Route> findByRouteDateOrderByRouteTimeAsc(LocalDate date);

    List<Route> findAllByRoutePlanId(Long routePlanId);

    @Query(value = """
        with route_stations_to as (
        	select rs.route_id as route_id,
        	rs.seq as seq,
        	rs.time_to as time_to
        	from route_stations rs
        	where rs.station_id = :startId
        )
        select r.* from routes r
        left join route_stations_to rs on rs.route_id = r.id
        left join route_stations rs2 on rs2.route_id = r.id
        where (case when rs.time_to >= '00:00' and rs.time_to < '03:00'
        	then r.route_date = cast(:routeDate as date) - 1
        	else r.route_date = :routeDate
        end)
        and rs2.station_id = :endId
        and rs.seq < rs2.seq
        and r.route_status <> 'CANCELLED'
        order by rs.time_to
    """, nativeQuery = true)
    List<Route> findValidRoutes(@Param("routeDate") LocalDate routeDate,
                                @Param("startId") Long startId,
                                @Param("endId") Long endId);

    @Query(value = """
        with route_stations_to as (
        	select rs.route_id as route_id,
        	rs.seq as seq,
        	rs.time_to as time_to
        	from route_stations rs
        	where rs.station_id = :startId
        )
        select r.* from routes r
        left join route_stations_to rs on rs.route_id = r.id
        left join route_stations rs2 on rs2.route_id = r.id
        where (case when rs.time_to >= '00:00' and rs.time_to < '03:00'
        	then r.route_date = cast(:routeDate as date) - 1
        	else r.route_date = :routeDate
        end)
        and r.route_time > :arrivalTime
        and rs2.station_id = :endId
        and rs.seq < rs2.seq
        and r.route_status <> 'CANCELLED'
        order by rs.time_to
    """, nativeQuery = true)
    List<Route> findValidRoutes(@Param("routeDate") LocalDate routeDate,
                                @Param("arrivalTime") LocalTime arrivalTime,
                                @Param("startId") Long startId,
                                @Param("endId") Long endId);

    @Query(value = """
        with route_stations_to as (
        	select rs.route_id as route_id,
        	rs.seq as seq,
        	rs.time_to as time_to
        	from route_stations rs
        	where rs.station_id = :startId
        )
        select r.* from routes r
        left join route_stations_to rs on rs.route_id = r.id
        left join route_stations rs2 on rs2.route_id = r.id
        where (case when rs.time_to >= '00:00' and rs.time_to < '03:00'
        	then r.route_date = cast(:routeDate as date) - 1
        	else r.route_date = :routeDate
        end)
        and rs2.station_id = :endId
        and rs.seq < rs2.seq
        and r.route_status <> 'CANCELLED'
        and r.is_route_lt = false
        order by rs.time_to
    """, nativeQuery = true)
    List<Route> findValidCountryRoutes(@Param("routeDate") LocalDate routeDate,
                                       @Param("startId") Long startId,
                                       @Param("endId") Long endId);

    @Query(value = """
        select r.*
        from routes r
        left join lines l on l.id = r.line_id
        left join stations s on s.id = r.station_to_id
        left join route_stations rs on rs.route_id = r.id and rs.station_id = s.id
        where r.route_date + r.route_time - 20 * interval '1 minute' <= now()
        and (case when r.route_time >= rs.time_to
        	then r.route_date + 1 + rs.time_to + 30 * interval '1 minute'
        	else r.route_date + rs.time_to + 30 * interval '1 minute'
        	end) >= now()
    """, nativeQuery = true)
    List<Route> findAllCurrentlyActive();

    @Query(value = """
        select r.*
        from routes r
        left join lines l on l.id = r.line_id
        left join line_stations ls on ls.line_id = l.id and ls.station_id = r.station_from_id
        left join line_stations ls2 on ls2.line_id = l.id and ls2.station_id = r.station_to_id
        left join route_stations rs on rs.route_id = r.id and rs.station_id = :startStopId
        left join route_stations rs2 on rs2.route_id = r.id and rs2.station_id = :endStopId
        where (r.route_date + r.route_time) > :startDateTime
        and rs2.id notnull
        and ls.seq < ls2.seq
        and r.route_status <> 'CANCELLED'
        order by (r.route_date + r.route_time)
        limit 1
    """, nativeQuery = true)
    Route findAdditionalRouteFromRiga(@Param("startDateTime") LocalDateTime startDateTime,
                                      @Param("startStopId") Long startStopId,
                                      @Param("endStopId") Long endStopId);

    @Query(value = """
        select r.*
        from routes r
        left join lines l on l.id = r.line_id
        left join line_stations ls on ls.line_id = l.id and ls.station_id = r.station_from_id
        left join line_stations ls2 on ls2.line_id = l.id and ls2.station_id = r.station_to_id
        left join route_stations rs on rs.route_id = r.id and rs.station_id = :startStopId
        left join route_stations rs2 on rs2.route_id = r.id and rs2.station_id = :endStopId
        where (r.route_date + r.route_time) > :startDateTime
        and rs2.id notnull
        and ls.seq > ls2.seq
        and r.route_status <> 'CANCELLED'
        order by (r.route_date + r.route_time)
        limit 1
    """, nativeQuery = true)
    Route findAdditionalRouteToRiga(@Param("startDateTime") LocalDateTime startDateTime,
                                    @Param("startStopId") Long startStopId,
                                    @Param("endStopId") Long endStopId);

    @Query(value = """
        select case when count(*) > 0
        	then false
        	else true
        end
        from routes r
        where trim(r.number) = :number
        and r.route_status <> 'CANCELLED'
        and r.route_date = :date
        and r.id <> :id
    """, nativeQuery = true)
    boolean allowToSave(@Param("number") String number,
                        @Param("date") LocalDate date,
                        @Param("id") Long id);

    @Query(value = """
        with last_station_seq as (
        	select r.id as route_id,
        	max(rs.seq) as max_seq
        	from routes r
        	join route_stations rs on rs.route_id = r.id
        	where (r.route_date + r.route_time) >= (cast(:routeDate as date) + cast('03:00' as time))
        	and (r.route_date + r.route_time) <= ((cast(:routeDate as date) + interval '1 day') + cast('02:59' as time))
        	group by r.id
        )
        select distinct on (r.id) r.*
        from routes r
        join last_station_seq lss on lss.route_id = r.id
        join route_stations rs on rs.route_id = r.id and rs.seq = lss.max_seq
        join route_stations rs2 on rs2.route_id = r.id and (rs2.station_id = :validFromStationId or rs2.station_id = :fromStationId)
        join route_stations rs3 on rs3.route_id = r.id and (rs3.station_id = :validToStationId or rs3.station_id = :toStationId)
        where (r.route_date + r.route_time) - interval '20 minutes' <= now()
        and (case when r.route_time <= rs.time_from
        	then (r.route_date + rs.time_from)
        	else r.route_date + interval '1 day' + rs.time_from
        end) >= now()
    """, nativeQuery = true)
    List<Route> possibleSubscriptionTicketRoutes(@Param("validFromStationId") Long validFromStationId,
                                                 @Param("validToStationId") Long validToStationId,
                                                 @Param("fromStationId") Long fromStationId,
                                                 @Param("toStationId") Long toStationId,
                                                 @Param("routeDate") LocalDate routeDate);

    @Query(value = """
        with last_station_seq as (
        	select r.id as route_id,
        	max(rs.seq) as max_seq
        	from routes r
        	join route_stations rs on rs.route_id = r.id
        	where (r.route_date + r.route_time) >= (cast(:routeDate as date) + cast('03:00' as time))
        	and (r.route_date + r.route_time) <= ((cast(:routeDate as date) + interval '1 day') + cast('02:59' as time))
        	group by r.id
        )
        select distinct on (r.id) r.*
        from routes r
        join last_station_seq lss on lss.route_id = r.id
        join route_stations rs on rs.route_id = r.id and rs.seq = lss.max_seq
        join route_stations rs2 on rs2.route_id = r.id and (rs2.station_id = :validFromStationId or rs2.station_id = :fromStationId)
        join route_stations rs3 on rs3.route_id = r.id and (rs3.station_id = :validToStationId or rs3.station_id = :toStationId)
        where (r.route_date + r.route_time) - interval '20 minutes' <= now()
        and (case when r.route_time <= rs.time_from
        	then (r.route_date + rs.time_from)
        	else r.route_date + interval '1 day' + rs.time_from
        end) >= now()
        and r.id = :routeId
    """, nativeQuery = true)
    List<Route> possibleStandardTicketRoute(@Param("validFromStationId") Long validFromStationId,
                                            @Param("validToStationId") Long validToStationId,
                                            @Param("fromStationId") Long fromStationId,
                                            @Param("toStationId") Long toStationId,
                                            @Param("routeDate") LocalDate routeDate,
                                            @Param("routeId") Long routeId);

    @Query(value = """
        with last_station_seq as (
        	select r.id as route_id,
        	max(rs.seq) as max_seq
        	from routes r
        	join route_stations rs on rs.route_id = r.id
        	where (r.route_date + r.route_time) >= (cast(:routeDate as date) + cast('03:00' as time))
        	and (r.route_date + r.route_time) <= ((cast(:routeDate as date) + interval '1 day') + cast('02:59' as time))
        	group by r.id
        )
        select distinct on (r.id) r.*
        from routes r
        join last_station_seq lss on lss.route_id = r.id
        join route_stations rs on rs.route_id = r.id and rs.seq = lss.max_seq
        join route_stations rs2 on rs2.route_id = r.id and (rs2.station_id = :validFromStationId or rs2.station_id = :fromStationId)
        join route_stations rs3 on rs3.route_id = r.id and (rs3.station_id = :validToStationId or rs3.station_id = :toStationId)
        where (r.route_date + r.route_time) - interval '20 minutes' <= now()
        and (case when r.route_time <= rs.time_from
        	then (r.route_date + rs.time_from)
        	else r.route_date + interval '1 day' + rs.time_from
        end) >= now()
        and r.id = :routeId
        union
        select distinct on (r.id) r.*
        from routes r
        join last_station_seq lss on lss.route_id = r.id
        join route_stations rs on rs.route_id = r.id and rs.seq = lss.max_seq
        join route_stations rs2 on rs2.route_id = r.id and (rs2.station_id = :validFromStationId or rs2.station_id = :fromStationId)
        join route_stations rs3 on rs3.route_id = r.id and (rs3.station_id = :validToStationId or rs3.station_id = :toStationId)
        where (r.route_date + r.route_time) - interval '20 minutes' <= now()
        and (case when r.route_time <= rs.time_from
        	then (r.route_date + rs.time_from)
        	else r.route_date + interval '1 day' + rs.time_from
        end) >= now()
        and r.id = :additionalRouteId
    """, nativeQuery = true)
    List<Route> possibleStandardTicketRoutes(@Param("validFromStationId") Long validFromStationId,
                                             @Param("validToStationId") Long validToStationId,
                                             @Param("fromStationId") Long fromStationId,
                                             @Param("toStationId") Long toStationId,
                                             @Param("routeDate") LocalDate routeDate,
                                             @Param("routeId") Long routeId,
                                             @Param("additionalRouteId") Long additionalRouteId);

    @Query(value = """
        select r.*
        from routes r
        join route_stations rs on rs.route_id = r.id and rs.station_id = :validFromStationId
        join route_stations rs2 on rs2.route_id = r.id and rs2.station_id = :validToStationId
        where r.route_date = :routeDate
        and rs.seq < rs2.seq
        and case when rs.time_from <= rs2.time_to
        	then ((r.route_date + rs2.time_to) + interval '1 hour') >= now()
        	else ((r.route_date + interval '1 day' + rs2.time_to) + interval '1 hour') >= now()
        end
        limit 1
    """, nativeQuery = true)
    Optional<Route> validRoute(@Param("routeDate") LocalDate routeDate, @Param("validFromStationId") Long validFromStationId,
                               @Param("validToStationId") Long validToStationId);

    @Query("""
        SELECT r FROM Route r
        WHERE r.routeDate = ?1
        AND r.isRouteLT = TRUE
        AND r.routeStatus <> 'CANCELLED'
        ORDER BY r.routeTime ASC
    """)
    List<Route> findByDateLT(LocalDate date);

    @Query("""
        SELECT r FROM Route r
        WHERE r.routeDate = ?1
        AND (r.number = ?2
        OR r.number LIKE CONCAT('', ?2, '-%')
        OR r.number LIKE CONCAT('%-', ?2, ''))
        AND r.routeStatus <> 'CANCELLED'
    """)
    Route findCombinedRouteByDateAndNumber(LocalDate date, String routeNo);

    @Query(value = """
        WITH recent_routes AS (
            SELECT id
            FROM routes
            WHERE route_date >= current_date
            AND route_status <> 'CANCELLED'
        ),
        route_stations_agg AS (
            SELECT
                rs.route_id,
                json_agg(
                    json_build_object(
                        'stationId', s.id,
                        'nameLv', s.name_lv,
                        'timeFrom', rs.time_from,
                        'timeTo', rs.time_to,
                        'seq', rs.seq,
                        'zone', s.zone,
                        'zone2', s.zone2,
                        'commentLv', s.comment_lv,
                        'commentEng', s.comment_eng
                    ) ORDER BY rs.seq
                ) AS route_stations
            FROM route_stations rs
            JOIN stations s ON s.id = rs.station_id
            WHERE rs.route_id IN (SELECT id FROM recent_routes)
            GROUP BY rs.route_id
        ),
        carriages_agg AS (
            SELECT
                vehicle_id,
                bool_or(bicycle_holder_count > 0) AS exist
            FROM carriages
            GROUP BY vehicle_id
        ),
        route_replacements_agg AS (
            SELECT
                rr.route_id,
                json_agg(
                    json_build_object(
                        'fromStationId', rr.from_station_id,
                        'toStationId', rr.to_station_id,
                        'action', rr.action,
                        'type', rr.type,
                        'fuel', rr.fuel
                    )
                ) AS route_replacements
            FROM route_replacements rr
            WHERE rr.route_id IN (SELECT id FROM recent_routes)
            GROUP BY rr.route_id
        )
        SELECT
            r.id AS id,
            r.schedule_id AS scheduleId,
            r.number AS routeNumber,
            r.route_date AS routeDate,
            r.route_time AS routeTimeFrom,
            r.route_time_to AS routeTimeTo,
            r.line_id AS lineId,
            sf.id AS stationFromId,
            sf.name_lv AS stationFromNameLv,
            st.id AS stationToId,
            st.name_lv AS stationToNameLv,
            r.from_riga AS fromRiga,
            r.route_class AS routeClass,
            r.platform_number AS platformNumber,
            r.disable_web_discount AS disableWebDiscount,
            r.is_route_lt AS isRouteLT,
            r.is_bus AS isBus,
            r.disallow_tickets AS disallowTickets,
            t.id AS trainId,
            t.number AS trainNumber,
            t.type AS trainType,
            v.vehicle_serie AS vehicleSerie,
            tr.name_lv AS ticketRegulationNameLv,
            tr.name_en AS ticketRegulationNameEn,
            r.route_seat_lt_id AS routeSeatId,
            COALESCE(c.exist, false) AS isBicycleHolder,
            rr.route_replacements AS replacements,
            rs.route_stations AS stations
        FROM routes r
        LEFT JOIN stations sf ON sf.id = r.station_from_id
        LEFT JOIN stations st ON st.id = r.station_to_id
        LEFT JOIN trains t ON t.id = r.planned_train_id
        LEFT JOIN vehicles v ON v.id = r.vehicle_id
        LEFT JOIN ticket_regulations tr ON tr.id = r.ticket_regulation_id
        LEFT JOIN carriages_agg c ON c.vehicle_id = v.id
        LEFT JOIN route_replacements_agg rr ON rr.route_id = r.id
        LEFT JOIN route_stations_agg rs ON rs.route_id = r.id
        WHERE r.route_date >= current_date
        AND r.route_status <> 'CANCELLED'
        AND EXISTS (
            SELECT 1 FROM route_stations rs2
            WHERE rs2.route_id = r.id
            AND rs2.station_id = ?1
        )
        ORDER BY r.route_date, r.route_time
    """, nativeQuery = true)
    List<RouteDTO> findRoutesForNext10Days(Long stationId);

    @Query(value = """
        WITH recent_routes AS (
            SELECT id
            FROM routes
            WHERE route_date = ?1
        	AND from_riga = ?3
            AND route_status <> 'CANCELLED'
        ),
        route_stations_agg AS (
            SELECT
                rs.route_id,
                json_agg(
                    json_build_object(
                        'stationId', s.id,
                        'nameLv', s.name_lv,
                        'timeFrom', rs.time_from,
                        'timeTo', rs.time_to,
                        'seq', rs.seq,
                        'zone', s.zone,
                        'zone2', s.zone2,
                        'commentLv', s.comment_lv,
                        'commentEng', s.comment_eng
                    ) ORDER BY rs.seq
                ) AS route_stations
            FROM route_stations rs
            JOIN stations s ON s.id = rs.station_id
            WHERE rs.route_id IN (SELECT id FROM recent_routes)
            GROUP BY rs.route_id
        ),
        carriages_agg AS (
            SELECT
                vehicle_id,
                bool_or(bicycle_holder_count > 0) AS exist
            FROM carriages
            GROUP BY vehicle_id
        ),
        route_replacements_agg AS (
            SELECT
                rr.route_id,
                json_agg(
                    json_build_object(
                        'fromStationId', rr.from_station_id,
                        'toStationId', rr.to_station_id,
                        'action', rr.action,
                        'type', rr.type,
                        'fuel', rr.fuel
                    )
                ) AS route_replacements
            FROM route_replacements rr
            WHERE rr.route_id IN (SELECT id FROM recent_routes)
            GROUP BY rr.route_id
        )
        SELECT
            r.id AS id,
            r.schedule_id AS scheduleId,
            r.number AS routeNumber,
            r.route_date AS routeDate,
            r.route_time AS routeTimeFrom,
            r.route_time_to AS routeTimeTo,
            r.line_id AS lineId,
            sf.id AS stationFromId,
            sf.name_lv AS stationFromNameLv,
            st.id AS stationToId,
            st.name_lv AS stationToNameLv,
            r.from_riga AS fromRiga,
            r.route_class AS routeClass,
            r.platform_number AS platformNumber,
            r.disable_web_discount AS disableWebDiscount,
            r.is_route_lt AS isRouteLT,
            r.is_bus AS isBus,
            r.disallow_tickets AS disallowTickets,
            t.id AS trainId,
            t.number AS trainNumber,
            t.type AS trainType,
            v.vehicle_serie AS vehicleSerie,
            tr.name_lv AS ticketRegulationNameLv,
            tr.name_en AS ticketRegulationNameEn,
            r.route_seat_lt_id AS routeSeatId,
            COALESCE(c.exist, false) AS isBicycleHolder,
            rr.route_replacements AS replacements,
            rs.route_stations AS stations
        FROM routes r
        LEFT JOIN stations sf ON sf.id = r.station_from_id
        LEFT JOIN stations st ON st.id = r.station_to_id
        LEFT JOIN trains t ON t.id = r.planned_train_id
        LEFT JOIN vehicles v ON v.id = r.vehicle_id
        LEFT JOIN ticket_regulations tr ON tr.id = r.ticket_regulation_id
        LEFT JOIN carriages_agg c ON c.vehicle_id = v.id
        LEFT JOIN route_replacements_agg rr ON rr.route_id = r.id
        LEFT JOIN route_stations_agg rs ON rs.route_id = r.id
        WHERE r.route_date = ?1
        AND r.from_riga = ?3
        AND r.route_status <> 'CANCELLED'
        AND EXISTS (
        	SELECT 1 FROM route_stations rs2
        	WHERE rs2.route_id = r.id
        	AND rs2.station_id = ?2
        )
        ORDER BY r.route_date, r.route_time
    """, nativeQuery = true)
    List<RouteDTO> findRoutesForSpecificDay(LocalDate routeDate, Long stationId, Boolean fromRiga);

    @Query(value = """
        WITH recent_routes AS (
            SELECT id
            FROM routes
            WHERE route_date = ?1
            AND route_status <> 'CANCELLED'
        ),
        route_stations_agg AS (
            SELECT
                rs.route_id,
                json_agg(
                    json_build_object(
                        'stationId', s.id,
                        'nameLv', s.name_lv,
                        'timeFrom', rs.time_from,
                        'timeTo', rs.time_to
                    ) ORDER BY rs.seq
                ) AS route_stations
            FROM route_stations rs
            JOIN stations s ON s.id = rs.station_id
            WHERE rs.route_id IN (SELECT id FROM recent_routes)
            GROUP BY rs.route_id
        ),
        route_replacements_agg AS (
            SELECT
                rr.route_id,
                json_agg(
                    json_build_object(
                        'fromStationId', rr.from_station_id,
                        'toStationId', rr.to_station_id,
                        'action', rr.action,
                        'type', rr.type,
                        'fuel', rr.fuel
                    )
                ) AS route_replacements
            FROM route_replacements rr
            WHERE rr.route_id IN (SELECT id FROM recent_routes)
            GROUP BY rr.route_id
        )
        SELECT
            r.id AS id,
            r.number AS routeNumber,
            r.route_time AS routeTimeFrom,
            r.route_time_to AS routeTimeTo,
            sf.id AS stationFromId,
            sf.name_lv AS stationFromNameLv,
            st.id AS stationToId,
            st.name_lv AS stationToNameLv,
            r.is_bus AS isBus,
            t.type AS trainType,
            rr.route_replacements AS replacements,
            rs.route_stations AS stations
        FROM routes r
        LEFT JOIN stations sf ON sf.id = r.station_from_id
        LEFT JOIN stations st ON st.id = r.station_to_id
        LEFT JOIN trains t ON t.id = r.planned_train_id
        LEFT JOIN route_replacements_agg rr ON rr.route_id = r.id
        LEFT JOIN route_stations_agg rs ON rs.route_id = r.id
        WHERE r.route_date = ?1
        AND r.route_status <> 'CANCELLED'
        ORDER BY r.route_date, r.route_time
    """, nativeQuery = true)
    List<RouteDTO> findRoutesForSpecificDay(LocalDate routeDate);

    @Query("""
        SELECT r FROM Route r
        WHERE r.routeDate = ?1
        AND r.routeStatus = 'OPEN'
        ORDER BY r.routeTime ASC
    """)
    List<Route> findByDateActive(LocalDate date);

    @Query("""
        SELECT r FROM Route r
        WHERE r.routeStatus = 'OPEN'
        ORDER BY r.routeTime ASC
    """)
    List<Route> findAllActive();

    @Query("""
        SELECT r FROM Route r
        WHERE r.routePlan IS NULL
        OR r.routeStatus = 'CANCELLED'
    """)
    List<Route> findAllChanged();
}
