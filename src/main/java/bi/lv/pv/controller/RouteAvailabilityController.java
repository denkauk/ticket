package bi.lv.pv.controller;

import bi.lv.pv.model.routeAvailability.RouteAvailability;
import bi.lv.pv.service.RouteAvailabilityService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

@Controller
@RequestMapping("/route_availabilities")
public class RouteAvailabilityController extends BaseController {

    private static final Logger LOGGER = LoggerFactory.getLogger(RouteAvailabilityController.class);

    @Autowired
    private RouteAvailabilityService routeAvailabilityService;

    @Autowired
    CacheManager cacheManager;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "createdDateTime", direction = Sort.Direction.DESC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("routeAvailabilities", routeAvailabilityService.list(search, pageable));
        model.setViewName("route_availabilities/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        routeAvailabilityService.delete(id);
        LOGGER.debug("Manually emptying RouteAvailability cache...");
        cacheManager.getCache("routeAvailability").clear();
        return getReferrerRedirect("/route_availabilities");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var routeAvailability = routeAvailabilityService.get(id);
        modelAndView.addObject("routeAvailability", routeAvailability);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("route_availabilities/form");

        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid RouteAvailability routeAvailability, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(model, FormType.EDIT);
            model.addObject("routeAvailability", routeAvailability);
            model.setViewName("route_availabilities/form");
            return model;
        }

        routeAvailabilityService.update(routeAvailability.getId(), routeAvailability);
        LOGGER.debug("Manually emptying RouteAvailability cache...");
        cacheManager.getCache("routeAvailability").clear();
        model.setViewName(getFormRedirect("/route_availabilities"));
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("routeAvailability", new RouteAvailability());
        modelAndView.setViewName("route_availabilities/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid RouteAvailability routeAvailability, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.addObject("routeAvailability", routeAvailability);
            modelAndView.setViewName("route_availabilities/form");
            return modelAndView;
        }

        routeAvailabilityService.save(routeAvailability);
        LOGGER.debug("Manually emptying RouteAvailability cache...");
        cacheManager.getCache("routeAvailability").clear();
        modelAndView.setViewName(getFormRedirect("/route_availabilities"));
        return modelAndView;
    }
}
