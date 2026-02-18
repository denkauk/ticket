package bi.lv.pv.controller;

import bi.lv.pv.model.publicHolidays.PublicHolidays;
import bi.lv.pv.service.PublicHolidaysService;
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
@RequestMapping("/public_holidays")
public class PublicHolidaysController extends BaseController {
    
    @Autowired
    private PublicHolidaysService publicHolidayService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("publicHolidays", publicHolidayService.list(search, pageable));
        model.setViewName("public_holidays/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        publicHolidayService.delete(id);
        return getReferrerRedirect("/public_holidays");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var publicHoliday = publicHolidayService.get(id);
        modelAndView.addObject("publicHoliday", publicHoliday);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("public_holidays/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid PublicHolidays publicHoliday, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("publicHoliday", publicHoliday);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("public_holidays/form");
            return model;
        }

        publicHolidayService.update(publicHoliday.getId(), publicHoliday);
        model.setViewName(getFormRedirect("/public_holidays"));

        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("publicHoliday", new PublicHolidays());
        modelAndView.setViewName("public_holidays/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid PublicHolidays publicHoliday, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("public_holidays/form");
            return modelAndView;
        }

        publicHolidayService.save(publicHoliday);
        modelAndView.setViewName(getFormRedirect("/public_holidays"));
        return modelAndView;
    }
}
