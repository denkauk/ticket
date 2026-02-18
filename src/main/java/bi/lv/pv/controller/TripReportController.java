package bi.lv.pv.controller;

import bi.lv.pv.service.TicketTypeService;
import bi.lv.pv.service.TripService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

@Controller
@RequestMapping("/trip_report")
public class TripReportController extends BaseController {

    @Autowired
    private TripService tripService;

    @Autowired
    private TicketTypeService ticketTypeService;

    @GetMapping
    public ModelAndView list(ModelAndView model, @SortDefault.SortDefaults({@SortDefault(sort = "id", direction = Sort.Direction.ASC)}) final Pageable pageable,
                             @RequestParam Map<String, String> search) {
        processSortAndSearch(pageable, search, model);
        model.addObject("trips", tripService.list(search, pageable));
        model.addObject("ticketTypes", ticketTypeService.findAllActive());
        model.setViewName("trip_report/list");
        return model;
    }
}
