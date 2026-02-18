package bi.lv.pv.controller.rest;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.repository.PriceMatrixRepository;
import bi.lv.pv.repository.RoutePlanRepository;
import bi.lv.pv.repository.RouteRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class GTFSRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(GTFSRestController.class);

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private RoutePlanRepository routePlanRepository;

    @Autowired
    private PriceMatrixRepository priceMatrixRepository;

    @GetMapping(value = {"/gtfs/route-plan-info"})
    public List<JsonViewsPublic.RoutePlan> getRoutePlanInfo(HttpServletResponse response) throws IOException {
        try {
            var result = new ArrayList<JsonViewsPublic.RoutePlan>();
            var currentDate = LocalDate.now(ZoneId.of("Europe/Riga"));
            var routePlans = routePlanRepository.findAllActiveRoutePlans(currentDate);
            for (var routePlan : routePlans) {
                var newRoutePlan = new JsonViewsPublic.RoutePlan();
                newRoutePlan.setTrain(routePlan.getNumber());
                newRoutePlan.setDaysOfWeek(routePlan.daysOfWeek());
                newRoutePlan.setDateFrom(routePlan.getDateFrom());
                newRoutePlan.setDateTo(routePlan.getDateTo());
                result.add(newRoutePlan);
            }
            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    @GetMapping(value = {"/gtfs/route-plan-changes"})
    public List<JsonViewsPublic.ChangedRoute> getRoutePlanChanges(HttpServletResponse response) throws IOException {
        try {
            var result = new ArrayList<JsonViewsPublic.ChangedRoute>();
            var routes = routeRepository.findAllChanged();
            for (var route : routes) {
                var newRoute = new JsonViewsPublic.ChangedRoute();
                newRoute.setTrain(route.getNumber());
                newRoute.setDate(route.getRouteDate());
                newRoute.setType(route.getRoutePlan() == null ? 1 : 2);
                result.add(newRoute);
            }
            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    @GetMapping(value = {"/gtfs/price-matrix"})
    public List<JsonViewsPublic.PriceMatrix> getPriceMatrix(HttpServletResponse response) throws IOException {
        try {
            var result = new ArrayList<JsonViewsPublic.PriceMatrix>();
            var priceMatrix = priceMatrixRepository.getActivePriceMatrix();
            for (var price : priceMatrix.getPrices()) {
                var newPrice = new JsonViewsPublic.PriceMatrix();
                newPrice.setStationFromID(price.getFromStation().getId());
                newPrice.setStationFrom(price.getFromStation().getNameLv());
                newPrice.setStationToID(price.getToStation().getId());
                newPrice.setStationTo(price.getToStation().getNameLv());
                newPrice.setPrice(price.getPrice());
                result.add(newPrice);
            }
            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
