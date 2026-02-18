package bi.lv.pv.controller.rest;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.service.PartnerRouteService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;

@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class PartnerRouteRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PartnerRouteRestController.class);

    @Autowired
    private PartnerRouteService partnerRouteService;

    @GetMapping(value = {"/partner-web-routes"})
    public JsonViewsPublic.PartnerWebRoutes getWebRoutes(@RequestParam Long startId, @RequestParam Long endId,
                                                         @RequestParam(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate onDate,
                                                         HttpServletResponse response) throws IOException {
        try {
            if (startId == null) {
                throw new Exception("Invalid param startId!");
            }

            if (endId == null) {
                throw new Exception("Invalid param endId!");
            }

            if (onDate == null) {
                onDate = LocalDate.now(ZoneId.of("Europe/Riga"));
            }

            return partnerRouteService.getWebRoutes(startId, endId, onDate);
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
