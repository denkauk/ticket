package bi.lv.pv.repository;

import bi.lv.pv.model.routePlan.RoutePlanStation;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface RoutePlanStationRepository extends PagingAndSortingRepository<RoutePlanStation, Long>, JpaSpecificationExecutor<RoutePlanStation>, CrudRepository<RoutePlanStation, Long> {
}
