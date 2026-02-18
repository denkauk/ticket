package bi.lv.pv.service;

import bi.lv.pv.model.route.RouteStation;
import bi.lv.pv.repository.RouteStationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RouteStationService extends BaseService<RouteStation, RouteStationRepository>{

    public RouteStationService(){
        super(RouteStation.class, null);
    }

    public List<RouteStation> getRouteStationsForRoute(Long routeId) {
        return repository.getRouteStationsForRoute(routeId);
    }

}
