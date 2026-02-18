package bi.lv.pv.controller.rest;

import bi.lv.pv.service.RSService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@Tag(name = "RS", description = "RS servisi")
@RestController
@Profile({"localhost", "dev_rs", "client_test_rs", "client_prod_rs"})
public class RSTripRegisterRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(RSTripRegisterRestController.class);

    @Autowired
    private RSService rsService;

    //RS - trip registration
    @PostMapping(value = "rs/trips/register", produces = "application/json")
    @Operation(
            summary = "RS ceļojuma reģistrācija"
    )
    public String tripRegister(@RequestParam String ticketId, @RequestParam String vehicleNr, HttpServletResponse response) throws IOException {
        try {
            return rsService.tripRegister(ticketId, vehicleNr, false).toString();
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
