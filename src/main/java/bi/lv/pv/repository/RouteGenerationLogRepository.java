package bi.lv.pv.repository;

import bi.lv.pv.model.route.RouteGenerationLog;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface RouteGenerationLogRepository extends PagingAndSortingRepository<RouteGenerationLog, Long>, JpaSpecificationExecutor<RouteGenerationLog>, CrudRepository<RouteGenerationLog, Long> {

}
