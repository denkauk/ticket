package bi.lv.pv.controller;

import bi.lv.pv.model.priceMatrix.PriceMatrix;
import bi.lv.pv.service.LineService;
import bi.lv.pv.service.PriceMatrixService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

@Controller
@RequestMapping("/price_matrix")
public class PriceMatrixController extends BaseController {

    @Autowired
    private PriceMatrixService priceMatrixService;

    @Autowired
    private LineService lineService;

    @InitBinder
    protected void initBinder(WebDataBinder binder){
        binder.setAutoGrowCollectionLimit(1024);
    }

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("priceMatrixList", priceMatrixService.list(search, pageable));
        model.setViewName("price_matrix/list");
        return model;
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var priceMatrix = priceMatrixService.get(id);
        modelAndView.addObject("priceMatrix", priceMatrix);
        modelAndView.addObject("allLines", lineService.findAll());
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("price_matrix/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid PriceMatrix priceMatrix, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("priceMatrix", priceMatrix);
            model.addObject("allLines", lineService.findAll());
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("price_matrix/form");
            return model;
        }

        priceMatrixService.update(priceMatrix.getId(), priceMatrix);
        model.setViewName(getFormRedirect("/price_matrix/" + priceMatrix.getId() + "/edit"));

        return model;
    }
}
