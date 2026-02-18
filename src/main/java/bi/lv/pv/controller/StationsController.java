package bi.lv.pv.controller;

import bi.lv.pv.model.station.Station;
import bi.lv.pv.service.StationService;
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
@RequestMapping("/stations")
public class StationsController extends BaseController {

    @Autowired
    private StationService stationService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("stations", stationService.list(search, pageable));
        model.setViewName("stations/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        stationService.delete(id);
        return getReferrerRedirect("/stations");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var station = stationService.get(id);
        modelAndView.addObject("station", station);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("stations/form");

        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid Station station, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("station", station);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("stations/form");

            return model;
        }

        stationService.update(station.getId(), station);
        model.setViewName(getFormRedirect("/stations"));

        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("station", new Station());
        modelAndView.setViewName("stations/form");

        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid Station station, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("stations/form");

            return modelAndView;
        }
        stationService.save(station);
        modelAndView.setViewName(getFormRedirect("/stations"));
        return modelAndView;
    }
}
