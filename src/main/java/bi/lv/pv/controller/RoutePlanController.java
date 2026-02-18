package bi.lv.pv.controller;

import bi.lv.pv.model.discount.Discount;
import bi.lv.pv.model.Surcharge;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.line.LineStations;
import bi.lv.pv.model.routePlan.RoutePlan;
import bi.lv.pv.model.routePlan.RoutePlanStation;
import bi.lv.pv.model.train.Train;
import bi.lv.pv.service.*;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/route_plans")
public class RoutePlanController extends BaseController {

    @Autowired
    private RoutePlanService routePlanService;

    @Autowired
    private StationService stationService;

    @Autowired
    private TrainService trainService;

    @Autowired
    private LineService lineService;

    @Autowired
    private DiscountService discountService;

    @Autowired
    private SurchargeService surchargeService;

    @Autowired
    private RouteService routeService;

    @Autowired
    private TicketRegulationService ticketRegulationService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("routePlans", routePlanService.list(search, pageable));
        model.addObject("allStations", stationService.findAll());
        model.setViewName("route_plans/list");
        return model;
    }

    @ModelAttribute("allTrains")
    public Iterable<Train> getAllTrains() {
        return trainService.findAll();
    }

    @ModelAttribute("allLines")
    public Iterable<Line> getAllLines() {
        return lineService.findAll();
    }

    @ModelAttribute("allDiscounts")
    public Iterable<Discount> getAllDiscounts() {
        return discountService.findAll();
    }

    @ModelAttribute("allSurcharges")
    public Iterable<Surcharge> getAllSurcharges(){
        return surchargeService.findAll();
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        routePlanService.delete(id);
        return getReferrerRedirect("/route_plans");
    }

    @PostMapping("cancel")
    public String cancelChecked(List<Long> ids) {
        routePlanService.cancelChecked(ids);
        return getReferrerRedirect("/route_plans");
    }

    @PostMapping("{id}/cancel")
    public String cancel(@PathVariable Long id, @RequestParam String reason) {
        routePlanService.cancel(id, reason);
        return getReferrerRedirect("/route_plans");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var routePlan = routePlanService.get(id);
        modelAndView.addObject("routePlan", routePlan);
        modelAndView.addObject("routePlanStations", routePlan.getStations().stream().map(RoutePlanStation::getStation).toList());
        modelAndView.addObject("allStations", stationService.findAllInLine(routePlan.getLine().getId()));
        modelAndView.addObject("routes", routeService.findAllByRoutePlanId(routePlan.getId()).size());
        modelAndView.addObject("ticketRegulations", ticketRegulationService.findAll());
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("route_plans/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid RoutePlan routePlan, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("routePlan", routePlan);
            model.addObject("routePlanStations", routePlan.getStations().stream().map(RoutePlanStation::getStation).toList());
            model.addObject("allStations", stationService.findAllInLine(routePlan.getLine().getId()));
            model.addObject("routes", routeService.findAllByRoutePlanId(routePlan.getId()).size());
            model.addObject("ticketRegulations", ticketRegulationService.findAll());
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("route_plans/form");
            return model;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        routePlan.getStations().removeIf(station -> station.getRoutePlan() == null && station.getStation() == null);
        routePlan.getReplacements().removeIf(replacement -> replacement.getRoutePlan() == null && (replacement.getFromStation() == null || replacement.getToStation() == null));
        routePlan.getDiscounts().removeIf(discount -> discount.getRoutePlan() == null && discount.getDiscount() == null);
        routePlan.getSurcharges().removeIf(surcharge -> surcharge.getRoutePlan() == null && surcharge.getSurcharge() == null);

        var allowToSave = routePlanService.allowToSave(routePlan);
        if (allowToSave) {
            routePlan.setTimeFrom(routePlan.getStations().stream()
                    .filter(routePlanStation -> routePlanStation.getSeq() == 0).findFirst()
                    .map(RoutePlanStation::getTimeFrom).orElse(null));
            routePlanService.update(routePlan.getId(), routePlan);
            model.setViewName(getFormRedirect("/route_plans"));
            return model;
        }

        setFormAttributes(model, FormType.EDIT);
        model.addObject("routePlan", routePlan);
        model.addObject("routePlanStations", routePlan.getStations().stream().map(RoutePlanStation::getStation).toList());
        model.addObject("allStations", stationService.findAllInLine(routePlan.getLine().getId()));
        model.addObject("routes", routeService.findAllByRoutePlanId(routePlan.getId()).size());
        model.addObject("ticketRegulations", ticketRegulationService.findAll());
        model.addObject("allowToSave", Map.of("status", false, "reason", "Pārklājas datumu periods/nedēļas dienas!"));
        model.setViewName("route_plans/form");
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(@RequestParam(required = false) Long copyId, ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);

        final RoutePlan newRoutePlan;
        if (copyId != null) {
            newRoutePlan = routePlanService.generateCopyById(copyId);
        } else {
            newRoutePlan = new RoutePlan();
            final Line defaultLine = lineService.findAll().iterator().next();
            newRoutePlan.setLine(defaultLine);
            Optional<LineStations> firstStation = defaultLine.getLineStations().stream().min(Comparator.comparing(LineStations::getSeq));
            Optional<LineStations> lastStation = defaultLine.getLineStations().stream().max(Comparator.comparing(LineStations::getSeq));
            newRoutePlan.setStationFrom(firstStation.map(LineStations::getStation).orElse(null));
            newRoutePlan.setStationTo(lastStation.map(LineStations::getStation).orElse(null));
            defaultLine.getLineStations().forEach(lineStations -> {
                newRoutePlan.getStations().add(new RoutePlanStation(lineStations.getStation(), newRoutePlan, lineStations.getSeq()));
            });
        }

        modelAndView.addObject("routePlan", newRoutePlan);
        modelAndView.addObject("routePlanStations", newRoutePlan.getStations().stream().map(RoutePlanStation::getStation).toList());
        modelAndView.addObject("allStations", stationService.findAllInLine(newRoutePlan.getLine().getId()));
        modelAndView.addObject("ticketRegulations", ticketRegulationService.findAll());
        modelAndView.setViewName("route_plans/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid RoutePlan routePlan, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.addObject("routePlanStations", routePlan.getStations().stream().map(RoutePlanStation::getStation).toList());
            modelAndView.addObject("allStations", stationService.findAllInLine(routePlan.getLine().getId()));
            modelAndView.addObject("ticketRegulations", ticketRegulationService.findAll());
            modelAndView.setViewName("route_plans/form");
            return modelAndView;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        routePlan.getStations().removeIf(station -> station.getRoutePlan() == null && station.getStation() == null);
        routePlan.getReplacements().removeIf(replacement -> replacement.getRoutePlan() == null && (replacement.getFromStation() == null || replacement.getToStation() == null));
        routePlan.getDiscounts().removeIf(discount -> discount.getRoutePlan() == null && discount.getDiscount() == null);
        routePlan.getSurcharges().removeIf(surcharge -> surcharge.getRoutePlan() == null && surcharge.getSurcharge() == null);

        // for the auto save childs
        routePlan.getStations().forEach(station -> station.setRoutePlan(routePlan));
        routePlan.getReplacements().forEach(replacement -> replacement.setRoutePlan(routePlan));
        routePlan.getDiscounts().forEach(discount -> discount.setRoutePlan(routePlan));
        routePlan.getSurcharges().forEach(surcharge -> surcharge.setRoutePlan(routePlan));

        var allowToSave = routePlanService.allowToSave(routePlan);
        if (allowToSave) {
            routePlan.setTimeFrom(routePlan.getStations().stream()
                    .filter(routePlanStation -> routePlanStation.getSeq() == 0).findFirst()
                    .map(RoutePlanStation::getTimeFrom).orElse(null));
            routePlanService.save(routePlan);
            modelAndView.setViewName(getFormRedirect("/route_plans"));
            return modelAndView;
        }

        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("routePlanStations", routePlan.getStations().stream().map(RoutePlanStation::getStation).toList());
        modelAndView.addObject("allStations", stationService.findAllInLine(routePlan.getLine().getId()));
        modelAndView.addObject("ticketRegulations", ticketRegulationService.findAll());
        modelAndView.addObject("allowToSave", Map.of("status", false, "reason", "Pārklājas datumu periods/nedēļas dienas!"));
        modelAndView.setViewName("route_plans/form");
        return modelAndView;
    }
}
