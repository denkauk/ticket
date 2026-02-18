package bi.lv.pv.repository;

import bi.lv.pv.model.line.Line;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LineRepository extends PagingAndSortingRepository<Line, Long>, JpaSpecificationExecutor<Line>, CrudRepository<Line, Long> {

    Optional<Line> findByCode(String code);

    @Query(value = """
        SELECT EXISTS(SELECT l.* FROM lines l
        LEFT JOIN line_stations ls on ls.line_id = l.id
        LEFT JOIN line_stations ls2 on ls2.line_id = l.id
        WHERE ls.station_id = :stationId
        AND ls2.station_id = :stationId2
        ORDER BY l.id)
    """, nativeQuery = true)
    boolean existsStationsOnSameLine(@Param("stationId") Long stationId, @Param("stationId2") Long stationId2);

    @Query(value = """
        SELECT l.* FROM lines l
        LEFT JOIN line_stations ls on ls.line_id = l.id
        LEFT JOIN line_stations ls2 on ls2.line_id = l.id
        WHERE ls.station_id = :stationId
        AND ls2.station_id = :stationId2
        ORDER BY l.id
        LIMIT 1
    """, nativeQuery = true)
    Line findFirstByStations(@Param("stationId") Long stationId, @Param("stationId2") Long stationId2);

    @Query("""
        SELECT l FROM Line l
        LEFT JOIN l.lineStations ls
        WHERE ls.station.id = ?1
    """)
    List<Line> findByStation(Long stationId);

    @Query(value = """
        SELECT l.* FROM lines l
        LEFT JOIN line_stations ls on ls.line_id = l.id
        LEFT JOIN line_stations ls2 on ls2.line_id = l.id
        WHERE ls.station_id = :fromStationId
        AND ls2.station_id = :toStationId
        AND LENGTH(TRIM(l.code)) > 0
        LIMIT 1
    """, nativeQuery = true)
    Line getLineInZones(@Param("fromStationId") Long fromStationId, @Param("toStationId") Long toStationId);

    @Query(value = """
        SELECT ls.seq <= ls2.seq
        FROM lines l
        JOIN line_stations ls on ls.line_id = l.id and ls.station_id = ?1
        JOIN line_stations ls2 on ls2.line_id = l.id and ls2.station_id = ?2
        ORDER BY l.id
        LIMIT 1;
    """, nativeQuery = true)
    Boolean isFromRiga(Long startId, Long endId);

}
