package bi.lv.pv.controller.rest;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.service.PhysicalTicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@Tag(name = "BUKS", description = "BUKS servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class BuksRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(BuksRestController.class);

    @Autowired
    private PhysicalTicketService physicalTicketService;

    //BUKS - sends in paper tickets that need to be canceled or restored
    @PostMapping("/physical-ticket-cancellation")
    @Operation(
            summary = "Papīra biļešu atcelšana/atjaunošana"
    )
    public JsonViewsPublic.VoidPhysicalTicketAnswer cancelPhysicalTicket(@RequestBody JsonViewsPublic.VoidPhysicalTicketWrapper physicalTicketWrapper,
                                                                         HttpServletResponse response) throws IOException {
        try {
            if (physicalTicketWrapper.getTickets().isEmpty()) {
                throw new Exception("Tickets are empty");
            }

            var result = new JsonViewsPublic.VoidPhysicalTicketAnswer();
            var restored = 0;
            var canceled = 0;
            for (var ticket : physicalTicketWrapper.getTickets()) {
                var physicalTickets = physicalTicketService.findAllByCode(ticket.getTicketCode());
                if (!physicalTickets.isEmpty()) {
                    if (ticket.getCanceled()) {
                        for (var physicalTicket : physicalTickets) {
                            physicalTicket.setIsCancelled(true);
                            physicalTicket.setCancelledDateTime(ticket.getCancelledDate());
                            physicalTicketService.save(physicalTicket);
                        }
                        canceled++;
                    } else {
                        for (var physicalTicket : physicalTickets) {
                            physicalTicket.setIsCancelled(false);
                            physicalTicket.setCancelledDateTime(null);
                            physicalTicketService.save(physicalTicket);
                        }
                        restored++;
                    }
                } else {
                    result.getNonExistentTickets().add(ticket.getTicketCode());
                }
            }
            result.setMessage(String.format("Successfully restored %s and canceled %s tickets", restored, canceled));
            result.setRestored(restored);
            result.setCanceled(canceled);

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
