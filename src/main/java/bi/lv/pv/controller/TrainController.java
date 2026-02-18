package bi.lv.pv.controller;

import bi.lv.pv.model.train.Train;
import bi.lv.pv.service.TrainService;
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
@RequestMapping("/trains")
public class TrainController extends BaseController {

    @Autowired
    private TrainService trainService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("trains", trainService.list(search, pageable));
        model.setViewName("trains/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        trainService.delete(id);
        return getReferrerRedirect("/trains");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var train = trainService.get(id);
        modelAndView.addObject("train", train);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("trains/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid Train train, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("train", train);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("trains/form");
            return model;
        }

        trainService.update(train.getId(), train);
        model.setViewName(getFormRedirect("/trains"));

        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("train", new Train());
        modelAndView.setViewName("trains/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid Train train, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("trains/form");
            return modelAndView;
        }

        trainService.save(train);
        modelAndView.setViewName(getFormRedirect("/trains"));
        return modelAndView;
    }
}
