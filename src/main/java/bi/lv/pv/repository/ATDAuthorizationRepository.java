package bi.lv.pv.repository;

import bi.lv.pv.model.atd.ATDAuthorization;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.Optional;

public interface ATDAuthorizationRepository extends PagingAndSortingRepository<ATDAuthorization, Long>, JpaSpecificationExecutor<ATDAuthorization>, CrudRepository<ATDAuthorization, Long> {

    Optional<ATDAuthorization> findFirstByEnvOrderByIdDesc(String env);

}
