package bi.lv.pv.service;

import bi.lv.pv.model.JsonViews;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.line.LineStations;
import bi.lv.pv.model.priceMatrix.Price;
import bi.lv.pv.model.priceMatrix.PriceMatrix;
import bi.lv.pv.model.route.Route;
import bi.lv.pv.model.route.RouteDiscount;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.model.station.StationZone;
import bi.lv.pv.model.ticketType.FamilyType;
import bi.lv.pv.model.ticketType.TicketSpecialType;
import bi.lv.pv.model.ticketType.TicketSubType;
import bi.lv.pv.model.ticketType.TicketType;
import bi.lv.pv.repository.PriceMatrixRepository;
import com.google.common.collect.ImmutableMap;
import com.google.common.util.concurrent.AtomicDouble;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class PriceMatrixService extends BaseService<PriceMatrix, PriceMatrixRepository>{

    @Autowired
    private LineService lineService;

    public PriceMatrixService(){
        super(PriceMatrix.class, new ImmutableMap.Builder<String, SearchMapping<PriceMatrix>>()
                .put("name", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("name")), "%" + value.toLowerCase() + "%"))
                .build());
    }

    public Iterable<PriceMatrix> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<PriceMatrix> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    public JsonViews.PriceMatrix getPriceMatrix(Long priceMatrixId, Long lineId){
        List<List<Price>> result = new ArrayList<>();
        Line line = lineService.get(lineId);
        List<Station> stations = line.getLineStations().stream().map(LineStations::getStation).toList();
        List<Price> prices = repository.getByFromStationInAndToStationIn(priceMatrixId, stations, stations);

        for (Station toStation : stations){
            List<Price> row = new ArrayList<>();

            for (Station fromStation : stations.subList(0, stations.indexOf(toStation))){
                Price price = prices.stream().filter(pr -> pr.getFromStation() == fromStation && pr.getToStation() == toStation).findAny().orElse(new Price(fromStation, toStation));
                row.add(price);
            }

            result.add(row);
        }

        return new JsonViews.PriceMatrix(stations, result);
    }

    public Price getPricesBetweenStations(Long fromStationId, Long toStationId) {
        var price = repository.getByFromStationIdAndToStationId(fromStationId, toStationId);
        if (price == null) {
            price = repository.getByFromStationIdAndToStationId(toStationId, fromStationId); // invert
        }

        return price;
    }

    public Double getPriceByZones(Station startStation, Station endStation, Station startStation2, Station endStation2){
        // calculate zones
        Integer fromZones = Math.abs(StationZone.valueOf(startStation.getZone()).getValue() - StationZone.valueOf(endStation.getZone()).getValue()) + 1;
        Integer toZones = Math.abs(StationZone.valueOf(startStation2.getZone()).getValue() - StationZone.valueOf(endStation2.getZone()).getValue()) + 1;

        int totalZonesCount = fromZones + toZones;
        List<Double> zonesPrices = new ArrayList<>();

        for (int i = 0; i < totalZonesCount; i++){
            if (zonesPrices.size() == 0)
                zonesPrices.add(0.9);
            else if (zonesPrices.size() == 1 || zonesPrices.size() == 2)
                zonesPrices.add(0.6);
            else
                zonesPrices.add(0.5);
        }

        return zonesPrices.stream().mapToDouble(Double::doubleValue).sum();
    }

    public Price getPricesBetweenStations(Station startStation, Station endStation) throws Exception {
        var price = getPricesBetweenStations(startStation.getId(), endStation.getId());
        if (price == null || price.getPrice() == 0.) {
            throw new Exception("Price between stations " + startStation.getId() + " and " + endStation.getId() + " not specified");
        }
        return price;
    }

    public Price getPricesBetweenStations(Route route, Station startStation, Station endStation) throws Exception {
        checkStationsInRoute(route, startStation, endStation);

        Price price = getPricesBetweenStations(startStation.getId(), endStation.getId());
        if (price == null || price.getPrice() == 0.)
            throw new Exception("Price between stations " + startStation.getId() + " and " + endStation.getId() + " not specified");

        return price;
    }

    private void checkStationsInRoute(Route route, Station startStation, Station endStation) throws Exception {
        List<Long> routeStationsIds = route.getStations().stream().map(routeStation -> routeStation.getStation().getId()).toList();
        if (!routeStationsIds.contains(startStation.getId()))
            throw new Exception("No station " + startStation.getId() + " in the route " + route.getId());

        if (!routeStationsIds.contains(endStation.getId()))
            throw new Exception("No station " + endStation.getId() + " in the route " + route.getId());
    }

    public void getPriceBetweenStationsByZones(String startStationZone, String endStationZone, List<Double> prices, boolean isFirstTicket) {
        if (isFirstTicket) {
            prices.add(1.5);
        }

        var zonesCount = Math.abs(StationZone.valueOf(startStationZone).getValue() - StationZone.valueOf(endStationZone).getValue());
        for (var i = 0; i < zonesCount; i++) {
            prices.add(0.5);
        }
    }

    public void getRouteFinalPrices(Route route, TicketType ticketType,
                                    AtomicDouble discount, AtomicDouble finalDiscount, AtomicInteger numberOfDays,
                                    Double firstHalfPrice, Double firstPreSurcharge, Double firstPostSurcharge,
                                    Double secondHalfPrice, Double secondPreSurcharge,
                                    boolean applyWebDiscount, boolean isSecondRoute,
                                    AtomicDouble price, AtomicDouble finalPrice) {
        var priceWithoutDiscount = BigDecimal.valueOf(firstHalfPrice);
        var resultPrice = priceWithoutDiscount;
        var secondResultPrice = secondHalfPrice != null ? BigDecimal.valueOf(secondHalfPrice) : BigDecimal.ZERO;
        var webDiscount = BigDecimal.ZERO;
        var fullWebDiscount = BigDecimal.ZERO;


        if (TicketSubType.Standard.equals(ticketType.getType())) {
            if (!ticketType.getIsBaggage()) {
                // apply preSurcharges
                resultPrice = resultPrice.add(BigDecimal.valueOf(firstPreSurcharge));
                secondResultPrice = secondResultPrice.add(secondPreSurcharge != null ? BigDecimal.valueOf(secondPreSurcharge) : BigDecimal.ZERO);

                if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            secondResultPrice = secondResultPrice.subtract(discountAmount);

                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            secondResultPrice = secondResultPrice.subtract(discountAmount);

                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            secondResultPrice = secondResultPrice.subtract(discountAmount);

                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount on web-side
                        finalDiscount.set(webDiscount.doubleValue());
                    }
                } else {
                    BigDecimal discountAmount;
                    double routeDiscount = route.getDiscounts().stream().map(RouteDiscount::getPercents).reduce(0d, Double::sum);

                    // apply route discount
                    if (!isSecondRoute) {
                        fullWebDiscount = fullWebDiscount.add(BigDecimal.valueOf(routeDiscount));
                        discountAmount = resultPrice.multiply(BigDecimal.valueOf(routeDiscount)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount
                        fullWebDiscount = fullWebDiscount.add(webDiscount);
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                }

                // apply postSurcharges
                resultPrice = resultPrice.add(BigDecimal.valueOf(firstPostSurcharge));
            } else {
                if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                }

                var discountAmount = resultPrice.multiply(BigDecimal.valueOf(ticketType.getDiscount())).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                resultPrice = resultPrice.subtract(discountAmount);
                priceWithoutDiscount = priceWithoutDiscount.subtract(discountAmount);

                if (applyWebDiscount) {
                    if (secondHalfPrice != null) {
                        discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(ticketType.getDiscount())).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        secondResultPrice = secondResultPrice.subtract(discountAmount);

                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                    } else {
                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                    }

                    // apply web discount
                    discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                }
            }
        } else if (TicketSubType.Time.equals(ticketType.getType())) {
            if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                resultPrice = resultPrice.subtract(discountAmount);
            } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                resultPrice = resultPrice.subtract(discountAmount);
            } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                resultPrice = resultPrice.subtract(discountAmount);
            }

            numberOfDays.set(ticketType.getNumberOfDays());

            var koef = ticketType.getNumberOfTrips();
            if (koef != null && koef > 0.) {
                resultPrice = resultPrice.multiply(BigDecimal.valueOf(koef));
            }
        } else if (TicketSubType.Special.equals(ticketType.getType())) {
            if (TicketSpecialType.Riga.equals(ticketType.getSpecialType())) {

                //TODO

            } else if (TicketSpecialType.Jurmala.equals(ticketType.getSpecialType())) {
                // apply preSurcharges
                resultPrice = resultPrice.add(BigDecimal.valueOf(firstPreSurcharge));

                if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount && !isSecondRoute) {
                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount && !isSecondRoute) {
                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);

                    if (applyWebDiscount && !isSecondRoute) {
                        webDiscount = webDiscount.add(BigDecimal.valueOf(
                                Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                } else {
                    BigDecimal discountAmount;
                    var routeDiscount = 15d;

                    // apply route discount
                    if (!isSecondRoute) {
                        fullWebDiscount = fullWebDiscount.add(BigDecimal.valueOf(routeDiscount));
                        discountAmount = resultPrice.multiply(BigDecimal.valueOf(routeDiscount)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                }

                // apply postSurcharges
                priceWithoutDiscount = resultPrice.add(BigDecimal.valueOf(firstPostSurcharge));
                resultPrice = BigDecimal.ZERO;
            } else if (TicketSpecialType.Lietuva.equals(ticketType.getSpecialType())) {
                if (!ticketType.getIsBaggage()) {
                    // apply preSurcharges
                    resultPrice = resultPrice.add(BigDecimal.valueOf(firstPreSurcharge));
                    secondResultPrice = secondResultPrice.add(secondPreSurcharge != null ? BigDecimal.valueOf(secondPreSurcharge) : BigDecimal.ZERO);

                    if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);

                        if (applyWebDiscount) {
                            if (secondHalfPrice != null) {
                                discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                                secondResultPrice = secondResultPrice.subtract(discountAmount);

                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            } else {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            }

                            // apply web discount
                            discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }
                    } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);

                        if (applyWebDiscount) {
                            if (secondHalfPrice != null) {
                                discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                                secondResultPrice = secondResultPrice.subtract(discountAmount);

                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            } else {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            }

                            // apply web discount
                            discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }
                    } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);

                        if (applyWebDiscount) {
                            if (secondHalfPrice != null) {
                                discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                                secondResultPrice = secondResultPrice.subtract(discountAmount);

                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            } else {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            }

                            // apply web discount
                            discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }
                    } else {
                        BigDecimal discountAmount;
                        double routeDiscount = route.getDiscounts().stream().map(RouteDiscount::getPercents).reduce(0d, Double::sum);

                        // apply route discount
                        if (!isSecondRoute) {
                            fullWebDiscount = fullWebDiscount.add(BigDecimal.valueOf(routeDiscount));
                            discountAmount = resultPrice.multiply(BigDecimal.valueOf(routeDiscount)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }

                        if (applyWebDiscount) {
                            if (secondHalfPrice != null) {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            } else {
                                webDiscount = webDiscount.add(BigDecimal.valueOf(
                                        Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                            }

                            // apply web discount
                            fullWebDiscount = fullWebDiscount.add(webDiscount);
                            discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            resultPrice = resultPrice.subtract(discountAmount);
                        }
                    }

                    // apply postSurcharges
                    resultPrice = resultPrice.add(BigDecimal.valueOf(firstPostSurcharge));
                } else {
                    if (FamilyType.Family50.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(50)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    } else if (FamilyType.Family90.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(90)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    } else if (FamilyType.Family40.equals(ticketType.getFamilyDiscountType())) {
                        var discountAmount = resultPrice.multiply(BigDecimal.valueOf(40)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }

                    var discountAmount = resultPrice.multiply(BigDecimal.valueOf(ticketType.getDiscount())).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                    resultPrice = resultPrice.subtract(discountAmount);
                    priceWithoutDiscount = priceWithoutDiscount.subtract(discountAmount);

                    if (applyWebDiscount) {
                        if (secondHalfPrice != null) {
                            discountAmount = secondResultPrice.multiply(BigDecimal.valueOf(ticketType.getDiscount())).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                            secondResultPrice = secondResultPrice.subtract(discountAmount);

                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.add(secondResultPrice).doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        } else {
                            webDiscount = webDiscount.add(BigDecimal.valueOf(
                                    Price.STANDARD_PRICE > resultPrice.doubleValue() ? ticketType.getDiscountForBelowStandardPrice() : ticketType.getDiscountForAboveStandardPrice()));
                        }

                        // apply web discount
                        discountAmount = resultPrice.multiply(webDiscount).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
                        resultPrice = resultPrice.subtract(discountAmount);
                    }
                }
            }
        }


        if (discount != null) {
            discount.set(fullWebDiscount.doubleValue());
        }

        if (price != null) {
            if (TicketSubType.Standard.equals(ticketType.getType())) {
                if (firstPreSurcharge != null) {
                    priceWithoutDiscount = priceWithoutDiscount.add(BigDecimal.valueOf(firstPreSurcharge));
                }

                if (firstPostSurcharge != null) {
                    priceWithoutDiscount = priceWithoutDiscount.add(BigDecimal.valueOf(firstPostSurcharge));
                }
            }
            price.set(priceWithoutDiscount.doubleValue());
        }

        finalPrice.set(resultPrice.doubleValue());
    }
}
