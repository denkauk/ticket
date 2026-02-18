package bi.lv.pv.controller;

import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.line.LineStations;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.service.LineService;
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
@RequestMapping("/lines")
public class LinesController extends BaseController {

    @Autowired
    private LineService lineService;

    @Autowired
    private StationService stationService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("lines", lineService.list(search, pageable));
        model.setViewName("lines/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        lineService.delete(id);
        return getReferrerRedirect("/lines");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var line = lineService.get(id);
        modelAndView.addObject("line", line);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("lines/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid Line line, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("line", line);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("lines/form");
            return model;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        line.getLineStations().removeIf(lineStations -> lineStations.getLine() == null && lineStations.getStation() == null);

        lineService.update(line.getId(), line);
        model.setViewName(getFormRedirect("/lines"));

        return model;
    }

    @ModelAttribute("allStations")
    public Iterable<Station> getAllStations(){
        return stationService.findAll();
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        final Line newLine = new Line();
        newLine.getLineStations().add(new LineStations());

        modelAndView.addObject("line", newLine);
        modelAndView.setViewName("lines/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid Line line, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("lines/form");
            return modelAndView;
        }

        // need to clear list because thymeleaf fills missing indexes with empty objects(LineStations). This is due to the removal of an element on the form in the middle of the array
        line.getLineStations().removeIf(lineStations -> lineStations.getLine() == null && lineStations.getStation() == null);

        line.getLineStations().forEach(lineStations -> lineStations.setLine(line)); // for the auto save childs
        lineService.save(line);
        modelAndView.setViewName(getFormRedirect("/lines"));
        return modelAndView;
    }
}
