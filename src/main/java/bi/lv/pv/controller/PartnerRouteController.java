package bi.lv.pv.controller;

import bi.lv.pv.model.partnerRoute.PartnerRoute;
import bi.lv.pv.model.partnerRoute.PartnerRouteStation;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.service.DistributionStationService;
import bi.lv.pv.service.PartnerRouteService;
import com.google.common.collect.Iterables;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/partner_routes")
public class PartnerRouteController extends BaseController{

    @Autowired
    private PartnerRouteService partnerRouteService;

    @Autowired
    private DistributionStationService distributionStationService;

    @GetMapping
    public ModelAndView list(ModelAndView model,
                             @SortDefault.SortDefaults({
                                     @SortDefault(sort = "routeStatus", direction = Sort.Direction.DESC),
                                     @SortDefault(sort = "routeDate", direction = Sort.Direction.ASC),
                                     @SortDefault(sort = "routeTime", direction = Sort.Direction.ASC)
                             }) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("routes", partnerRouteService.list(search, pageable));
        model.addObject("allStations", distributionStationService.findAll());
        model.setViewName("partner_routes/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        partnerRouteService.delete(id);
        return getReferrerRedirect("/partner_routes");
    }

    @PostMapping("cancel")
    public String cancelChecked(List<Long> ids) {
        partnerRouteService.cancelChecked(ids);
        return getReferrerRedirect("/partner_routes");
    }

    @PostMapping("{id}/cancel")
    public String cancel(@PathVariable Long id, @RequestParam String reason) {
        partnerRouteService.cancel(id, reason);
        return getReferrerRedirect("/partner_routes");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var route = partnerRouteService.get(id);
        modelAndView.addObject("route", route);
        modelAndView.addObject("routeStations", route.getStations().stream().map(PartnerRouteStation::getStation).toList());
        modelAndView.addObject("allStations", distributionStationService.findAll());
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("partner_routes/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid PartnerRoute route, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("route", route);
            model.addObject("routeStations", route.getStations().stream().map(PartnerRouteStation::getStation).toList());
            model.addObject("allStations", distributionStationService.findAll());
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("partner_routes/form");
            return model;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        route.getStations().removeIf(routeStation -> routeStation.getPartnerRoute() == null && routeStation.getStation() == null);

        var allowToSave = partnerRouteService.allowToSave(route);
        if (allowToSave) {
            partnerRouteService.update(route.getId(), route);
            model.setViewName(getFormRedirect("/partner_routes"));
            return model;
        }

        setFormAttributes(model, FormType.EDIT);
        model.addObject("route", route);
        model.addObject("routeStations", route.getStations().stream().map(PartnerRouteStation::getStation).toList());
        model.addObject("allStations", distributionStationService.findAll());
        model.addObject("allowToSave", Map.of("status", false, "reason", "Vienā datumā var būt tikai viens vilciens!"));
        model.setViewName("partner_routes/form");
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(@RequestParam(required = false) Long copyId, ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);

        final PartnerRoute newRoute;
        if (copyId != null) {
            newRoute = partnerRouteService.generateCopyById(copyId);
        } else {
            newRoute = new PartnerRoute();
            var allStations = distributionStationService.findAll();
            newRoute.setStationFrom(Iterables.getFirst(allStations, null));
            newRoute.setStationTo(Iterables.getLast(allStations, null));

            var index = 0;
            for (var station : allStations) {
                newRoute.getStations().add(new PartnerRouteStation(station, newRoute, index++));
            }
        }

        modelAndView.addObject("route", newRoute);
        modelAndView.addObject("routeStations", new ArrayList<Station>());
        modelAndView.addObject("allStations", distributionStationService.findAll());
        modelAndView.setViewName("partner_routes/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid PartnerRoute route, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.addObject("routeStations", route.getStations().stream().map(PartnerRouteStation::getStation).toList());
            modelAndView.addObject("allStations", distributionStationService.findAll());
            modelAndView.setViewName("partner_routes/form");
            return modelAndView;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        route.getStations().removeIf(routeStation -> routeStation.getPartnerRoute() == null && routeStation.getStation() == null);

        // for the auto save childs
        route.getStations().forEach(routeStation -> routeStation.setPartnerRoute(route));

        var allowToSave = partnerRouteService.allowToSave(route);
        if (allowToSave) {
            partnerRouteService.save(route);
            modelAndView.setViewName(getFormRedirect("/partner_routes"));
            return modelAndView;
        }

        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("routeStations", route.getStations().stream().map(PartnerRouteStation::getStation).toList());
        modelAndView.addObject("allStations", distributionStationService.findAll());
        modelAndView.addObject("allowToSave", Map.of("status", false, "reason", "Vienā datumā var būt tikai viens vilciens!"));
        modelAndView.setViewName("partner_routes/form");
        return modelAndView;
    }
}
