package bi.lv.pv.repository;

import bi.lv.pv.model.RequestLog;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface RequestLogRepository extends PagingAndSortingRepository<RequestLog, Long>, JpaSpecificationExecutor<RequestLog>, CrudRepository<RequestLog, Long> {

}
