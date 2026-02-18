package bi.lv.pv.service.scheduler;

import bi.lv.pv.model.ticket.ViviType;
import bi.lv.pv.service.RSService;
import bi.lv.pv.service.TripService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Component
@Profile({"localhost", "dev_cron", "client_test_cron", "client_prod_cron"})
public class RSTicketValidationSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(RSTicketValidationSender.class);

    @Autowired
    private TripService tripService;

    @Autowired
    private RSService rsService;

    @Scheduled(cron = "0 0 3 * * ?")
    public void sendRSTicketValidations() {
        var endDate = LocalDate.now(ZoneId.of("Europe/Riga"));
        var startDate = endDate.minusDays(1);
        LOGGER.debug("Finding all validated RVB trips between {} and {}", startDate, endDate);
        var trips = tripService.findAllValidatedRVBTrips(startDate, endDate);
        LOGGER.debug("Found {} validated RVB trips", trips.size());
        for (var trip : trips) {
            var rsTicket = trip.getTickets().stream().filter(ticket -> ticket.getType() == ViviType.RS).findFirst();
            if (rsTicket.isPresent()) {
                LOGGER.debug("Sending validated {} RS ticket", rsTicket.get().getCode());
                var answer = rsService.tripRegister(rsTicket.get().getCode(), "00000", true);
                LOGGER.debug(answer.toString());
            }
        }
    }
}
