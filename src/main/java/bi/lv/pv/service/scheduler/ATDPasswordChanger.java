package bi.lv.pv.service.scheduler;

import bi.lv.pv.service.ATDAuthorizationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile({"dev_cron", "client_test_cron", "client_prod_cron"})
public class ATDPasswordChanger {

    @Autowired
    private ATDAuthorizationService atdAuthorizationService;

    @Scheduled(cron = "0 3 0 1 JAN,APR,JUL,OCT ?")
    public void changeATDPassword() {
        atdAuthorizationService.changePassword();
    }
}
