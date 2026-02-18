package bi.lv.pv.service;

import bi.lv.pv.model.atd.ATDAuthorizationLog;
import bi.lv.pv.repository.ATDAuthorizationLogRepository;
import org.springframework.stereotype.Service;

@Service
public class ATDAuthorizationLogService extends BaseService<ATDAuthorizationLog, ATDAuthorizationLogRepository> {

    public ATDAuthorizationLogService() {
        super(ATDAuthorizationLog.class, null);
    }

    public void logSuccessProcessor(String message) {
        repository.save(new ATDAuthorizationLog(ATDAuthorizationLog.STATUS_SUCCESS, message));
    }

    public void logFailedProcessor(String message) {
        repository.save(new ATDAuthorizationLog(ATDAuthorizationLog.STATUS_FAILED, message));
    }
}
