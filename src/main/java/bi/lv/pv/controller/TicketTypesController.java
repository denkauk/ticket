package bi.lv.pv.controller;

import bi.lv.pv.model.ticketType.ATDTicketSubType;
import bi.lv.pv.model.ticketType.ATDTicketType;
import bi.lv.pv.model.ticketType.TicketSubType;
import bi.lv.pv.model.ticketType.TicketType;
import bi.lv.pv.repository.EKSTicketTypeRepository;
import bi.lv.pv.service.ATDTicketTypeService;
import bi.lv.pv.service.TicketTypeService;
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
@RequestMapping("/ticket_types")
public class TicketTypesController extends BaseController {

    @Autowired
    private TicketTypeService ticketTypeService;

    @Autowired
    private EKSTicketTypeRepository eksTicketTypeRepository;

    @Autowired
    private ATDTicketTypeService  atdTicketTypeService;


    // PV tickets

    @GetMapping("pv")
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("ticketTypes", ticketTypeService.list(search, pageable));
        model.setViewName("ticket_types/pv/list");
        return model;
    }

    @PostMapping("pv/{id}/delete")
    public String delete(@PathVariable Long id) {
        ticketTypeService.delete(id);
        return getReferrerRedirect("/ticket_types/pv");
    }

    @GetMapping("pv/{id}/edit")
    public ModelAndView editGet(ModelAndView modelAndView, @PathVariable Long id) {
        var ticket = ticketTypeService.get(id);
        modelAndView.addObject("ticketType", ticket);
        modelAndView.addObject("eksTicketTypes", eksTicketTypeRepository.findAllActive());
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("ticket_types/pv/form");

        return modelAndView;
    }

    @PostMapping("pv/{id}/edit")
    public ModelAndView editPost(@Valid TicketType ticketType, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("ticketType", ticketType);
            model.addObject("eksTicketTypes", eksTicketTypeRepository.findAllActive());
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("ticket_types/pv/form");

            return model;
        }

        ticketTypeService.update(ticketType.getId(), ticketType);
        model.setViewName(getFormRedirect("/ticket_types/pv"));

        return model;
    }

    @GetMapping("pv/new")
    public ModelAndView newGet(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        TicketType newTicketType = new TicketType();
        newTicketType.setType(TicketSubType.Standard); // for radio buttons default value

        modelAndView.addObject("ticketType", newTicketType);
        modelAndView.addObject("eksTicketTypes", eksTicketTypeRepository.findAllActive());
        modelAndView.setViewName("ticket_types/pv/form");

        return modelAndView;
    }

    @PostMapping("pv/new")
    public ModelAndView newPost(@Valid TicketType ticketType, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            modelAndView.addObject("ticketType", ticketType);
            modelAndView.addObject("eksTicketTypes", eksTicketTypeRepository.findAllActive());
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("ticket_types/pv/form");

            return modelAndView;
        }

        ticketTypeService.save(ticketType);
        modelAndView.setViewName(getFormRedirect("/ticket_types/pv"));
        return modelAndView;
    }





    // ATD tickets

    @GetMapping("atd")
    public ModelAndView listATD(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                                @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("ticketTypes", atdTicketTypeService.list(search, pageable));
        model.setViewName("ticket_types/atd/list");
        return model;
    }

    @PostMapping("atd/{id}/delete")
    public String deleteATD(@PathVariable Long id) {
        atdTicketTypeService.delete(id);
        return getReferrerRedirect("/ticket_types/atd");
    }

    @GetMapping("atd/{id}/edit")
    public ModelAndView editGetATD(ModelAndView modelAndView, @PathVariable Long id) {
        var ticket = atdTicketTypeService.get(id);
        modelAndView.addObject("ticketType", ticket);
        setFormAttributes(modelAndView, FormType.EDIT);
        modelAndView.setViewName("ticket_types/atd/form");

        return modelAndView;
    }

    @PostMapping("atd/{id}/edit")
    public ModelAndView editPostATD(@Valid ATDTicketType ticketType, BindingResult bindingResult, ModelAndView model) {
        if (bindingResult.hasErrors()) {
            model.addObject("ticketType", ticketType);
            setFormAttributes(model, FormType.EDIT);
            model.setViewName("ticket_types/atd/form");

            return model;
        }

        atdTicketTypeService.update(ticketType.getId(), ticketType);
        model.setViewName(getFormRedirect("/ticket_types/atd"));

        return model;
    }

    @GetMapping("atd/new")
    public ModelAndView newGetATD(ModelAndView modelAndView) {
        setFormAttributes(modelAndView, FormType.NEW);
        var newTicketType = new ATDTicketType();
        newTicketType.setType(ATDTicketSubType.Standard); // for radio buttons default value

        modelAndView.addObject("ticketType", newTicketType);
        modelAndView.setViewName("ticket_types/atd/form");

        return modelAndView;
    }

    @PostMapping("atd/new")
    public ModelAndView newPostATD(@Valid ATDTicketType ticketType, BindingResult bindingResult, ModelAndView modelAndView) {
        if (bindingResult.hasErrors()) {
            modelAndView.addObject("ticketType", ticketType);
            setFormAttributes(modelAndView, FormType.NEW);
            modelAndView.setViewName("ticket_types/atd/form");

            return modelAndView;
        }

        atdTicketTypeService.save(ticketType);
        modelAndView.setViewName(getFormRedirect("/ticket_types/atd"));
        return modelAndView;
    }
}
