package bi.lv.pv.controller;

import bi.lv.pv.model.discount.Discount;
import bi.lv.pv.service.DiscountService;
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
@RequestMapping("/discounts")
public class DiscountController extends BaseController {

    @Autowired
    private DiscountService discountService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("discounts", discountService.list(pageable));
        model.setViewName("discounts/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        discountService.delete(id);
        return getReferrerRedirect("/discounts");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var discount = discountService.get(id);
        modelAndView.addObject("discount", discount);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("discounts/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid Discount discount, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("discount", discount);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("discounts/form");
            return model;
        }

        discountService.update(discount.getId(), discount);
        model.setViewName(getFormRedirect("/discounts"));

        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("discount", new Discount());
        modelAndView.setViewName("discounts/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid Discount discount, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("discounts/form");
            return modelAndView;
        }

        discountService.save(discount);
        modelAndView.setViewName(getFormRedirect("/discounts"));
        return modelAndView;
    }
}
