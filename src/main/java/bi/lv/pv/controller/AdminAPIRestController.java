package bi.lv.pv.controller;

import bi.lv.pv.model.JsonViews;
import bi.lv.pv.model.line.LineStations;
import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.model.distributionStation.DistributionStationCountry;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.service.LineService;
import bi.lv.pv.service.DistributionStationService;
import bi.lv.pv.service.PriceMatrixService;
import bi.lv.pv.service.RedisService;
import com.fasterxml.jackson.annotation.JsonView;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.text.Collator;
import java.util.*;
import java.util.stream.Collectors;

@Hidden
@RestController
@RequestMapping(value = "admin/api")
public class AdminAPIRestController {

    @Autowired
    private LineService lineService;

    @Autowired
    private PriceMatrixService priceMatrixService;

    @Autowired
    private DistributionStationService distributionStationService;

    @Autowired
    private RedisService redisService;

    @JsonView(JsonViews.Station.class)
    @GetMapping(value = "/stations")
    public List<Station> getStationsByLine(@RequestParam Long lineId, @RequestParam(required = false) Long fromStationId, @RequestParam(required = false) Long toStationId){
        final ArrayList<Station> result = new ArrayList<>();
        final List<LineStations> lineStations = lineService.get(lineId).getLineStations();

        if (fromStationId != null && toStationId != null){
            Optional<LineStations> fromStation = getStationFromList(fromStationId, lineStations);
            Optional<LineStations> toStation = getStationFromList(toStationId, lineStations);

            if (fromStation.isPresent() && toStation.isPresent()){
                final Integer fromSeq, toSeq;

                if (fromStation.get().getSeq() > toStation.get().getSeq()) {
                    Collections.reverse(lineStations);
                    fromSeq = toStation.get().getSeq();
                    toSeq = fromStation.get().getSeq();
                } else {
                    fromSeq = fromStation.get().getSeq();
                    toSeq = toStation.get().getSeq();
                }

                lineStations.stream()
                    .filter(lineStation -> lineStation.getSeq() >= fromSeq && lineStation.getSeq() <= toSeq)
                    .forEach(lineStation -> result.add(lineStation.getStation()));
            }
        } else
            lineStations.forEach(lineStation -> result.add(lineStation.getStation()));

        return result;
    }

    private Optional<LineStations> getStationFromList(Long stationId, List<LineStations> stations){
        return stations.stream().filter(station -> station.getStation().getId().equals(stationId)).findFirst();
    }

    @JsonView(JsonViews.PriceMatrix.class)
    @GetMapping(value = "/price_matrix")
    public JsonViews.PriceMatrix getPriceMatrix(@RequestParam Long priceMatrixId, @RequestParam Long lineId){
        return priceMatrixService.getPriceMatrix(priceMatrixId, lineId);
    }

    @GetMapping(value = "/valid-stations-to")
    public List<Station> getValidStationsTo(@RequestParam Long stationFromId){
        var collator = Collator.getInstance(new Locale("lv","LV"));
        collator.setStrength(Collator.PRIMARY);
        var stationsTo = new HashSet<Station>();
        var lines = lineService.getAllByStationId(stationFromId);
        lines.forEach(line -> line.getLineStations()
                .forEach(lineStation -> stationsTo.add(lineStation.getStation())));
        return stationsTo.stream().sorted(Comparator.comparing(Station::getNameLv, collator)).collect(Collectors.toList());
    }

    @GetMapping(value = "/distribution-stations")
    public Iterable<DistributionStation> getDistributionStationsByCountry(@RequestParam DistributionStationCountry country){
        return distributionStationService.findAllByCountry(country);
    }

    @GetMapping(value = "/refresh-cache")
    public void refreshCache() {
        redisService.refreshWebRoutesCache();
    }

    @GetMapping(value = "/refresh-cache-status")
    public RedisService.ProcessingStatus refreshCacheStatus() {
        return redisService.getCurrentStatus();
    }
}
