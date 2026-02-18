package bi.lv.pv.repository;

import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.model.distributionStation.DistributionStationCountry;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;

public interface DistributionStationRepository extends PagingAndSortingRepository<DistributionStation, Long>, JpaSpecificationExecutor<DistributionStation>, CrudRepository<DistributionStation, Long> {

    @Query("""
        SELECT ds FROM DistributionStation ds
        WHERE ds.country = ?1
        ORDER BY ds.nameLv ASC
    """)
    List<DistributionStation> findAllByCountry(DistributionStationCountry country);

    List<DistributionStation> findAllByOrderByIndexAsc();

}
