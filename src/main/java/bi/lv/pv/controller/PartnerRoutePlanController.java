package bi.lv.pv.controller;

import bi.lv.pv.model.partnerRoutePlan.PartnerRoutePlan;
import bi.lv.pv.model.partnerRoutePlan.PartnerRoutePlanStation;
import bi.lv.pv.service.DistributionStationService;
import bi.lv.pv.service.PartnerRoutePlanService;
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

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/partner_route_plans")
public class PartnerRoutePlanController extends BaseController {

    @Autowired
    private PartnerRoutePlanService partnerRoutePlanService;

    @Autowired
    private DistributionStationService distributionStationService;

    @Autowired
    private PartnerRouteService partnerRouteService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("routePlans", partnerRoutePlanService.list(search, pageable));
        model.addObject("allStations", distributionStationService.findAll());
        model.setViewName("partner_route_plans/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        partnerRoutePlanService.delete(id);
        return getReferrerRedirect("/partner_route_plans");
    }

    @PostMapping("cancel")
    public String cancelChecked(List<Long> ids) {
        partnerRoutePlanService.cancelChecked(ids);
        return getReferrerRedirect("/partner_route_plans");
    }

    @PostMapping("{id}/cancel")
    public String cancel(@PathVariable Long id, @RequestParam String reason) {
        partnerRoutePlanService.cancel(id, reason);
        return getReferrerRedirect("/partner_route_plans");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var routePlan = partnerRoutePlanService.get(id);
        modelAndView.addObject("routePlan", routePlan);
        modelAndView.addObject("routePlanStations", routePlan.getStations().stream().map(PartnerRoutePlanStation::getStation).toList());
        modelAndView.addObject("allStations", distributionStationService.findAll());
        modelAndView.addObject("routes", partnerRouteService.findAllByRoutePlanId(routePlan.getId()).size());
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("partner_route_plans/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid PartnerRoutePlan routePlan, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("routePlan", routePlan);
            model.addObject("routePlanStations", routePlan.getStations().stream().map(PartnerRoutePlanStation::getStation).toList());
            model.addObject("allStations", distributionStationService.findAll());
            model.addObject("routes", partnerRouteService.findAllByRoutePlanId(routePlan.getId()).size());
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("partner_route_plans/form");
            return model;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        routePlan.getStations().removeIf(routePlanStation -> routePlanStation.getPartnerRoutePlan() == null && routePlanStation.getStation() == null);

        var allowToSave = partnerRoutePlanService.allowToSave(routePlan);
        if (allowToSave) {
            routePlan.setTimeFrom(routePlan.getStations().stream()
                    .filter(routePlanStation -> routePlanStation.getSeq() == 0).findFirst()
                    .map(PartnerRoutePlanStation::getTimeFrom).orElse(null));
            partnerRoutePlanService.update(routePlan.getId(), routePlan);
            model.setViewName(getFormRedirect("/partner_route_plans"));
            return model;
        }

        setFormAttributes(model, FormType.EDIT);
        model.addObject("routePlan", routePlan);
        model.addObject("routePlanStations", routePlan.getStations().stream().map(PartnerRoutePlanStation::getStation).toList());
        model.addObject("allStations", distributionStationService.findAll());
        model.addObject("routes", partnerRouteService.findAllByRoutePlanId(routePlan.getId()).size());
        model.addObject("allowToSave", Map.of("status", false, "reason", "Pārklājas datumu periods/nedēļas dienas!"));
        model.setViewName("partner_route_plans/form");
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(@RequestParam(required = false) Long copyId, ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);

        final PartnerRoutePlan newRoutePlan;
        if (copyId != null) {
            newRoutePlan = partnerRoutePlanService.generateCopyById(copyId);
        } else {
            newRoutePlan = new PartnerRoutePlan();
            var allStations = distributionStationService.findAll();
            newRoutePlan.setStationFrom(Iterables.getFirst(allStations, null));
            newRoutePlan.setStationTo(Iterables.getLast(allStations, null));

            var index = 0;
            for (var station : allStations) {
                newRoutePlan.getStations().add(new PartnerRoutePlanStation(station, newRoutePlan, index++));
            }
        }

        modelAndView.addObject("routePlan", newRoutePlan);
        modelAndView.addObject("routePlanStations", newRoutePlan.getStations().stream().map(PartnerRoutePlanStation::getStation).toList());
        modelAndView.addObject("allStations", distributionStationService.findAll());
        modelAndView.setViewName("partner_route_plans/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid PartnerRoutePlan routePlan, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.addObject("routePlanStations", routePlan.getStations().stream().map(PartnerRoutePlanStation::getStation).toList());
            modelAndView.addObject("allStations", distributionStationService.findAll());
            modelAndView.setViewName("partner_route_plans/form");
            return modelAndView;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        routePlan.getStations().removeIf(routePlanStation -> routePlanStation.getPartnerRoutePlan() == null && routePlanStation.getStation() == null);

        // for the auto save childs
        routePlan.getStations().forEach(routePlanStation -> routePlanStation.setPartnerRoutePlan(routePlan));

        var allowToSave = partnerRoutePlanService.allowToSave(routePlan);
        if (allowToSave) {
            routePlan.setTimeFrom(routePlan.getStations().stream()
                    .filter(routePlanStation -> routePlanStation.getSeq() == 0).findFirst()
                    .map(PartnerRoutePlanStation::getTimeFrom).orElse(null));
            partnerRoutePlanService.save(routePlan);
            modelAndView.setViewName(getFormRedirect("/partner_route_plans"));
            return modelAndView;
        }

        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("routePlanStations", routePlan.getStations().stream().map(PartnerRoutePlanStation::getStation).toList());
        modelAndView.addObject("allStations", distributionStationService.findAll());
        modelAndView.addObject("allowToSave", Map.of("status", false, "reason", "Pārklājas datumu periods/nedēļas dienas!"));
        modelAndView.setViewName("partner_route_plans/form");
        return modelAndView;
    }
}
