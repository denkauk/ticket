package bi.lv.pv.controller;

import bi.lv.pv.model.role.Role;
import bi.lv.pv.model.User;
import bi.lv.pv.service.RoleService;
import bi.lv.pv.service.UserService;
import bi.lv.pv.utils.Utils;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/users")
public class UsersController extends BaseController {

    @Autowired
    private UserService userService;

    @Autowired
    private RoleService roleService;

    @InitBinder("user")
    protected void initBinder(WebDataBinder binder){
        binder.addValidators(new Validator() {
            @Override
            public boolean supports(Class<?> clazz) {
                return User.class.isAssignableFrom(clazz);
            }

            @Override
            public void validate(Object target, Errors errors) {
                var user = (User) target;
                var original = user.getId() != null ? userService.getOptional(user.getId()) : Optional.<User>empty();

                if (original.isPresent()) { // edit user

                } else { // new user
                    if (StringUtils.isBlank(user.getPassword()))
                        errors.rejectValue("password", "users.new.form.password.empty");

                    if (StringUtils.isBlank(user.getPasswordRepeated()))
                        errors.rejectValue("passwordRepeated", "users.new.form.passwordRepeat.empty");
                }

                userService.findByEmail(user.getEmail())
                        .ifPresent(e -> {
                            if (!e.getId().equals(user.getId())) {
                                errors.rejectValue("email", "users.new.form.emailAlreadyExists");
                            }
                        });

                if (StringUtils.isNotBlank(user.getPassword())) {
                    if (user.getPassword().length() < 5 && user.getPassword().length() > 0) {
                        errors.rejectValue("password", "users.new.form.password.bad");
                    }

                    if (!user.getPassword().equals(user.getPasswordRepeated())) {
                        errors.rejectValue("passwordRepeated", "users.new.form.password.notMatch");
                    }
                }
            }
        });
    }

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("users", userService.list(search, pageable));
        model.setViewName("users/list");
        return model;
    }

    @ModelAttribute("roles")
    public Iterable<Role> getAllRoles() {
        return roleService.findAll();
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        if (id != 0) {
            var user = userService.get(id);
            modelAndView.addObject("user", user);
            setFormAttributes(modelAndView, FormType.EDIT);
            modelAndView.setViewName("users/form");
            return modelAndView;
        } else {
            throw new EntityNotFoundException("Lietotājs ar ID=" + id + " neeksistē!");
        }
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid User user, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("user", user);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("users/form");
            return model;
        }

        userService.update(user.getId(), user);
        model.setViewName(getFormRedirect("/users"));
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("user", new User());
        modelAndView.setViewName("users/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid User user, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("users/form");
            return modelAndView;
        }

        userService.add(user);
        modelAndView.setViewName(getFormRedirect("/users"));
        return modelAndView;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) throws Exception {
        if (id != 0) {
            var currentUser = Utils.getCurrentUser();
            if (currentUser != null && !currentUser.getId().equals(id)) {
                userService.delete(id);
                return getReferrerRedirect("/users");
            } else {
                throw new Exception("Lietotājs ar ID=" + id + " tiek izmantots!");
            }
        } else {
            throw new EntityNotFoundException("Lietotājs ar ID=" + id + " neeksistē!");
        }
    }
}
