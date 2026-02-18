package bi.lv.pv.repository;

import bi.lv.pv.model.ZoneTariff;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ZoneTariffRepository extends ReadOnlyRepository<ZoneTariff, Long>  {

    @Query(value = """
        select zt.*
        from zone_tariffs zt
        where zt.line1 = :line1
        and zt.from_riga1 = :fromRiga1
        and zt.zone1 = :zone1
        and (case when :line2 = '' or :line2 is null
            then zt.line2 = '' or zt.line2 is null
            else zt.line2 = :line2
            end)
        and (case when :fromRiga2 is null
            then zt.from_riga2 is null
            else zt.from_riga2 = :fromRiga2
            end)
        and (case when :zone2 = '' or :zone2 is null
            then zt.zone2 = '' or zt.zone2 is null
            else zt.zone2 = :zone2
            end)
        and zt.valid_from <= :currentDate
        and zt.valid_to >= :currentDate
        order by id desc
        limit 1
    """, nativeQuery = true)
    ZoneTariff findZoneTariff(@Param("line1") String line1,
                              @Param("fromRiga1") Long fromRiga1,
                              @Param("zone1") String zone1,
                              @Param("line2") String line2,
                              @Param("fromRiga2") Long fromRiga2,
                              @Param("zone2") String zone2,
                              @Param("currentDate") LocalDate currentDate);

    @Query(value = """
        select zt.*
        from zone_tariffs zt
        where zt.line1 = :line1
        and zt.from_riga1 = :fromRiga1
        and zt.zone1 = :zone1
        and (case when :line2 = '' or :line2 is null
            then zt.line2 = '' or zt.line2 is null
            else zt.line2 = :line2
            end)
        and (case when :fromRiga2 is null
            then zt.from_riga2 is null
            else zt.from_riga2 = :fromRiga2
            end)
        and (case when :zone2 = '' or :zone2 is null
            then zt.zone2 = '' or zt.zone2 is null
            else zt.zone2 = :zone2
            end)
        and zt.valid_from <= :currentDate
        and zt.valid_to >= :currentDate
        order by id desc
    """, nativeQuery = true)
    List<ZoneTariff> findZoneTariffs(@Param("line1") String line1,
                                     @Param("fromRiga1") Long fromRiga1,
                                     @Param("zone1") String zone1,
                                     @Param("line2") String line2,
                                     @Param("fromRiga2") Long fromRiga2,
                                     @Param("zone2") String zone2,
                                     @Param("currentDate") LocalDate currentDate);

}
