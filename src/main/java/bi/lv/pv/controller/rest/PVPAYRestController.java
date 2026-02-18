package bi.lv.pv.controller.rest;

import bi.lv.pv.model.penalty.Penalty;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.repository.PenaltyRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class PVPAYRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PVPAYRestController.class);

    @Autowired
    private PenaltyRepository penaltyRepository;

    //PVPAY - sends in penalties
    @PostMapping(value = "/addPenalties")
    public JsonViewsPublic.Answer addPenalties(@RequestBody JsonViewsPublic.PenaltyWrapper penalties, HttpServletResponse response) throws IOException {
        try {
            if (penalties.getPenalties().isEmpty()) {
                return new JsonViewsPublic.Answer("Penalties are empty");
            }

            for (var penalty : penalties.getPenalties()) {
                var newPenalty = new Penalty();
                newPenalty.setDocType(penalty.getDocType());
                newPenalty.setDocNumber(penalty.getDocNumber());
                newPenalty.setDateTime(penalty.getDateTime());
                newPenalty.setPassengerName(penalty.getPassengerName());
                newPenalty.setPassengerPk(penalty.getPassengerPk());
                newPenalty.setPassengerAddress(penalty.getPassengerAddress());
                newPenalty.setAdditionalInfo(penalty.getAdditionalInfo());
                newPenalty.setRouteName(penalty.getRouteName());
                newPenalty.setRouteNumber(penalty.getRouteNumber());
                newPenalty.setRoutLineCode(penalty.getRoutLineCode());
                newPenalty.setPenaltyAmount(penalty.getPenaltyAmount());
                newPenalty.setPaymentTerm(penalty.getPaymentTerm());
                newPenalty.setPaymentAmount(penalty.getPaymentAmount());
                newPenalty.setConductorCode(penalty.getConductorCode());
                newPenalty.setControlDeviceId(penalty.getControlDeviceId());

                penaltyRepository.save(newPenalty);
            }
            return new JsonViewsPublic.Answer("Successfully added penalties");
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
