package bi.lv.pv.repository;

import bi.lv.pv.model.station.Station;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

public interface StationRepository extends PagingAndSortingRepository<Station, Long>, JpaSpecificationExecutor<Station>, CrudRepository<Station, Long> {

    @Query("""
        SELECT s FROM Station s
        LEFT JOIN s.lineStations ls
        WHERE ls.line.id = ?1
        ORDER BY ls.station.nameLv ASC
    """)
    Iterable<Station> findAllInLine(Long lineId);

    @Query(value = """
        with closest_stations as (
            select s.id as id,
            min(abs(cast(s.latitude as numeric) - cast(:latitude as numeric)) + abs(cast(s.longitude as numeric) - cast(:longitude as numeric))) as gps
            from stations s
            group by s.id
            order by gps asc
            limit 1
        )
        select s.*
        from stations s
        join closest_stations cs on cs.id = s.id
    """, nativeQuery = true)
    Station closestStation(@Param("latitude") String latitude,
                           @Param("longitude") String longitude);

    @Query(value = """
        with jurmala as (
        	select ls.line_id as line_id,
        	ls.seq as seq,
        	ls2.seq as seq2
        	from line_stations ls
        	left join line_stations ls2 on ls2.line_id = ls.line_id
        	where ls.station_id = 1
        	and ls2.station_id = 395
        )
        select exists(select *
            from line_stations ls
            left join line_stations ls2 on ls2.line_id = ls.line_id
            left join jurmala j on j.line_id = ls.line_id
            where j.line_id notnull
            and ls.station_id = :startStopId
            and ls2.station_id = :endStopId
            and j.seq <= ls.seq and j.seq <= ls2.seq
            and j.seq2 >= ls.seq and j.seq2 >= ls2.seq);
    """, nativeQuery = true)
    boolean isJurmalaStations(@Param("startStopId") Long startStopId, @Param("endStopId") Long endStopId);

}
