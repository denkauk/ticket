package bi.lv.pv.repository;

import bi.lv.pv.model.atd.ATDAuthorizationLog;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface ATDAuthorizationLogRepository extends PagingAndSortingRepository<ATDAuthorizationLog, Long>, JpaSpecificationExecutor<ATDAuthorizationLog>, CrudRepository<ATDAuthorizationLog, Long> {

}
