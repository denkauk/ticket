package bi.lv.pv.service;

import bi.lv.pv.model.RequestLog;
import bi.lv.pv.repository.RequestLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class RequestLogService extends BaseService<RequestLog, RequestLogRepository>{

    public RequestLogService() {
        super(RequestLog.class, null);
    }

    @Transactional
    public void save(String object, String request, String response) throws JsonProcessingException {
        save(object, request, response, LocalDateTime.now(ZoneId.of("Europe/Riga")));
    }

    @Transactional
    public void save(String object, String request, String response, LocalDateTime requestDateTime) throws JsonProcessingException {
        var log = new RequestLog();
        log.setObject(object);
        log.setRequest(request);
        log.setResponse(response);
        log.setRequestDateTime(requestDateTime);
        save(log);
    }
}
