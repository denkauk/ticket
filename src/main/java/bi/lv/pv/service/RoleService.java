package bi.lv.pv.service;

import bi.lv.pv.model.role.Permission;
import bi.lv.pv.model.role.Role;
import bi.lv.pv.repository.MenuRepository;
import bi.lv.pv.repository.RoleRepository;
import com.google.common.collect.ImmutableMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class RoleService extends BaseService<Role, RoleRepository> {

    @Autowired
    private MenuRepository menuRepository;

    public RoleService() {
        super(Role.class, new ImmutableMap.Builder<String, SearchMapping<Role>>()
                .put("id", value -> (p, cq, cb) -> cb.equal(p.get("id"), Long.valueOf(value)))
                .put("name", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("name")), "%" + value.toLowerCase() + "%"))
                .build());
    }

    public Iterable<Role> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<Role> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec.and((Specification<Role>) (r, q, cb) -> cb.greaterThan(r.get("id"), 0)), pageable);
    }

    @Transactional
    public void update(Role role) {
        repository.save(role);
    }

    @Transactional
    public void add(Role role) {
        repository.save(role);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<Role> findAll(){
        return repository.findAll((Specification<Role>) (r, q, cb) -> cb.greaterThan(r.get("id"), 0));
    }

    public List<Permission> initPermissions() {
        var permissions = new ArrayList<Permission>();
        var menus = menuRepository.findAll(Sort.by("index"));

        menus.forEach(menu -> {
            var permission = new Permission();
            permission.setMenu(menu);
            permissions.add(permission);
        });
        return permissions;
    }
}
