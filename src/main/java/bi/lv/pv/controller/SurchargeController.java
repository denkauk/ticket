package bi.lv.pv.controller;

import bi.lv.pv.model.Surcharge;
import bi.lv.pv.service.SurchargeService;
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
@RequestMapping("/surcharges")
public class SurchargeController extends BaseController {

    @Autowired
    private SurchargeService surchargeService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("surcharges", surchargeService.list(pageable));
        model.setViewName("surcharges/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        surchargeService.delete(id);
        return getReferrerRedirect("/surcharges");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var surcharge = surchargeService.get(id);
        modelAndView.addObject("surcharge", surcharge);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("surcharges/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid Surcharge surcharge, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("surcharge", surcharge);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("surcharges/form");
            return model;
        }

        surchargeService.update(surcharge.getId(), surcharge);
        model.setViewName(getFormRedirect("/surcharges"));

        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("surcharge", new Surcharge());
        modelAndView.setViewName("surcharges/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid Surcharge surcharge, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("surcharges/form");
            return modelAndView;
        }

        surchargeService.save(surcharge);
        modelAndView.setViewName(getFormRedirect("/surcharges"));
        return modelAndView;
    }
}
