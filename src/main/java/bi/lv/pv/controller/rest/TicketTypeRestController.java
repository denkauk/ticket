package bi.lv.pv.controller.rest;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.service.ATDTicketTypeService;
import bi.lv.pv.service.TicketTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@Tag(name = "Ticket Type", description = "Biļešu tipu servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class TicketTypeRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketTypeRestController.class);

    @Autowired
    private TicketTypeService ticketTypeService;

    @Autowired
    private ATDTicketTypeService atdTicketTypeService;

    //ticket types
    @GetMapping(value = "/ticket-types")
    @Operation(
            summary = "Atgriež biļešu tipus"
    )
    public JsonViewsPublic.TicketTypeWrapper ticketTypes(HttpServletResponse response) throws IOException {
        try {
            var result = new JsonViewsPublic.TicketTypeWrapper();
            var ticketTypes = ticketTypeService.findAllActive();
            ticketTypes.forEach(ticketType -> result.getTicketTypes().add(new JsonViewsPublic.TicketTypeWrapper.TicketType(ticketType.getId().toString(), ticketType.getNameLv())));

//            var atdTicketTypes = atdTicketTypeService.findAllActive();
//            atdTicketTypes.forEach(ticketType -> result.getTicketTypes().add(new JsonViewsPublic.TicketTypeWrapper.TicketType(ticketType.getCode(), ticketType.getName())));

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
