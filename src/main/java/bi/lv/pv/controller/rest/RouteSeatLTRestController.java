package bi.lv.pv.controller.rest;

import bi.lv.pv.model.Platform;
import bi.lv.pv.model.ResponseMessageCode;
import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.route.RouteSeatOrderLT;
import bi.lv.pv.model.route.RouteStation;
import bi.lv.pv.repository.RouteSeatOrderLTRepository;
import bi.lv.pv.service.LineService;
import bi.lv.pv.service.RouteService;
import bi.lv.pv.service.StationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;

@Tag(name = "Seat", description = "Sēdvietu servisi")
@RestController
@Profile({"localhost", "dev_lt", "client_test_lt", "client_prod_lt"})
public class RouteSeatLTRestController extends BaseRestController {

    private static final Logger LOGGER = LoggerFactory.getLogger(RouteSeatLTRestController.class);

    @Autowired
    private RouteService routeService;

    @Autowired
    private RouteSeatOrderLTRepository routeSeatOrderLTRepository;

    @Autowired
    private LineService lineService;

    @Autowired
    private StationService stationService;

    @GetMapping("/getRoutesByDateLT")
    @Operation(
            summary = "Atgriež LT reisus"
    )
    public ResponseEntity<?> getRoutesByDateLT(@RequestParam LocalDate routeDate) {
        try {
            var result = new ArrayList<JsonViewsPublic.RouteLT>();

            var routes = routeService.findByDateLT(routeDate);
            if (routes.isEmpty()) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ROUTES_NOT_FOUND, ResponseMessageCode.MESSAGE_ROUTES_NOT_FOUND),
                        HttpStatus.NOT_FOUND
                );
            }

            routes.forEach(route -> result.add(new JsonViewsPublic.RouteLT(route)));

            return new ResponseEntity<>(
                    result,
                    HttpStatus.OK
            );
        } catch (Exception e) {
            LOGGER.debug("Error: ", e);
            return new ResponseEntity<>(
                    new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_INTERNAL_SERVER_ERROR, e.getMessage()),
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    @GetMapping(value = "/routeSeatAvailabilityLT")
    @Operation(
            summary = "LT reisa brīvo vietu pieejamība"
    )
    public ResponseEntity<?> routeSeatAvailability(@RequestParam String routeNo,
                                                   @RequestParam(required = false) LocalDate routeDate,
                                                   @RequestParam Long stationFromId,
                                                   @RequestParam Long stationToId) {
        try {
            if (routeDate == null) {
                routeDate = LocalDate.now(ZoneId.of("Europe/Riga"));
            }

            var route = routeService.findByRouteDateAndNumber(routeDate, routeNo);
            if (route == null) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ROUTE_NOT_FOUND, ResponseMessageCode.MESSAGE_ROUTE_NOT_FOUND),
                        HttpStatus.NOT_FOUND
                );
            }

            if (!route.getIsRouteLT()) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ROUTE_IS_NOT_LT, ResponseMessageCode.MESSAGE_ROUTE_IS_NOT_LT),
                        HttpStatus.BAD_REQUEST
                );
            }

            var fromRiga = lineService.isFromRiga(stationFromId, stationToId);
            var startStation = stationService.findByIdCached(stationFromId);
            var endStation = stationService.findByIdCached(stationToId);
            var routeStations = route.getStations();
            var routeStationsReversed = new ArrayList<>(routeStations);
            Collections.reverse(routeStationsReversed);

            String startZone;
            if (StringUtils.isNotBlank(startStation.getZone())) {
                if (fromRiga) {
                    if (StringUtils.isNotBlank(startStation.getZone2())) {
                        startZone = startStation.getZone2();
                    } else {
                        startZone = startStation.getZone();
                    }
                } else {
                    startZone = startStation.getZone();
                }
            } else {
                startZone = null;
            }

            String stopZone;
            if (StringUtils.isNotBlank(endStation.getZone())) {
                if (fromRiga) {
                    stopZone = endStation.getZone();
                } else {
                    if (StringUtils.isNotBlank(endStation.getZone2())) {
                        stopZone = endStation.getZone2();
                    } else {
                        stopZone = endStation.getZone();
                    }
                }
            } else {
                stopZone = null;
            }

            RouteStation validStartStation;
            RouteStation validEndStation;
            if (StringUtils.isNotBlank(startZone) && StringUtils.isNotBlank(stopZone)) {
                if (fromRiga) {
                    if (StringUtils.isNotBlank(startStation.getZone2())) {
                        validStartStation = routeStations.stream()
                                .filter(routeStation -> startStation.getZone2().equals(routeStation.getStation().getZone())
                                        || startStation.getZone2().equals(routeStation.getStation().getZone2()))
                                .findFirst().orElseThrow();
                    } else {
                        validStartStation = routeStations.stream()
                                .filter(routeStation -> startStation.getZone().equals(routeStation.getStation().getZone())
                                        || startStation.getZone().equals(routeStation.getStation().getZone2()))
                                .findFirst().orElseThrow();
                    }

                    validEndStation = routeStationsReversed.stream()
                            .filter(routeStation -> endStation.getZone().equals(routeStation.getStation().getZone()))
                            .findFirst().orElseThrow();
                } else {
                    validStartStation = routeStations.stream()
                            .filter(routeStation -> startStation.getZone().equals(routeStation.getStation().getZone()))
                            .findFirst().orElseThrow();

                    if (StringUtils.isNotBlank(endStation.getZone2())) {
                        validEndStation = routeStationsReversed.stream()
                                .filter(routeStation -> endStation.getZone2().equals(routeStation.getStation().getZone())
                                        || endStation.getZone2().equals(routeStation.getStation().getZone2()))
                                .findFirst().orElseThrow();
                    } else {
                        validEndStation = routeStationsReversed.stream()
                                .filter(routeStation -> endStation.getZone().equals(routeStation.getStation().getZone())
                                        || endStation.getZone().equals(routeStation.getStation().getZone2()))
                                .findFirst().orElseThrow();
                    }
                }
            } else {
                validStartStation = routeStations.stream()
                        .filter(routeStation -> startStation.getId().equals(routeStation.getStation().getId()))
                        .findFirst().orElseThrow();
                validEndStation = routeStations.stream()
                        .filter(routeStation -> endStation.getId().equals(routeStation.getStation().getId()))
                        .findFirst().orElseThrow();
            }

            var routeSeat = route.getRouteSeatLT();
            var routeSeatOrders = routeSeat.getRouteSeatOrderLTs();
            var occupied = routeSeatOrders.stream().filter(routeSeatOrder -> {
                var orderStartSeq = routeSeatOrder.getFromSeq();
                var orderEndSeq = routeSeatOrder.getToSeq();
                return (orderStartSeq < validEndStation.getSeq() && orderEndSeq > validStartStation.getSeq());
            }).count();

            return new ResponseEntity<>(
                    new JsonViewsPublic.RouteSeatAvailabilityLT(routeSeat.getTotal(), occupied, ResponseMessageCode.CODE_OK, ResponseMessageCode.MESSAGE_OK),
                    HttpStatus.OK
            );
        } catch (Exception e) {
            LOGGER.debug("Error: ", e);
            return new ResponseEntity<>(
                    new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_INTERNAL_SERVER_ERROR, e.getMessage()),
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    @PostMapping(value = "/routeSeatReservationLT")
    @Operation(
            summary = "LT reisa vietas rezervācija"
    )
    public ResponseEntity<?> routeSeatReservation(@RequestParam String routeNo,
                                                  @RequestParam(required = false) LocalDate routeDate,
                                                  @RequestParam Long stationFromId,
                                                  @RequestParam Long stationToId,
                                                  @RequestParam Platform platform) {
        try {
            var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
            if (routeDate == null) {
                routeDate = currentDateTime.toLocalDate();
            }

            var route = routeService.findByRouteDateAndNumber(routeDate, routeNo);
            if (route == null) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ROUTE_NOT_FOUND, ResponseMessageCode.MESSAGE_ROUTE_NOT_FOUND),
                        HttpStatus.NOT_FOUND
                );
            }

            if (!route.getIsRouteLT()) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ROUTE_IS_NOT_LT, ResponseMessageCode.MESSAGE_ROUTE_IS_NOT_LT),
                        HttpStatus.BAD_REQUEST
                );
            }

            var fromRiga = lineService.isFromRiga(stationFromId, stationToId);
            var startStation = stationService.findByIdCached(stationFromId);
            var endStation = stationService.findByIdCached(stationToId);
            var routeStations = route.getStations();
            var routeStationsReversed = new ArrayList<>(routeStations);
            Collections.reverse(routeStationsReversed);

            String startZone;
            if (StringUtils.isNotBlank(startStation.getZone())) {
                if (fromRiga) {
                    if (StringUtils.isNotBlank(startStation.getZone2())) {
                        startZone = startStation.getZone2();
                    } else {
                        startZone = startStation.getZone();
                    }
                } else {
                    startZone = startStation.getZone();
                }
            } else {
                startZone = null;
            }

            String stopZone;
            if (StringUtils.isNotBlank(endStation.getZone())) {
                if (fromRiga) {
                    stopZone = endStation.getZone();
                } else {
                    if (StringUtils.isNotBlank(endStation.getZone2())) {
                        stopZone = endStation.getZone2();
                    } else {
                        stopZone = endStation.getZone();
                    }
                }
            } else {
                stopZone = null;
            }

            RouteStation validStartStation;
            RouteStation validEndStation;
            if (StringUtils.isNotBlank(startZone) && StringUtils.isNotBlank(stopZone)) {
                if (fromRiga) {
                    if (StringUtils.isNotBlank(startStation.getZone2())) {
                        validStartStation = routeStations.stream()
                                .filter(routeStation -> startStation.getZone2().equals(routeStation.getStation().getZone())
                                        || startStation.getZone2().equals(routeStation.getStation().getZone2()))
                                .findFirst().orElseThrow();
                    } else {
                        validStartStation = routeStations.stream()
                                .filter(routeStation -> startStation.getZone().equals(routeStation.getStation().getZone())
                                        || startStation.getZone().equals(routeStation.getStation().getZone2()))
                                .findFirst().orElseThrow();
                    }

                    validEndStation = routeStationsReversed.stream()
                            .filter(routeStation -> endStation.getZone().equals(routeStation.getStation().getZone()))
                            .findFirst().orElseThrow();
                } else {
                    validStartStation = routeStations.stream()
                            .filter(routeStation -> startStation.getZone().equals(routeStation.getStation().getZone()))
                            .findFirst().orElseThrow();

                    if (StringUtils.isNotBlank(endStation.getZone2())) {
                        validEndStation = routeStationsReversed.stream()
                                .filter(routeStation -> endStation.getZone2().equals(routeStation.getStation().getZone())
                                        || endStation.getZone2().equals(routeStation.getStation().getZone2()))
                                .findFirst().orElseThrow();
                    } else {
                        validEndStation = routeStationsReversed.stream()
                                .filter(routeStation -> endStation.getZone().equals(routeStation.getStation().getZone())
                                        || endStation.getZone().equals(routeStation.getStation().getZone2()))
                                .findFirst().orElseThrow();
                    }
                }
            } else {
                validStartStation = routeStations.stream()
                        .filter(routeStation -> startStation.getId().equals(routeStation.getStation().getId()))
                        .findFirst().orElseThrow();
                validEndStation = routeStations.stream()
                        .filter(routeStation -> endStation.getId().equals(routeStation.getStation().getId()))
                        .findFirst().orElseThrow();
            }

            var routeSeat = route.getRouteSeatLT();
            var routeSeatOrders = routeSeat.getRouteSeatOrderLTs();
            var occupied = routeSeatOrders.stream().filter(routeSeatOrder -> {
                var orderStartSeq = routeSeatOrder.getFromSeq();
                var orderEndSeq = routeSeatOrder.getToSeq();
                return (orderStartSeq < validEndStation.getSeq() && orderEndSeq > validStartStation.getSeq());
            }).count();

            if (routeSeat.getTotal() - occupied < 1) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ROUTE_SEAT_UNAVAILABLE, ResponseMessageCode.MESSAGE_ROUTE_SEAT_UNAVAILABLE),
                        HttpStatus.BAD_REQUEST
                );
            }

            var routeSeatOrder = new RouteSeatOrderLT();
            routeSeatOrder.setRouteSeatLT(routeSeat);
            var stationFrom = validStartStation.getStation();
            routeSeatOrder.setStationFrom(stationFrom);
            routeSeatOrder.setStationFromName(stationFrom.getNameLv());
            routeSeatOrder.setFromSeq(validStartStation.getSeq());
            var stationTo = validEndStation.getStation();
            routeSeatOrder.setStationTo(stationTo);
            routeSeatOrder.setStationToName(stationTo.getNameLv());
            routeSeatOrder.setToSeq(validEndStation.getSeq());
            routeSeatOrder.setReservationTill(currentDateTime.plusMinutes(10));
            routeSeatOrder.setPlatform(platform);

            routeSeat.getRouteSeatOrderLTs().add(routeSeatOrder);
            routeSeatOrderLTRepository.save(routeSeatOrder);

            return new ResponseEntity<>(
                    new JsonViewsPublic.RouteSeatReservationLT(routeSeatOrder.getId(), routeSeatOrder.getReservationTill(), ResponseMessageCode.CODE_OK, ResponseMessageCode.MESSAGE_OK),
                    HttpStatus.OK
            );
        } catch (Exception e) {
            LOGGER.debug("Error: ", e);
            return new ResponseEntity<>(
                    new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_INTERNAL_SERVER_ERROR, e.getMessage()),
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    @PostMapping(value = "/routeSeatOccupationLT")
    @Operation(
            summary = "LT reisa vietas ieņemšana"
    )
    public ResponseEntity<?> routeSeatOccupation(@RequestParam(required = false) Long orderId,
                                                 @RequestParam(required = false) String routeNo,
                                                 @RequestParam(required = false) LocalDate routeDate,
                                                 @RequestParam(required = false) Long stationFromId,
                                                 @RequestParam(required = false) Long stationToId,
                                                 @RequestParam boolean sneak,
                                                 @RequestParam Platform platform) {
        try {
            if (sneak) {
                if (StringUtils.isBlank(routeNo)) {
                    return new ResponseEntity<>(
                            new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_WRONG_PARAM_ROUTE_NO, ResponseMessageCode.MESSAGE_WRONG_PARAM_ROUTE_NO),
                            HttpStatus.BAD_REQUEST
                    );
                }

                if (stationFromId == null) {
                    return new ResponseEntity<>(
                            new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_WRONG_PARAM_STATION_FROM_ID, ResponseMessageCode.MESSAGE_WRONG_PARAM_STATION_FROM_ID),
                            HttpStatus.BAD_REQUEST
                    );
                }

                if (stationToId == null) {
                    return new ResponseEntity<>(
                            new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_WRONG_PARAM_STATION_TO_ID, ResponseMessageCode.MESSAGE_WRONG_PARAM_STATION_TO_ID),
                            HttpStatus.BAD_REQUEST
                    );
                }

                var currentDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
                if (routeDate == null) {
                    routeDate = currentDateTime.toLocalDate();
                }

                var route = routeService.findByRouteDateAndNumber(routeDate, routeNo);
                if (route == null) {
                    return new ResponseEntity<>(
                            new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ROUTE_NOT_FOUND, ResponseMessageCode.MESSAGE_ROUTE_NOT_FOUND),
                            HttpStatus.NOT_FOUND
                    );
                }

                if (!route.getIsRouteLT()) {
                    return new ResponseEntity<>(
                            new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ROUTE_IS_NOT_LT, ResponseMessageCode.MESSAGE_ROUTE_IS_NOT_LT),
                            HttpStatus.BAD_REQUEST
                    );
                }

                var fromRiga = lineService.isFromRiga(stationFromId, stationToId);
                var startStation = stationService.findByIdCached(stationFromId);
                var endStation = stationService.findByIdCached(stationToId);
                var routeStations = route.getStations();
                var routeStationsReversed = new ArrayList<>(routeStations);
                Collections.reverse(routeStationsReversed);

                String startZone;
                if (StringUtils.isNotBlank(startStation.getZone())) {
                    if (fromRiga) {
                        if (StringUtils.isNotBlank(startStation.getZone2())) {
                            startZone = startStation.getZone2();
                        } else {
                            startZone = startStation.getZone();
                        }
                    } else {
                        startZone = startStation.getZone();
                    }
                } else {
                    startZone = null;
                }

                String stopZone;
                if (StringUtils.isNotBlank(endStation.getZone())) {
                    if (fromRiga) {
                        stopZone = endStation.getZone();
                    } else {
                        if (StringUtils.isNotBlank(endStation.getZone2())) {
                            stopZone = endStation.getZone2();
                        } else {
                            stopZone = endStation.getZone();
                        }
                    }
                } else {
                    stopZone = null;
                }

                RouteStation validStartStation;
                RouteStation validEndStation;
                if (StringUtils.isNotBlank(startZone) && StringUtils.isNotBlank(stopZone)) {
                    if (fromRiga) {
                        if (StringUtils.isNotBlank(startStation.getZone2())) {
                            validStartStation = routeStations.stream()
                                    .filter(routeStation -> startStation.getZone2().equals(routeStation.getStation().getZone())
                                            || startStation.getZone2().equals(routeStation.getStation().getZone2()))
                                    .findFirst().orElseThrow();
                        } else {
                            validStartStation = routeStations.stream()
                                    .filter(routeStation -> startStation.getZone().equals(routeStation.getStation().getZone())
                                            || startStation.getZone().equals(routeStation.getStation().getZone2()))
                                    .findFirst().orElseThrow();
                        }

                        validEndStation = routeStationsReversed.stream()
                                .filter(routeStation -> endStation.getZone().equals(routeStation.getStation().getZone()))
                                .findFirst().orElseThrow();
                    } else {
                        validStartStation = routeStations.stream()
                                .filter(routeStation -> startStation.getZone().equals(routeStation.getStation().getZone()))
                                .findFirst().orElseThrow();

                        if (StringUtils.isNotBlank(endStation.getZone2())) {
                            validEndStation = routeStationsReversed.stream()
                                    .filter(routeStation -> endStation.getZone2().equals(routeStation.getStation().getZone())
                                            || endStation.getZone2().equals(routeStation.getStation().getZone2()))
                                    .findFirst().orElseThrow();
                        } else {
                            validEndStation = routeStationsReversed.stream()
                                    .filter(routeStation -> endStation.getZone().equals(routeStation.getStation().getZone())
                                            || endStation.getZone().equals(routeStation.getStation().getZone2()))
                                    .findFirst().orElseThrow();
                        }
                    }
                } else {
                    validStartStation = routeStations.stream()
                            .filter(routeStation -> startStation.getId().equals(routeStation.getStation().getId()))
                            .findFirst().orElseThrow();
                    validEndStation = routeStations.stream()
                            .filter(routeStation -> endStation.getId().equals(routeStation.getStation().getId()))
                            .findFirst().orElseThrow();
                }

                var routeSeatOrder = new RouteSeatOrderLT();
                routeSeatOrder.setRouteSeatLT(route.getRouteSeatLT());
                var stationFrom = validStartStation.getStation();
                routeSeatOrder.setStationFrom(stationFrom);
                routeSeatOrder.setStationFromName(stationFrom.getNameLv());
                routeSeatOrder.setFromSeq(validStartStation.getSeq());
                var stationTo = validEndStation.getStation();
                routeSeatOrder.setStationTo(stationTo);
                routeSeatOrder.setStationToName(stationTo.getNameLv());
                routeSeatOrder.setToSeq(validEndStation.getSeq());
                routeSeatOrder.setReservationTill(null);
                routeSeatOrder.setPlatform(platform);

                route.getRouteSeatLT().getRouteSeatOrderLTs().add(routeSeatOrder);
                routeSeatOrderLTRepository.save(routeSeatOrder);

                return new ResponseEntity<>(
                        new JsonViewsPublic.RouteSeatOccupationLT(routeSeatOrder.getId(), ResponseMessageCode.CODE_OK, ResponseMessageCode.MESSAGE_OK),
                        HttpStatus.OK
                );
            }

            if (orderId == null) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_WRONG_PARAM_ORDER_ID, ResponseMessageCode.MESSAGE_WRONG_PARAM_ORDER_ID),
                        HttpStatus.BAD_REQUEST
                );
            }

            var order = routeSeatOrderLTRepository.findByIdAndPlatform(orderId, platform);
            if (order == null) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ORDER_NOT_FOUND, ResponseMessageCode.MESSAGE_ORDER_NOT_FOUND),
                        HttpStatus.NOT_FOUND
                );
            }

            order.setReservationTill(null);
            routeSeatOrderLTRepository.save(order);
            return new ResponseEntity<>(
                    new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_OK, ResponseMessageCode.MESSAGE_OK),
                    HttpStatus.OK
            );
        } catch (Exception e) {
            LOGGER.debug("Error: ", e);
            return new ResponseEntity<>(
                    new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_INTERNAL_SERVER_ERROR, e.getMessage()),
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    @GetMapping("/getRouteSeatOrdersLT")
    public ResponseEntity<?> getRouteSeatOrdersLT(@RequestParam String routeNo,
                                                  @RequestParam LocalDate routeDate) {
        try {
            var result = new ArrayList<JsonViewsPublic.RouteSeatOrderLT>();

            var orders = routeSeatOrderLTRepository.findByRouteDateAndRouteNumber(routeDate, routeNo);
            if (orders.isEmpty()) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ORDERS_NOT_FOUND, ResponseMessageCode.MESSAGE_ORDERS_NOT_FOUND),
                        HttpStatus.NOT_FOUND
                );
            }

            orders.forEach(order -> result.add(new JsonViewsPublic.RouteSeatOrderLT(order)));

            return new ResponseEntity<>(
                    result,
                    HttpStatus.OK
            );
        } catch (Exception e) {
            LOGGER.debug("Error: ", e);
            return new ResponseEntity<>(
                    new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_INTERNAL_SERVER_ERROR, e.getMessage()),
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    @PostMapping(value = "/cancelRouteSeatProcedureLT")
    @Operation(
            summary = "LT reisa vietas atcelšana"
    )
    public ResponseEntity<?> cancelRouteSeatProcedure(@RequestParam Long orderId, @RequestParam Platform platform) {
        try {
            var order = routeSeatOrderLTRepository.findByIdAndPlatform(orderId, platform);
            if (order == null) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ORDER_NOT_FOUND, ResponseMessageCode.MESSAGE_ORDER_NOT_FOUND),
                        HttpStatus.NOT_FOUND
                );
            }

            routeService.deleteRouteSeatOrderLT(order.getId(), platform);
            return new ResponseEntity<>(
                    new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_OK, ResponseMessageCode.MESSAGE_OK),
                    HttpStatus.OK
            );
        } catch (Exception e) {
            LOGGER.debug("Error: ", e);
            return new ResponseEntity<>(
                    new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_INTERNAL_SERVER_ERROR, e.getMessage()),
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    @PostMapping(value = "/extendRouteSeatReservationLT")
    @Operation(
            summary = "LT reisa vietas rezervācijas pagarināšana"
    )
    public ResponseEntity<?> extendRouteSeatReservation(@RequestParam Long orderId, @RequestParam Integer extendBy) {
        try {
            var order = routeSeatOrderLTRepository.findById(orderId);
            if (order.isEmpty()) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ORDER_NOT_FOUND, ResponseMessageCode.MESSAGE_ORDER_NOT_FOUND),
                        HttpStatus.NOT_FOUND
                );
            }

            if (order.get().getReservationTill() == null) {
                return new ResponseEntity<>(
                        new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_ROUTE_SEAT_ALREADY_OCCUPIED, ResponseMessageCode.MESSAGE_ROUTE_SEAT_ALREADY_OCCUPIED),
                        HttpStatus.BAD_REQUEST
                );
            }

            order.get().setReservationTill(order.get().getReservationTill().plusMinutes(extendBy));
            routeSeatOrderLTRepository.save(order.get());
            return new ResponseEntity<>(
                    new JsonViewsPublic.RouteSeatReservationLT(order.get().getId(), order.get().getReservationTill(), ResponseMessageCode.CODE_OK, ResponseMessageCode.MESSAGE_OK),
                    HttpStatus.OK
            );
        } catch (Exception e) {
            LOGGER.debug("Error: ", e);
            return new ResponseEntity<>(
                    new JsonViewsPublic.ResponseMessageAnswer(ResponseMessageCode.CODE_INTERNAL_SERVER_ERROR, e.getMessage()),
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

}
