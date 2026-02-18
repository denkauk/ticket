package bi.lv.pv.controller;

import bi.lv.pv.model.discount.Discount;
import bi.lv.pv.model.Surcharge;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.route.Route;
import bi.lv.pv.model.route.RouteStation;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.model.train.Train;
import bi.lv.pv.service.*;
import bi.lv.pv.service.RouteService;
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
@RequestMapping("/routes")
public class RouteController extends BaseController{

    @Autowired
    private RouteService routeService;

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
    private TicketRegulationService ticketRegulationService;

    @GetMapping
    public ModelAndView list(ModelAndView model,
                             @SortDefault.SortDefaults({
                                     @SortDefault(sort = "routeStatus", direction = Sort.Direction.DESC),
                                     @SortDefault(sort = "routeDate", direction = Sort.Direction.ASC),
                                     @SortDefault(sort = "routeTime", direction = Sort.Direction.ASC)
                             }) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("routes", routeService.list(search, pageable));
        model.setViewName("routes/list");
        return model;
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
        routeService.delete(id);
        return getReferrerRedirect("/routes");
    }

    @PostMapping("cancel")
    public String cancelChecked(List<Long> ids) {
        routeService.cancelChecked(ids);
        return getReferrerRedirect("/routes");
    }

    @PostMapping("{id}/cancel")
    public String cancel(@PathVariable Long id, @RequestParam String reason) {
        routeService.cancel(id, reason);
        return getReferrerRedirect("/routes");
    }

    @ModelAttribute("allStations")
    public Iterable<Station> getAllStations(){
        return stationService.findAll();
    }

    @ModelAttribute("allTrains")
    public Iterable<Train> getAllTrains() {
        return trainService.findAll();
    }

    @ModelAttribute("allLines")
    public Iterable<Line> getAllLines() {
        return lineService.findAll();
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var route = routeService.get(id);
        modelAndView.addObject("route", route);
        modelAndView.addObject("routeStations", route.getStations().stream().map(RouteStation::getStation).toList());
        modelAndView.addObject("ticketRegulations", ticketRegulationService.findAll());
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("routes/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid Route route, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("route", route);
            model.addObject("routeStations", route.getStations().stream().map(RouteStation::getStation).toList());
            model.addObject("ticketRegulations", ticketRegulationService.findAll());
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("routes/form");
            return model;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        route.getStations().removeIf(station -> station.getRoute() == null && station.getStation() == null);
        route.getReplacements().removeIf(replacement -> replacement.getRoute() == null && (replacement.getFromStation() == null || replacement.getToStation() == null));
        route.getDiscounts().removeIf(discount -> discount.getRoute() == null && discount.getDiscount() == null);
        route.getSurcharges().removeIf(surcharge -> surcharge.getRoute() == null && surcharge.getSurcharge() == null);

        var allowToSave = routeService.allowToSave(route);
        if (allowToSave) {
            routeService.update(route.getId(), route);
            model.setViewName(getFormRedirect("/routes"));
            return model;
        }

        setFormAttributes(model, FormType.EDIT);
        model.addObject("route", route);
        model.addObject("routeStations", route.getStations().stream().map(RouteStation::getStation).toList());
        model.addObject("ticketRegulations", ticketRegulationService.findAll());
        model.addObject("allowToSave", Map.of("status", false, "reason", "Vienā datumā var būt tikai viens vilciens!"));
        model.setViewName("routes/form");
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(@RequestParam(required = false) Long copyId, ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        final Route newRoute = copyId != null ? routeService.generateCopyById(copyId) : new Route();

        modelAndView.addObject("route", newRoute);
        modelAndView.addObject("routeStations", new ArrayList<Station>());
        modelAndView.addObject("ticketRegulations", ticketRegulationService.findAll());
        modelAndView.setViewName("routes/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid Route route, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.addObject("routeStations", route.getStations().stream().map(RouteStation::getStation).toList());
            modelAndView.addObject("ticketRegulations", ticketRegulationService.findAll());
            modelAndView.setViewName("routes/form");
            return modelAndView;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        route.getStations().removeIf(station -> station.getRoute() == null && station.getStation() == null);
        route.getReplacements().removeIf(replacement -> replacement.getRoute() == null && (replacement.getFromStation() == null || replacement.getToStation() == null));
        route.getDiscounts().removeIf(discount -> discount.getRoute() == null && discount.getDiscount() == null);
        route.getSurcharges().removeIf(surcharge -> surcharge.getRoute() == null && surcharge.getSurcharge() == null);
        route.getReplacements().removeIf(replacement -> replacement.getRoute() == null);

        // for the auto save childs
        route.getStations().forEach(station -> station.setRoute(route));
        route.getReplacements().forEach(replacement -> replacement.setRoute(route));
        route.getDiscounts().forEach(discount -> discount.setRoute(route));
        route.getSurcharges().forEach(surcharge -> surcharge.setRoute(route));
        route.getReplacements().forEach(replacement -> replacement.setRoute(route));

        var allowToSave = routeService.allowToSave(route);
        if (allowToSave) {
            routeService.save(route);
            modelAndView.setViewName(getFormRedirect("/routes"));
            return modelAndView;
        }

        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("routeStations", route.getStations().stream().map(RouteStation::getStation).toList());
        modelAndView.addObject("ticketRegulations", ticketRegulationService.findAll());
        modelAndView.addObject("allowToSave", Map.of("status", false, "reason", "Vienā datumā var būt tikai viens vilciens!"));
        modelAndView.setViewName("routes/form");
        return modelAndView;
    }
}
