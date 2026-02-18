package bi.lv.pv.repository;

import bi.lv.pv.model.SecondPriceConstant;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.Optional;

public interface SecondPriceConstantRepository extends PagingAndSortingRepository<SecondPriceConstant, Long>, JpaSpecificationExecutor<SecondPriceConstant>, CrudRepository<SecondPriceConstant, Long> {

    @Query(value = """
        select spc.*
        from second_price_constant spc
        limit 1
    """, nativeQuery = true)
    Optional<SecondPriceConstant> findDefault();

}
