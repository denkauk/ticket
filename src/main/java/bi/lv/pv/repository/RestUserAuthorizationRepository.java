package bi.lv.pv.repository;

import bi.lv.pv.model.RestUserAuthorization;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.Optional;

public interface RestUserAuthorizationRepository extends PagingAndSortingRepository<RestUserAuthorization, Long>, JpaSpecificationExecutor<RestUserAuthorization>, CrudRepository<RestUserAuthorization, Long> {

    Optional<RestUserAuthorization> findByAccountId(String accountId);
}
