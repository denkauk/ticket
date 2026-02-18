package bi.lv.pv.repository;

import bi.lv.pv.model.RequestSync;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.Optional;

public interface RequestSyncRepository extends PagingAndSortingRepository<RequestSync, Long>, JpaSpecificationExecutor<RequestSync>, CrudRepository<RequestSync, Long> {

    Optional<RequestSync> findByServiceName(String serviceName);

    Optional<RequestSync> findByServiceNameAndRouteNo(String serviceName, String routeNo);
}
