package bi.lv.pv.controller.rest;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.service.DiscountService;
import bi.lv.pv.service.SurchargeService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class PriceAdjustmentRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PriceAdjustmentRestController.class);

    @Autowired
    private DiscountService discountService;

    @Autowired
    private SurchargeService surchargeService;

    //discounts and surcharges
    @GetMapping(value = "/price-adjustments")
    public JsonViewsPublic.PriceAdjustment priceAdjustments(HttpServletResponse response) throws IOException {
        try {
            var result = new JsonViewsPublic.PriceAdjustment();
            var discounts = discountService.findAllActive();
            discounts.forEach(discount -> result.getDiscounts().add(new JsonViewsPublic.PriceAdjustment.Discount(discount.getName(), discount.getCode())));

            var surcharges = surchargeService.findAllActive();
            surcharges.forEach(surcharge -> result.getSurcharges().add(new JsonViewsPublic.PriceAdjustment.Surcharge(surcharge.getName(), surcharge.getCode())));

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
