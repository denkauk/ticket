package bi.lv.pv.controller;

import bi.lv.pv.model.ticketRegulation.TicketRegulation;
import bi.lv.pv.service.TicketRegulationService;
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
@RequestMapping("/ticket_regulations")
public class TicketRegulationController extends BaseController {

    @Autowired
    private TicketRegulationService ticketRegulationService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("ticketRegulations", ticketRegulationService.list(search, pageable));
        model.setViewName("ticket_regulations/list");
        return model;
    }

    @PostMapping("{id}/delete")
    public String delete(@PathVariable Long id) {
        ticketRegulationService.delete(id);
        return getReferrerRedirect("/ticket_regulations");
    }

    @GetMapping("{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var ticketRegulation = ticketRegulationService.get(id);
        modelAndView.addObject("ticketRegulation", ticketRegulation);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("ticket_regulations/form");
        return modelAndView;
    }

    @PostMapping("{id}/edit")
    public ModelAndView editPost(@Valid TicketRegulation ticketRegulation, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("ticketRegulation", ticketRegulation);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("ticket_regulations/form");
            return model;
        }

        ticketRegulationService.update(ticketRegulation.getId(), ticketRegulation);
        model.setViewName(getFormRedirect("/ticket_regulations"));

        return model;
    }

    @GetMapping("new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        modelAndView.addObject("ticketRegulation", new TicketRegulation());
        modelAndView.setViewName("ticket_regulations/form");
        return modelAndView;
    }

    @PostMapping("new")
    public ModelAndView newPost(@Valid TicketRegulation ticketRegulation, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("ticket_regulations/form");
            return modelAndView;
        }

        ticketRegulationService.save(ticketRegulation);
        modelAndView.setViewName(getFormRedirect("/ticket_regulations"));
        return modelAndView;
    }
}
