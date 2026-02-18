package bi.lv.pv.repository;

import bi.lv.pv.model.line.LineStations;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.Optional;

public interface LineStationsRepository extends PagingAndSortingRepository<LineStations, Long>, JpaSpecificationExecutor<LineStations>, CrudRepository<LineStations, Long> {

    @Query(value = """
        select ls.*
        from lines l
        left join line_stations ls on ls.line_id = l.id
        left join stations s on s.id = ls.station_id
        where l.id = :lineId
        and (s.zone = :zone or s.zone2 = :zone)
        order by ls.seq asc
        limit 1
    """, nativeQuery = true)
    LineStations getFirstByLineIdAndStationZoneOrStationZone2OrderBySeqAsc(Long lineId, String zone);

    LineStations getFirstByLineIdAndStationZoneOrderBySeqDesc(Long lineId, String zone);

    Optional<LineStations> findFirstByStation_Id(Long stationId);
}
