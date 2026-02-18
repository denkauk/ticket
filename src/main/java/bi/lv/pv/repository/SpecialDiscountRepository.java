package bi.lv.pv.repository;

import bi.lv.pv.model.discount.SpecialDiscount;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.time.LocalDate;

public interface SpecialDiscountRepository extends PagingAndSortingRepository<SpecialDiscount, Long>, JpaSpecificationExecutor<SpecialDiscount>, CrudRepository<SpecialDiscount, Long> {

    @Query("""
        SELECT sd FROM SpecialDiscount sd
        WHERE ((sd.activeFrom IS NULL OR sd.activeFrom <= ?1) AND (sd.activeTo IS NULL OR sd.activeTo >= ?1))
    """)
    SpecialDiscount findActiveOnDate(LocalDate date);

}
