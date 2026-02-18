package bi.lv.pv.controller;

import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.service.DistributionStationService;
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
@RequestMapping("/distribution_stations")
public class DistributionStationsController extends BaseController {

    @Autowired
    private DistributionStationService distributionStationService;

    @Autowired
    private StationService stationService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("stations", distributionStationService.list(search, pageable));
        model.setViewName("distribution_stations/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        distributionStationService.delete(id);
        return getReferrerRedirect("/distribution_stations");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var station = distributionStationService.get(id);
        modelAndView.addObject("station", station);
        modelAndView.addObject("viviStations", stationService.findAll());
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("distribution_stations/form");

        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid DistributionStation station, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("station", station);
            model.addObject("viviStations", stationService.findAll());
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("distribution_stations/form");

            return model;
        }

        distributionStationService.update(station.getId(), station);
        model.setViewName(getFormRedirect("/distribution_stations"));

        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("station", new DistributionStation());
        modelAndView.addObject("viviStations", stationService.findAll());
        modelAndView.setViewName("distribution_stations/form");

        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid DistributionStation station, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.addObject("viviStations", stationService.findAll());
            modelAndView.setViewName("distribution_stations/form");

            return modelAndView;
        }
        distributionStationService.save(station);
        modelAndView.setViewName(getFormRedirect("/distribution_stations"));
        return modelAndView;
    }
}
