package bi.lv.pv.repository;

import bi.lv.pv.model.Surcharge;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;
import java.util.Optional;

public interface SurchargeRepository extends PagingAndSortingRepository<Surcharge, Long>, JpaSpecificationExecutor<Surcharge>, CrudRepository<Surcharge, Long> {

    @Query("""
        SELECT s FROM Surcharge s
        WHERE s.isActive = TRUE
    """)
    List<Surcharge> findAllActive();

    @Query("""
        SELECT s FROM Surcharge s
        WHERE s.id = 8
    """)
    Optional<Surcharge> findSurchargeOutsideZone();

}
