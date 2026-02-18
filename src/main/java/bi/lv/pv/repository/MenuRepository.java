package bi.lv.pv.repository;

import bi.lv.pv.model.role.Menu;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MenuRepository extends PagingAndSortingRepository<Menu, Long>, JpaSpecificationExecutor<Menu>, CrudRepository<Menu, Long> {

    @Query("""
        SELECT m FROM Menu m
        WHERE m.type = 'MENU'
        ORDER BY m.index ASC
    """)
    List<Menu> getMenus();

    @Query(value = """
        select m.*
        from permissions p
        inner join menus m on m.id = p.menu_id
        where m.parent_id isnull
        and p.role_id = :roleId
        and p.view = true
        order by m.index asc
    """, nativeQuery = true)
    List<Menu> getAllowedMenus(@Param("roleId") Long roleId);

}
