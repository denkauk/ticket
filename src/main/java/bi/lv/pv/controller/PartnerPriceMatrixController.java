package bi.lv.pv.controller;

import bi.lv.pv.model.partnerPriceMatrix.PartnerPriceMatrix;
import bi.lv.pv.service.PartnerPriceMatrixService;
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
@RequestMapping("/partner_price_matrix")
public class PartnerPriceMatrixController extends BaseController {

    @Autowired
    private PartnerPriceMatrixService partnerPriceMatrixService;

    @InitBinder
    protected void initBinder(WebDataBinder binder){
        binder.setAutoGrowCollectionLimit(1024);
    }

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("partnerPriceMatrixList", partnerPriceMatrixService.list(search, pageable));
        model.setViewName("partner_price_matrix/list");
        return model;
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var matrix = partnerPriceMatrixService.getPriceMatrix(id);
        modelAndView.addObject("partnerPriceMatrix", partnerPriceMatrixService.get(id));
        modelAndView.addObject("firstStation", matrix.getStations().get(0));
        modelAndView.addObject("lastStation", matrix.getStations().get(matrix.getStations().size() - 1));
        modelAndView.addObject("matrix", matrix);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("partner_price_matrix/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid PartnerPriceMatrix priceMatrix, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            var matrix = partnerPriceMatrixService.getPriceMatrix(priceMatrix.getId());
            model.addObject("partnerPriceMatrix", priceMatrix);
            model.addObject("firstStation", matrix.getStations().get(0));
            model.addObject("lastStation", matrix.getStations().get(matrix.getStations().size() - 1));
            model.addObject("matrix", matrix);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("partner_price_matrix/form");
            return model;
        }

        partnerPriceMatrixService.update(priceMatrix.getId(), priceMatrix);
        model.setViewName(getFormRedirect("/partner_price_matrix/" + priceMatrix.getId() + "/edit"));

        return model;
    }
}
