package bi.lv.pv.controller.rest;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.service.DistributionStationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class DistributionStationRestController extends BaseRestController {

    @Autowired
    private DistributionStationService distributionStationService;

    @GetMapping("/all-distribution-stations")
    public List<JsonViewsPublic.DistributionStation> getAllStations() {
        var result = new ArrayList<JsonViewsPublic.DistributionStation>();
        var stations = distributionStationService.findAll();
        stations.forEach(station -> result.add(new JsonViewsPublic.DistributionStation(station)));

        return result;
    }
}
