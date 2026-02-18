package bi.lv.pv.service;

import bi.lv.pv.model.route.RouteGenerationLog;
import bi.lv.pv.repository.RouteGenerationLogRepository;
import org.springframework.stereotype.Service;

@Service
public class RouteGenerationLogService extends BaseService<RouteGenerationLog, RouteGenerationLogRepository> {

    public RouteGenerationLogService(){
        super(RouteGenerationLog.class, null);
    }

    public void logSuccessRecord(Long routePlanId, Long routeId, String routeEnv){
        repository.save(new RouteGenerationLog(RouteGenerationLog.TYPE_RECORD, routePlanId, routeId, RouteGenerationLog.STATUS_SUCCESS, routeEnv));
    }

    public void logFailedRecord(Long routePlanId, Long routeId, String error, String routeEnv){
        repository.save(new RouteGenerationLog(RouteGenerationLog.TYPE_RECORD, routePlanId, routeId, RouteGenerationLog.STATUS_FAILED, error, routeEnv));
    }

    public void logSuccessProcessor(String routeEnv){
        repository.save(new RouteGenerationLog(RouteGenerationLog.TYPE_PROCESSOR, RouteGenerationLog.STATUS_SUCCESS, routeEnv));
    }

    public void logFailedProcessor(String error, String routeEnv){
        repository.save(new RouteGenerationLog(RouteGenerationLog.TYPE_PROCESSOR, RouteGenerationLog.STATUS_FAILED, error, routeEnv));
    }


}
