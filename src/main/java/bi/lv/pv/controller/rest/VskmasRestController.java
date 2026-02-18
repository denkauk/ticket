package bi.lv.pv.controller.rest;

import bi.lv.pv.model.dto.RouteReplacementDTO;
import bi.lv.pv.model.dto.RouteStationDTO;
import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.model.distributionStation.DistributionStationCountry;
import bi.lv.pv.model.partnerRoute.PartnerRoute;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.vehicle.Carriage;
import bi.lv.pv.model.vehicle.Vehicle;
import bi.lv.pv.repository.RouteRepository;
import bi.lv.pv.repository.VehicleRepository;
import bi.lv.pv.service.PartnerRouteService;
import bi.lv.pv.service.RouteService;
import bi.lv.pv.service.StationService;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Tag(name = "Vskmas", description = "Vskmas servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class VskmasRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(VskmasRestController.class);

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private StationService stationService;

    @Autowired
    private RouteService routeService;

    @Autowired
    private PartnerRouteService partnerRouteService;

    //VSKMAS - link trains with routes
    @PostMapping(value = "/routetrain")
    @Operation(
            summary = "Pievienot vilcienu pie reisa"
    )
    public String routeTrain(@RequestParam String routeNo,
                             @RequestParam(required = false) @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate routeDate,
                             @RequestBody JsonViewsPublic.Vehicle vehicle,
                             HttpServletResponse response) throws IOException {
        try {
            if (routeNo == null || routeNo.isBlank()) {
                throw new Exception("Wrong param routeNo");
            }

            if (routeDate == null) {
                routeDate = LocalDate.now(ZoneId.of("Europe/Riga"));
            }

            var route = routeRepository.findByRouteDateAndNumber(routeDate, routeNo.trim());
            if (route == null) {
                throw new Exception("Route with No: " + routeNo.trim() + " on " + routeDate + " doesn't exist");
            }

            var newVehicle = new Vehicle();
            newVehicle.setRegistrationNo(vehicle.getRegistrationNo().trim());
            newVehicle.setConfigurationId(vehicle.getConfigurationID());
            newVehicle.setVehicleSerie(vehicle.getVehicleSerie());

            vehicle.getVehicleCarriage().forEach(carriage -> newVehicle.getCarriages().add(new Carriage(
                    newVehicle,
                    carriage.getCarriageNo(),
                    carriage.getQrCode(),
                    carriage.getIsWheelchairLift(),
                    carriage.getWheelChairPlaceCount(),
                    carriage.getBicyclePlaceCount(),
                    carriage.getBicycleHolderCount(),
                    carriage.getLuggagePlaceCount(),
                    carriage.getStandingPlaceCount()
            )));
            vehicleRepository.save(newVehicle);

            route.setVehicle(newVehicle);
            routeRepository.save(route);
            return "Successfully added Train No: " + newVehicle.getRegistrationNo() + " to Route No: " + route.getNumber();
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    //VSKMAS - get webRoutes for VSKMAS cargo api
    @GetMapping(value = "/web-routes-vskmas")
    @Operation(
            summary = "VSKMAS WEB reisi"
    )
    public List<JsonViewsPublic.WebRouteVSKMAS> webRoutes(@RequestParam @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate date,
                                                          HttpServletResponse response) throws IOException {
        try {
            var result = new ArrayList<JsonViewsPublic.WebRouteVSKMAS>();

            var routes = routeService.findRoutesForSpecificDay(date);
            for (var route : routes) {
                var webRoute = new JsonViewsPublic.WebRouteVSKMAS();
                webRoute.setRouteId(route.getId());
                webRoute.setName(route.getStationFromNameLv() + " - " + route.getStationToNameLv());
                webRoute.setStartStopId(route.getStationFromId());
                webRoute.setEndStopId(route.getStationToId());
                webRoute.setTrain(route.getRouteNumber());
                webRoute.setRouteSource("LV");
                webRoute.setDeparture(route.getRouteTimeFrom());
                webRoute.setArrival(route.getRouteTimeTo());
                webRoute.setFuelType(route.getTrainType().name().charAt(0));
                webRoute.setBus(route.getIsBus() ? 1 : 0);

                if (route.getRouteTimeFrom().isAfter(route.getRouteTimeTo())) {
                    webRoute.setInRoadTime(ChronoUnit.MINUTES.between(
                            LocalDateTime.of(date, route.getRouteTimeFrom()), LocalDateTime.of(date.plusDays(1), route.getRouteTimeTo())
                    ));
                } else {
                    webRoute.setInRoadTime(ChronoUnit.MINUTES.between(
                            LocalDateTime.of(date, route.getRouteTimeFrom()), LocalDateTime.of(date, route.getRouteTimeTo())
                    ));
                }

                var mapper = new ObjectMapper()
                        .registerModule(new JavaTimeModule())
                        .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
                        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                        .setSerializationInclusion(JsonInclude.Include.NON_NULL);
                var routeStations = route.getStations() != null
                        ? route.getStations().stream().map(map -> mapper.convertValue(map, RouteStationDTO.class)).toList()
                        : new ArrayList<RouteStationDTO>();
                for (var station : routeStations) {
                    var webRouteStation = new JsonViewsPublic.WebRouteVSKMAS.WebRouteStationVSKMAS();
                    webRouteStation.setStationId(station.getStationId());
                    webRouteStation.setName(station.getNameLv());
                    webRouteStation.setArrivalTime(station.getTimeFrom());
                    webRouteStation.setDepartureTime(station.getTimeTo());

                    if (route.getRouteTimeFrom().isAfter(station.getTimeTo())) {
                        webRouteStation.setStationDate(date.plusDays(1));
                    } else {
                        webRouteStation.setStationDate(date);
                    }

                    webRoute.getStations().add(webRouteStation);
                }

                var routeReplacements = route.getReplacements() != null
                        ? route.getReplacements().stream().map(map -> mapper.convertValue(map, RouteReplacementDTO.class)).toList()
                        : new ArrayList<RouteReplacementDTO>();
                for (var replacement : routeReplacements) {
                    var webRouteChange = new JsonViewsPublic.WebRouteVSKMAS.WebRouteTrainChangeVSKMAS();
                    webRouteChange.setType(replacement.getType());
                    webRouteChange.setAction(replacement.getAction());
                    webRouteChange.setFuel(replacement.getFuel());
                    webRouteChange.setFromStopId(replacement.getFromStationId());
                    webRouteChange.setToStopId(replacement.getToStationId());

                    webRoute.getChanges().add(webRouteChange);
                }

                result.add(webRoute);
            }

            var partnerRoutes = partnerRouteService.findByDateActive(date);
            for (var partnerRoute : partnerRoutes) {
                result.add(createPartnerWebRoute(date, partnerRoute));
            }

            result.sort(Comparator.comparing(JsonViewsPublic.WebRouteVSKMAS::getDeparture, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(JsonViewsPublic.WebRouteVSKMAS::getRouteId, Comparator.nullsLast(Comparator.naturalOrder())));

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }

    private JsonViewsPublic.WebRouteVSKMAS createPartnerWebRoute(LocalDate date, PartnerRoute route) {
        var webRoute = new JsonViewsPublic.WebRouteVSKMAS();
        webRoute.setRouteId(route.getId());
        webRoute.setName(route.getStationFrom().getNameLv() + " - " + route.getStationTo().getNameLv());
        webRoute.setStartStopId(resolveStationId(route.getStationFrom()));
        webRoute.setEndStopId(resolveStationId(route.getStationTo()));
        webRoute.setTrain(route.getNumber());
        webRoute.setRouteSource("PARTNER");
        webRoute.setFuelType(resolveFuelType(route));
        webRoute.setBus(resolveBus(route));

        var stations = route.getStations();
        if (stations != null && !stations.isEmpty()) {
            var firstStation = stations.get(0);
            var lastStation = stations.get(stations.size() - 1);
            webRoute.setDeparture(firstStation.getTimeTo());
            webRoute.setArrival(lastStation.getTimeFrom());

            if (firstStation.getTimeTo() != null && lastStation.getTimeFrom() != null) {
                if (firstStation.getTimeTo().isAfter(lastStation.getTimeFrom())) {
                    webRoute.setInRoadTime(ChronoUnit.MINUTES.between(
                            LocalDateTime.of(date, firstStation.getTimeTo()),
                            LocalDateTime.of(date.plusDays(1), lastStation.getTimeFrom())
                    ));
                } else {
                    webRoute.setInRoadTime(ChronoUnit.MINUTES.between(
                            LocalDateTime.of(date, firstStation.getTimeTo()),
                            LocalDateTime.of(date, lastStation.getTimeFrom())
                    ));
                }
            }

            LocalTime prevTime = null;
            var stationDate = date;
            for (var station : stations) {
                var webRouteStation = new JsonViewsPublic.WebRouteVSKMAS.WebRouteStationVSKMAS();
                webRouteStation.setStationId(resolveStationId(station.getStation()));
                webRouteStation.setName(station.getStation().getNameLv());
                webRouteStation.setArrivalTime(station.getTimeFrom());
                webRouteStation.setDepartureTime(station.getTimeTo());

                if (prevTime != null && station.getTimeFrom() != null && prevTime.isAfter(station.getTimeFrom())) {
                    stationDate = stationDate.plusDays(1);
                }
                prevTime = station.getTimeFrom();
                webRouteStation.setStationDate(stationDate);

                webRoute.getStations().add(webRouteStation);
            }
        }

        return webRoute;
    }

    private Long resolveStationId(DistributionStation station) {
        if (station == null) {
            return 0L;
        }

        if (station.getStation() == null) {
            return station.getId();
        }

        if (station.getCountry() == DistributionStationCountry.Latvia) {
            return station.getStation().getId();
        }

        if (station.getCountry() == DistributionStationCountry.Estonia) {
            return station.getId();
        }

        return station.getStation().getId();
    }

    private Character resolveFuelType(PartnerRoute route) {
        return 'D';
    }

    private Integer resolveBus(PartnerRoute route) {
        return 0;
    }
}
