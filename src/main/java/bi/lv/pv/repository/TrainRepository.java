package bi.lv.pv.repository;

import bi.lv.pv.model.train.Train;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface TrainRepository extends PagingAndSortingRepository<Train, Long>, JpaSpecificationExecutor<Train>, CrudRepository<Train, Long> {
}
