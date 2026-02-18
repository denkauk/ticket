package bi.lv.pv.controller;

import bi.lv.pv.model.role.Role;
import bi.lv.pv.service.RoleService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;

@Controller
@RequestMapping("/roles")
public class RoleController extends BaseController {

    @Autowired
    private RoleService roleService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "name", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("roles", roleService.list(search, pageable));
        model.setViewName("roles/list");
        return model;
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        if (id != 0) {
            var role = roleService.get(id);
            var permissions = new ArrayList<>(role.getPermissions());
            role.getPermissions().clear();
            role.getPermissions().addAll(permissions.stream().sorted(Comparator.comparing(permission -> permission.getMenu().getIndex())).toList());
            modelAndView.addObject("role", role);
            setFormAttributes(modelAndView, FormType.EDIT);
            modelAndView.setViewName("roles/form");
            return modelAndView;
        } else {
            throw new EntityNotFoundException("Loma ar ID=" + id + " neeksistē!");
        }
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid Role role, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("role", role);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("roles/form");
            return model;
        }

        roleService.update(role.getId(), role);
        model.setViewName(getFormRedirect("/roles"));
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("role", new Role(roleService.initPermissions()));
        modelAndView.setViewName("roles/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid Role role, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("roles/form");
            return modelAndView;
        }

        roleService.add(role);
        modelAndView.setViewName(getFormRedirect("/roles"));
        return modelAndView;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        if (id != 0) {
            roleService.delete(id);
            return getReferrerRedirect("/roles");
        } else {
            throw new EntityNotFoundException("Loma ar ID=" + id + " neeksistē!");
        }
    }
}
