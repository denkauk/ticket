package bi.lv.pv.repository;

import bi.lv.pv.model.penalty.Penalty;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface PenaltyRepository extends PagingAndSortingRepository<Penalty, Long>, JpaSpecificationExecutor<Penalty>, CrudRepository<Penalty, Long> {

}
