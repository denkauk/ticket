package bi.lv.pv.service;

import bi.lv.pv.model.ticket.ATDTicketImportLog;
import bi.lv.pv.repository.ATDTicketImportLogRepository;
import org.springframework.stereotype.Service;

@Service
public class ATDTicketImportLogService extends BaseService<ATDTicketImportLog, ATDTicketImportLogRepository> {

    public ATDTicketImportLogService() {
        super(ATDTicketImportLog.class, null);
    }

    public void logSuccessRecord(String ticketCode, Long ticketId, String operation) {
        repository.save(new ATDTicketImportLog(ATDTicketImportLog.TYPE_RECORD, ticketCode, ticketId, ATDTicketImportLog.STATUS_SUCCESS, operation));
    }

    public void logFailedRecord(String ticketCode, Long ticketId, String error, String operation) {
        repository.save(new ATDTicketImportLog(ATDTicketImportLog.TYPE_RECORD, ticketCode, ticketId, ATDTicketImportLog.STATUS_FAILED, error, operation));
    }

    public void logSuccessProcessor() {
        repository.save(new ATDTicketImportLog(ATDTicketImportLog.TYPE_PROCESSOR, ATDTicketImportLog.STATUS_SUCCESS));
    }

    public void logFailedProcessor(String error) {
        repository.save(new ATDTicketImportLog(ATDTicketImportLog.TYPE_PROCESSOR, ATDTicketImportLog.STATUS_FAILED, error));
    }
}
