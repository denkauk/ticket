package bi.lv.pv.controller;

import bi.lv.pv.model.discount.SpecialDiscount;
import bi.lv.pv.service.SpecialDiscountService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

@Controller
@RequestMapping("/special_discounts")
public class SpecialDiscountController extends BaseController {

    @Autowired
    private SpecialDiscountService specialDiscountService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("specialDiscounts", specialDiscountService.list(pageable));
        model.setViewName("special_discounts/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        specialDiscountService.delete(id);
        return getReferrerRedirect("/special_discounts");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var specialDiscount = specialDiscountService.get(id);
        modelAndView.addObject("specialDiscount", specialDiscount);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("special_discounts/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid SpecialDiscount specialDiscount, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("specialDiscount", specialDiscount);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("special_discounts/form");
            return model;
        }

        specialDiscountService.update(specialDiscount.getId(), specialDiscount);
        model.setViewName(getFormRedirect("/special_discounts"));

        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("specialDiscount", new SpecialDiscount());
        modelAndView.setViewName("special_discounts/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid SpecialDiscount specialDiscount, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("special_discounts/form");
            return modelAndView;
        }

        specialDiscountService.save(specialDiscount);
        modelAndView.setViewName(getFormRedirect("/special_discounts"));
        return modelAndView;
    }
}
