package bi.lv.pv.repository;

import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.model.partnerPriceMatrix.PartnerPrice;
import bi.lv.pv.model.partnerPriceMatrix.PartnerPriceMatrix;
import bi.lv.pv.model.partnerRoute.PartnerType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;
import java.util.Optional;

public interface PartnerPriceMatrixRepository extends PagingAndSortingRepository<PartnerPriceMatrix, Long>, JpaSpecificationExecutor<PartnerPriceMatrix>, CrudRepository<PartnerPriceMatrix, Long> {

    @Query("""
        SELECT p FROM PartnerPriceMatrix ppm
        LEFT JOIN ppm.prices p
        WHERE ppm.id = ?1
        AND p.fromStation IN ?2
        AND p.toStation IN ?3
    """)
    List<PartnerPrice> getByFromStationInAndToStationIn(Long priceMatrixId, List<DistributionStation> stationList1, List<DistributionStation> stationList2);

    @Query("""
        SELECT p FROM PartnerPriceMatrix ppm
        LEFT JOIN ppm.prices p
        WHERE ppm.partnerType = ?3
        AND p.fromStation.id = ?1
        AND p.toStation.id = ?2
    """)
    Optional<PartnerPrice> getByFromStationIdAndToStationId(Long fromStationId, Long toStationId, PartnerType type);

}
