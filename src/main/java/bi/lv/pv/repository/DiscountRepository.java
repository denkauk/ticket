package bi.lv.pv.repository;

import bi.lv.pv.model.discount.Discount;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;

public interface DiscountRepository extends PagingAndSortingRepository<Discount, Long>, JpaSpecificationExecutor<Discount>, CrudRepository<Discount, Long> {

    @Query("""
        SELECT d FROM Discount d
        WHERE d.isActive = TRUE
    """)
    List<Discount> findAllActive();

}
