package bi.lv.pv;

import bi.lv.pv.model.role.Menu;
import bi.lv.pv.model.role.Permission;
import bi.lv.pv.repository.MenuRepository;
import bi.lv.pv.repository.PermissionRepository;
import bi.lv.pv.repository.UserRepository;
import bi.lv.pv.utils.Utils;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

public class GlobalInterceptor implements HandlerInterceptor {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MenuRepository menuRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        var user = Utils.getCurrentUser();
        var uri = request.getRequestURI();

        if (uri.startsWith("/resources") || uri.startsWith("/login") || uri.startsWith("/error") ||
                uri.startsWith("/api") || uri.startsWith("/admin/api") || uri.startsWith("/favicon.ico")) {
            if (uri.startsWith("/admin/api/refresh-cache") && user != null) {
                return user.getRole().getRefreshCache();
            }
            return true;
        }

        if (user == null) {
            return true;
        }

        if (uri.equals("/")) {
            return true;
        }

        var role = userRepository.findById(user.getId()).orElseThrow(EntityNotFoundException::new).getRole();

        return role.getPermissions().stream()
                .filter(perm -> {
                    if (perm.getMenu().getUrl() != null) {
                        return uri.contains(perm.getMenu().getUrl());
                    }
                    return false;
                })
                .allMatch(perm -> {
                    if (uri.contains("edit") || uri.contains("delete") || uri.contains("new")) {
                        if (!perm.getEdit()) {
                            throw new RuntimeException("Nedrīkst rediģēt!");
                        }
                        return true;
                    }

                    if (!perm.getView()) {
                        throw new RuntimeException("Nedrīkst skatīt!");
                    }
                    return true;
                });
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) throws Exception {
        var uri = request.getRequestURI();
        if (modelAndView == null) {
            return;
        }

        var viewName = modelAndView.getViewName();
        if (!StringUtils.hasLength(viewName) || viewName.startsWith("redirect:")) {
            return;
        }

        var user = Utils.getCurrentUser();
        Iterable<Menu> menus;
        Permission permission = null;
        boolean refreshCache = false;
        if (user != null) {
            var role = userRepository.findById(user.getId()).orElseThrow(EntityNotFoundException::new).getRole();
            var allowedMenus = menuRepository.getAllowedMenus(role.getId());
            var permissions = permissionRepository.getAllowedMenuPermissions(role.getId());
            menus = allowedMenus.stream()
                    .map(m -> {
                        var menu = new Menu(m);
                        var children = m.getChildren()
                                .stream()
                                .flatMap(c -> permissions.stream()
                                        .filter(mp -> mp.getMenu().getId().equals(c.getId()) && mp.getView())
                                        .map(mp -> new Menu(c)))
                                .toList();
                        menu.getChildren().addAll(children);
                        return menu;
                    })
                    .toList();
            permission = permissions
                    .stream()
                    .filter(x -> x.getMenu().getUrl() != null && uri.contains(x.getMenu().getUrl()))
                    .findFirst()
                    .orElse(null);
            refreshCache = role.getRefreshCache();
        } else {
            menus = menuRepository.getMenus();
        }

        var model = modelAndView.getModelMap();
        model.addAttribute("currentUser", user);
        model.addAttribute("menus", menus);
        model.addAttribute("permission", permission);
        model.addAttribute("refreshCache", refreshCache);
    }
}
