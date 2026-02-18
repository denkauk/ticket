package bi.lv.pv.controller;

import bi.lv.pv.model.SecondPriceConstant;
import bi.lv.pv.service.SecondPriceConstantService;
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
@RequestMapping("/second_price_constant")
public class SecondPriceConstantController extends BaseController {

    @Autowired
    private SecondPriceConstantService secondPriceConstantService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("secondPriceConstant", secondPriceConstantService.list(pageable));
        model.setViewName("second_price_constant/list");
        return model;
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var secondPriceConstant = secondPriceConstantService.get(id);
        modelAndView.addObject("secondPriceConstant", secondPriceConstant);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("second_price_constant/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid SecondPriceConstant secondPriceConstant, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("secondPriceConstant", secondPriceConstant);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("second_price_constant/form");
            return model;
        }

        secondPriceConstantService.update(secondPriceConstant.getId(), secondPriceConstant);
        model.setViewName(getFormRedirect("/second_price_constant"));

        return model;
    }
}
