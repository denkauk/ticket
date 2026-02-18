package bi.lv.pv.repository;

import bi.lv.pv.model.Cashier;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.Optional;

public interface CashierRepository extends PagingAndSortingRepository<Cashier, Long>, JpaSpecificationExecutor<Cashier>, CrudRepository<Cashier, Long> {

    Optional<Cashier> findByNumber(String number);
}
