package bi.lv.pv.repository;

import bi.lv.pv.model.priceMatrix.Price;
import bi.lv.pv.model.priceMatrix.PriceMatrix;
import bi.lv.pv.model.station.Station;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.time.LocalDate;
import java.util.List;

public interface PriceMatrixRepository extends PagingAndSortingRepository<PriceMatrix, Long>, JpaSpecificationExecutor<PriceMatrix>, CrudRepository<PriceMatrix, Long> {

    @Query("""
        SELECT p FROM PriceMatrix pm
        LEFT JOIN pm.prices p
        WHERE pm.id = ?1
        AND p.fromStation IN ?2
        AND p.toStation IN ?3
    """)
    List<Price> getByFromStationInAndToStationIn(Long priceMatrixId, List<Station> stationList1, List<Station> stationList2);

    @Query("""
        SELECT p FROM PriceMatrix pm
        LEFT JOIN pm.prices p
        WHERE ((pm.activeFrom IS NULL OR pm.activeFrom <= CURRENT_DATE) AND (pm.activeTo IS NULL OR pm.activeTo >= CURRENT_DATE))
        AND p.fromStation.id = ?1
        AND p.toStation.id = ?2
    """)
    Price getByFromStationIdAndToStationId(Long fromStationId, Long toStationId);

    @Query("""
        SELECT p FROM PriceMatrix pm
        LEFT JOIN pm.prices p
        WHERE ((pm.activeFrom IS NULL OR pm.activeFrom <= ?3) AND (pm.activeTo IS NULL OR pm.activeTo >= ?3))
        AND p.fromStation.id = ?1
        AND p.toStation.id = ?2
    """)
    Price getByFromStationIdAndToStationIdByDate(Long fromStationId, Long toStationId, LocalDate date);

    @Query("""
        SELECT pm FROM PriceMatrix pm
        JOIN pm.prices p
        WHERE ((pm.activeFrom IS NULL AND pm.activeTo IS NULL)
            OR (pm.activeFrom IS NULL AND pm.activeTo IS NOT NULL AND pm.activeTo >= CURRENT_DATE)
            OR (pm.activeFrom IS NOT NULL AND pm.activeFrom <= CURRENT_DATE AND pm.activeTo IS NULL)
            OR (pm.activeFrom IS NOT NULL AND pm.activeFrom <= CURRENT_DATE AND pm.activeTo IS NOT NULL AND pm.activeTo >= CURRENT_DATE))
    """)
    PriceMatrix getActivePriceMatrix();
}
