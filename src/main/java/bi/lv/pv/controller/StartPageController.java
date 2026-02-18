package bi.lv.pv.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.ModelAndView;

@Controller("/")
public class StartPageController {

    @GetMapping
    public ModelAndView getStartPage(ModelAndView model){
        model.setViewName("users/list");
        return model;
    }
}
