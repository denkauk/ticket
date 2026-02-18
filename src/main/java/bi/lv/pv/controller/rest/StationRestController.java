package bi.lv.pv.controller.rest;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.service.StationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@Tag(name = "Station", description = "Staciju servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class StationRestController extends BaseRestController {

    @Autowired
    private StationService stationService;

    @GetMapping("/all-stations")
    @Operation(
            summary = "Visas stacijas"
    )
    public JsonViewsPublic.AllStationsWrapper getAllStations(){
        Iterable<Station> stationList = stationService.findAll();

        return new JsonViewsPublic.AllStationsWrapper(stationList);
    }

    @GetMapping("/getstops")
    @Operation(
            summary = "Visas pieturvietas"
    )
    public List<JsonViewsPublic.Stop> getStops() {
        List<JsonViewsPublic.Stop> result = new ArrayList<>();
        Iterable<Station> stationList = stationService.findAll();
        stationList.forEach(station -> result.add(new JsonViewsPublic.Stop(station)));

        return result;
    }
}
