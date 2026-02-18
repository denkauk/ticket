package bi.lv.pv.controller;

import bi.lv.pv.model.Cashier;
import bi.lv.pv.service.CashierService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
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

@Controller
@RequestMapping("/cashiers")
public class CashierController extends BaseController {

    @Autowired
    private CashierService cashierService;

    @InitBinder("cashier")
    protected void initBinder(WebDataBinder binder){
        binder.addValidators(new Validator() {
            @Override
            public boolean supports(Class<?> clazz) {
                return Cashier.class.isAssignableFrom(clazz);
            }

            @Override
            public void validate(Object target, Errors errors) {
                var cashier = (Cashier) target;

                cashierService.findByNumber(cashier.getNumber())
                        .ifPresent(e -> {
                            if (!e.getId().equals(cashier.getId())) {
                                errors.rejectValue("number", "cashiers.new.form.numberAlreadyExists");
                            }
                        });
            }
        });
    }

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("cashiers", cashierService.list(search, pageable));
        model.setViewName("cashiers/list");
        return model;
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        if (id != 0) {
            var cashier = cashierService.get(id);
            modelAndView.addObject("cashier", cashier);
            setFormAttributes(modelAndView, FormType.EDIT);
            modelAndView.setViewName("cashiers/form");
            return modelAndView;
        } else {
            throw new EntityNotFoundException("Kasieris ar ID=" + id + " neeksistē!");
        }
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid Cashier cashier, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("cashier", cashier);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("cashiers/form");
            return model;
        }

        cashierService.update(cashier.getId(), cashier);
        model.setViewName(getFormRedirect("/cashiers"));
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("cashier", new Cashier());
        modelAndView.setViewName("cashiers/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid Cashier cashier, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("cashiers/form");
            return modelAndView;
        }

        cashierService.add(cashier);
        modelAndView.setViewName(getFormRedirect("/cashiers"));
        return modelAndView;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) throws Exception {
        if (id != 0) {
            cashierService.delete(id);
            return getReferrerRedirect("/cashiers");
        } else {
            throw new EntityNotFoundException("Kasieris ar ID=" + id + " neeksistē!");
        }
    }
}
