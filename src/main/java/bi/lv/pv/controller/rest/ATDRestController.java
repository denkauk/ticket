package bi.lv.pv.controller.rest;

import bi.lv.pv.model.priceMatrix.Price;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.routePlan.RouteClass;
import bi.lv.pv.model.routePlan.RoutePlan;
import bi.lv.pv.model.routePlan.RoutePlanDiscount;
import bi.lv.pv.model.routePlan.RoutePlanSurcharge;
import bi.lv.pv.model.train.TrainType;
import bi.lv.pv.repository.PriceMatrixRepository;
import bi.lv.pv.service.RoutePlanService;
import bi.lv.pv.service.RouteService;
import bi.lv.pv.utils.Utils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

@Tag(name = "ATD", description = "ATD servisi")
@RestController
@Profile({"localhost", "dev", "client_test", "client_prod"})
public class ATDRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(ATDRestController.class);

    private static final HashMap<TrainType, String> FUEL_TYPE_MAP;
    static {
        FUEL_TYPE_MAP = new HashMap<>();
        FUEL_TYPE_MAP.put(TrainType.Diesel, "D");
        FUEL_TYPE_MAP.put(TrainType.Electric, "E");
    }

    @Autowired
    private RoutePlanService routePlanService;

    @Autowired
    private RouteService routeService;

    @Autowired
    private PriceMatrixRepository priceMatrixRepository;

    //ATD - get route plan data
    @GetMapping(value = "/atd/route-plans")
    @Operation(
            summary = "Atgriež reisu plānus"
    )
    public JsonViewsPublic.ATDRoutePlanWrapper findRoutePlans(@RequestParam(required = false) Long ts,
                                                              HttpServletResponse response) throws IOException {
        try {
            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            var result = new JsonViewsPublic.ATDRoutePlanWrapper();
            result.setTs(Utils.localDateTimeToEpochSecond(currentDateTime));

            List<RoutePlan> routePlans;
            if (ts == null) {
                routePlans = routePlanService.findAllActive();
            } else {
                var syncDateTime = Utils.epochSecondToLocalDateTime(ts);
                routePlans = routePlanService.findAllActiveByTimeStamp(syncDateTime);
            }

            for (var routePlan : routePlans) {
                var stationFrom = routePlan.getStationFrom();
                var stationTo = routePlan.getStationTo();
                var train = routePlan.getTrain();
                var fromRiga = routeService.isFromRiga(routePlan.getLine(), stationFrom.getId(), stationTo.getId());
                var weekday = String.join("", routePlan.getDaysOfWeek()
                        .stream()
                        .map(dayOfWeek -> String.valueOf(dayOfWeek.getValue()))
                        .toList());
                var routePlanStations = routePlan.getStations();
                var discount = routePlan.getDiscounts().stream()
                        .map(RoutePlanDiscount::getPercents)
                        .filter(Objects::nonNull)
                        .reduce(0d, Double::sum);
                var surcharge = routePlan.getSurcharges().stream()
                        .map(RoutePlanSurcharge::getValue)
                        .filter(Objects::nonNull)
                        .reduce(0d, Double::sum);
                var postSurcharge = routePlanService.postSurcharge(routePlan);

                var atdRoutePlan = new JsonViewsPublic.ATDRoutePlanWrapper.ATDRoutePlan();
                atdRoutePlan.setRouteName(String.format("%s-%s", stationFrom.getNameLv(), stationTo.getNameLv()));
                atdRoutePlan.setRouteNo(String.format("%s-%s-V", fromRiga ? stationFrom.getId() : stationTo.getId(), fromRiga ? stationTo.getId() : stationFrom.getId()));
                atdRoutePlan.setCarriages(train.getWagonsCount());
                atdRoutePlan.setNumberedCarriages(train.getNumberedWagonsCount());
                atdRoutePlan.setRepairWork(!routePlan.getReplacements().isEmpty() ? 1 : 0);
                atdRoutePlan.setFlightNo(routePlan.getNumber());
                atdRoutePlan.setFlightName(String.format("%s-%s", stationFrom.getNameLv(), stationTo.getNameLv()));
                atdRoutePlan.setFlightDirection(fromRiga ? 0 : 1);
                atdRoutePlan.setWeekday(weekday);
                atdRoutePlan.setIsHolidayFlight(weekday.equals("67") ? 1 : 0);
                atdRoutePlan.setOpenDate(routePlan.getDateFrom());
                atdRoutePlan.setCancelDate(routePlan.getDateTo());
                atdRoutePlan.applyTariffTypeByDiscountAndSurcharge(discount, surcharge);
                atdRoutePlan.setExternalId(routePlan.getId());
                atdRoutePlan.setCommissioned(routePlan.getStarRoute() ? 1 : 0);
                atdRoutePlan.setComfort(routePlan.getRouteClass() == RouteClass.A ? 1 : 0);
                atdRoutePlan.setExtraCharge(routePlan.calcSurcharge(routePlan, stationFrom.getId()) > 0 ? 1 : 0);
                atdRoutePlan.setExpress(routePlan.getRouteClass() == RouteClass.A ? 1 : 0);
                atdRoutePlan.setStartTime(routePlanStations.get(0).getTimeFrom());
                atdRoutePlan.setEndTime(routePlanStations.get(routePlanStations.size() - 1).getTimeFrom());
                atdRoutePlan.setEngineType(FUEL_TYPE_MAP.get(train.getType()));
                atdRoutePlan.setSeatCount(train.getSeatPlacesCount());
                atdRoutePlan.setStandingPlaceCount(train.getStandingPlacesCount());
                atdRoutePlan.setLuggagePlaceCount(train.getLuggageCount());
                atdRoutePlan.setBicyclePlaceCount(train.getBicycleCount());
                atdRoutePlan.setFlightClass(routePlan.getRouteClass().name());

                var firstRoutePlanStation = routePlanStations.get(0);
                var firstStation = firstRoutePlanStation.getStation();
                for (var i = 0; i < routePlanStations.size(); i++) {
                    var routePlanStation = routePlanStations.get(i);
                    var station = routePlanStation.getStation();

                    var nextStopDistance = 0;
                    var tripTime = LocalTime.of(0, 0);
                    if (i != routePlanStations.size() - 1) {
                        var nextRoutePlanStation = routePlanStations.get(i + 1);
                        var nextStation = nextRoutePlanStation.getStation();

                        if (StringUtils.isNotBlank(station.getLatitude()) && StringUtils.isNotBlank(station.getLongitude())
                                && StringUtils.isNotBlank(nextStation.getLatitude()) && StringUtils.isNotBlank(nextStation.getLongitude())) {
                            var distance = Utils.haversine(
                                    Double.parseDouble(station.getLatitude()),
                                    Double.parseDouble(station.getLongitude()),
                                    Double.parseDouble(nextStation.getLatitude()),
                                    Double.parseDouble(nextStation.getLongitude())
                            );
                            nextStopDistance = (int) Math.round(distance);
                        }

                        LocalDateTime startTime = LocalDateTime.of(LocalDate.of(2025, 1, 1), routePlanStation.getTimeTo());;
                        LocalDateTime endTime;
                        if (nextRoutePlanStation.getTimeFrom().isAfter(routePlanStation.getTimeTo())) {
                            endTime = LocalDateTime.of(LocalDate.of(2025, 1, 1), nextRoutePlanStation.getTimeFrom());
                        } else {
                            endTime = LocalDateTime.of(LocalDate.of(2025, 1, 2), nextRoutePlanStation.getTimeFrom());
                        }
                        var minutes = (int) ChronoUnit.MINUTES.between(startTime, endTime);
                        var hours = minutes / 60;
                        minutes = minutes % 60;
                        tripTime = LocalTime.of(hours, minutes);
                    }

                    var distanceFromStart = 0;
                    if (StringUtils.isNotBlank(firstStation.getLatitude()) && StringUtils.isNotBlank(firstStation.getLongitude())
                            && StringUtils.isNotBlank(station.getLatitude()) && StringUtils.isNotBlank(station.getLongitude())) {
                        var distance = Utils.haversine(
                                Double.parseDouble(firstStation.getLatitude()),
                                Double.parseDouble(firstStation.getLongitude()),
                                Double.parseDouble(station.getLatitude()),
                                Double.parseDouble(station.getLongitude())
                        );
                        distanceFromStart = (int) Math.round(distance);
                    }

                    var newRoutePlanStation = new JsonViewsPublic.ATDRoutePlanWrapper.ATDRoutePlan.RoutePlanStation();
                    newRoutePlanStation.setOrderNo(routePlanStation.getSeq());
                    newRoutePlanStation.setStopId(String.format("%sV", station.getId()));
                    newRoutePlanStation.setArrivalTime(routePlanStation.getTimeFrom());
                    newRoutePlanStation.setDepartureTime(routePlanStation.getTimeTo());
                    newRoutePlanStation.setNextStopDistance(nextStopDistance);
                    newRoutePlanStation.setTripTime(tripTime);
                    newRoutePlanStation.setDistanceFromStart(distanceFromStart);

                    atdRoutePlan.getStations().add(newRoutePlanStation);


                    for (var nextRoutePlanStation : routePlanStations.subList(i + 1, routePlanStations.size())) {
                        var nextStation = nextRoutePlanStation.getStation();
                        Price price;
                        if (fromRiga) {
                            price = priceMatrixRepository.getByFromStationIdAndToStationId(station.getId(), nextStation.getId());
                        } else {
                            price = priceMatrixRepository.getByFromStationIdAndToStationId(nextStation.getId(), station.getId()); // invert
                        }

                        if (price != null) {
                            Double tariffPrice = null;
                            if (price.getPrice() != null) {
                                var preSurcharge = routePlanService.preSurcharge(routePlan, station.getId(), nextStation.getId());
                                var grandPrice = BigDecimal.valueOf(price.getPrice()).add(BigDecimal.valueOf(preSurcharge));
                                grandPrice = grandPrice
                                        .subtract(grandPrice
                                                .multiply(BigDecimal.valueOf(discount))
                                                .divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP));
                                grandPrice = grandPrice.add(BigDecimal.valueOf(postSurcharge)).setScale(2, RoundingMode.HALF_UP);
                                tariffPrice = grandPrice.doubleValue();
                            }

                            var newRoutePlanTariff = new JsonViewsPublic.ATDRoutePlanWrapper.ATDRoutePlan.RoutePlanTariff();
                            newRoutePlanTariff.setFromStopId(String.format("%sV", station.getId()));
                            newRoutePlanTariff.setToStopId(String.format("%sV", nextStation.getId()));
                            newRoutePlanTariff.setPrice(tariffPrice);
                            newRoutePlanTariff.setOrderNo(routePlanStation.getSeq());
                            newRoutePlanTariff.setOrderNoTo(nextRoutePlanStation.getSeq());

                            atdRoutePlan.getTariff().add(newRoutePlanTariff);
                        }
                    }
                }

                result.getRoutePlans().add(atdRoutePlan);
            }

            return result;
        } catch (final Exception e) {
            LOGGER.debug("Error: ", e);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().print(e.getMessage());
            return null;
        }
    }
}
