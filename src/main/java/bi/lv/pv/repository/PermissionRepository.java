package bi.lv.pv.repository;

import bi.lv.pv.model.role.Permission;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PermissionRepository extends PagingAndSortingRepository<Permission, Long>, JpaSpecificationExecutor<Permission>, CrudRepository<Permission, Long> {

    @Query(value = """
        select p.*
        from permissions p
        where p.role_id = :roleId
        and p.view = true
    """, nativeQuery = true)
    List<Permission> getAllowedMenuPermissions(@Param("roleId") Long roleId);

}
