package bi.lv.pv.service.scheduler;

import bi.lv.pv.repository.RouteSeatOrderLTRepository;
import bi.lv.pv.service.RouteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Component
@Profile({"localhost", "dev_lt", "client_test_lt", "client_prod_lt"})
public class RouteSeatLTCanceller {

    private static final Logger LOGGER = LoggerFactory.getLogger(RouteSeatLTCanceller.class);

    @Autowired
    private RouteSeatOrderLTRepository routeSeatOrderLTRepository;

    @Autowired
    private RouteService routeService;

    @Scheduled(cron = "0 0/1 * * * ?")
    public void cancelReservation() {
        try {
            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));

            var startTime = System.currentTimeMillis();
            LOGGER.debug("LT route seat reservation canceller started at {}", currentDateTime);
            var orders = routeSeatOrderLTRepository.findAllByReservationTillBefore(currentDateTime);
            var index = 1;
            for (var order : orders) {
                routeService.deleteRouteSeatOrderLT(order.getId());
                LOGGER.debug("Successfully deleted route seat order with ID: {} [{}/{}]", order.getId(), index, orders.size());
                index++;
            }
            var duration = System.currentTimeMillis() - startTime;
            LOGGER.debug("LT route seat reservation canceller ended at {} and took {}ms", LocalDateTime.now(ZoneId.of("Europe/Riga")), duration);
        } catch (Exception e) {
            LOGGER.error(e.getMessage());
            e.printStackTrace();
        }
    }
}
