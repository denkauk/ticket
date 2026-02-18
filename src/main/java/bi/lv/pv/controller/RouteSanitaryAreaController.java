package bi.lv.pv.controller;

import bi.lv.pv.model.routeSanitaryArea.RouteSanitaryArea;
import bi.lv.pv.service.RouteSanitaryAreaService;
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
@RequestMapping("/route_sanitary_areas")
public class RouteSanitaryAreaController extends BaseController {

    @Autowired
    private RouteSanitaryAreaService routeSanitaryAreaService;

    @Autowired
    private StationService stationService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "createdDateTime", direction = Sort.Direction.DESC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("routeSanitaryAreas", routeSanitaryAreaService.list(search, pageable));
        model.setViewName("route_sanitary_areas/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        routeSanitaryAreaService.delete(id);
        return getReferrerRedirect("/route_sanitary_areas");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var routeSanitaryArea = routeSanitaryAreaService.get(id);
        modelAndView.addObject("routeSanitaryArea", routeSanitaryArea);
        modelAndView.addObject("allStations", stationService.findAll());
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("route_sanitary_areas/form");

        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid RouteSanitaryArea routeSanitaryArea, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(model, FormType.EDIT);
            model.addObject("routeSanitaryArea", routeSanitaryArea);
            model.addObject("allStations", stationService.findAll());
            model.setViewName("route_sanitary_areas/form");
            return model;
        }

        routeSanitaryAreaService.update(routeSanitaryArea.getId(), routeSanitaryArea);
        model.setViewName(getFormRedirect("/route_sanitary_areas"));
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("routeSanitaryArea", new RouteSanitaryArea());
        modelAndView.addObject("allStations", stationService.findAll());
        modelAndView.setViewName("route_sanitary_areas/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid RouteSanitaryArea routeSanitaryArea, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.addObject("routeSanitaryArea", routeSanitaryArea);
            modelAndView.addObject("allStations", stationService.findAll());
            modelAndView.setViewName("route_sanitary_areas/form");
            return modelAndView;
        }

        routeSanitaryAreaService.save(routeSanitaryArea);
        modelAndView.setViewName(getFormRedirect("/route_sanitary_areas"));
        return modelAndView;
    }
}
