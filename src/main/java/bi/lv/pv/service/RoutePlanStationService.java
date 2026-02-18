package bi.lv.pv.service;

import bi.lv.pv.model.routePlan.RoutePlanStation;
import bi.lv.pv.repository.RoutePlanStationRepository;
import org.springframework.stereotype.Service;

@Service
public class RoutePlanStationService extends BaseService<RoutePlanStation, RoutePlanStationRepository>{

    public RoutePlanStationService(){
        super(RoutePlanStation.class, null);
    }
}
