package bi.lv.pv.service.scheduler;

import bi.lv.pv.service.TicketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile({"dev_cron", "client_test_cron", "client_prod_cron"})
public class ATDTicketImport {

    @Autowired
    private TicketService ticketService;

    @Scheduled(fixedDelay = 15000)
    public void importATDTicketDataLimitedTickets() throws Exception {
        ticketService.ATDTicketDataLimitedTickets();
    }
}
