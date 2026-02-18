package bi.lv.pv.controller;

import bi.lv.pv.model.platform.Platform;
import bi.lv.pv.service.PlatformService;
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
@RequestMapping("/platforms")
public class PlatformController extends BaseController {

    @Autowired
    private PlatformService platformService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "createdDateTime", direction = Sort.Direction.DESC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("platforms", platformService.list(search, pageable));
        model.setViewName("platforms/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        platformService.delete(id);
        return getReferrerRedirect("/platforms");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var platform = platformService.get(id);
        modelAndView.addObject("platform", platform);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("platforms/form");

        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid Platform platform, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(model, FormType.EDIT);
            model.addObject("platform", platform);
            model.setViewName("platforms/form");
            return model;
        }

        platformService.update(platform.getId(), platform);
        model.setViewName(getFormRedirect("/platforms"));
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("platform", new Platform());
        modelAndView.setViewName("platforms/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid Platform platform, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.addObject("platform", platform);
            modelAndView.setViewName("platforms/form");
            return modelAndView;
        }

        platformService.save(platform);
        modelAndView.setViewName(getFormRedirect("/platforms"));
        return modelAndView;
    }
}
