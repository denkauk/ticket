package bi.lv.pv.controller;

import bi.lv.pv.model.platform_exception.PlatformException;
import bi.lv.pv.service.PlatformExceptionService;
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
@RequestMapping("/platform_exceptions")
public class PlatformExceptionsController extends BaseController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlatformExceptionsController.class);

    @Autowired
    private PlatformExceptionService platformExceptionService;

    @Autowired
    CacheManager cacheManager;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "createdDateTime", direction = Sort.Direction.DESC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("platformExceptions", platformExceptionService.list(search, pageable));
        model.setViewName("platform_exceptions/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        platformExceptionService.delete(id);
        LOGGER.debug("Manually emptying PlatformException cache...");
        cacheManager.getCache("platformException").clear();
        return getReferrerRedirect("/platform_exceptions");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var platformException = platformExceptionService.get(id);
        modelAndView.addObject("platformException", platformException);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("platform_exceptions/form");

        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid PlatformException platformException, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(model, FormType.EDIT);
            model.addObject("platformException", platformException);
            model.setViewName("platform_exceptions/form");
            return model;
        }

        platformExceptionService.update(platformException.getId(), platformException);
        LOGGER.debug("Manually emptying PlatformException cache...");
        cacheManager.getCache("platformException").clear();
        model.setViewName(getFormRedirect("/platform_exceptions"));
        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("platformException", new PlatformException());
        modelAndView.setViewName("platform_exceptions/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid PlatformException platformException, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.addObject("platformException", platformException);
            modelAndView.setViewName("platform_exceptions/form");
            return modelAndView;
        }

        platformExceptionService.save(platformException);
        LOGGER.debug("Manually emptying PlatformException cache...");
        cacheManager.getCache("platformException").clear();
        modelAndView.setViewName(getFormRedirect("/platform_exceptions"));
        return modelAndView;
    }
}
