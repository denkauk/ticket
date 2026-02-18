package bi.lv.pv.model.rest;

import bi.lv.pv.model.ZoneTariff;
import bi.lv.pv.model.route.RouteReplacement;
import bi.lv.pv.model.route.RouteSurcharge;
import bi.lv.pv.model.routePlan.RouteClass;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.model.station.StationType;
import bi.lv.pv.model.ticket.*;
import bi.lv.pv.model.ticketRegulation.TicketRegulation;
import bi.lv.pv.model.ticketType.FamilyType;
import bi.lv.pv.model.ticketType.TicketSpecialType;
import bi.lv.pv.model.ticketType.TicketSubType;
import bi.lv.pv.model.train.CompositionType;
import bi.lv.pv.model.train.TrainType;
import com.fasterxml.jackson.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class JsonViewsPublic {

    @JsonView(AllStationsWrapper.class)
    @Getter
    public static class AllStationsWrapper {
        private final AllStations data;

        public AllStationsWrapper(Iterable<bi.lv.pv.model.station.Station> stations){
            this.data = new AllStations(stations);
        }

        @Getter
        public static class AllStations {
            private final List<Station> stations = new ArrayList<>();

            public AllStations(Iterable<bi.lv.pv.model.station.Station> stations){
                stations.forEach(station -> this.stations.add(new Station(station)));
            }
        }

        @Getter
        public static class Station {
            @JsonProperty("stop_id")
            private final Long stopId;
            private final Boolean station;
            private final String zone;
            private final String zone2;
            private final String intermediateZone1;
            private final String intermediateZone2;
            private final String name;
            private final String nameEng;
            private final GPS gps;

            @JsonProperty("line_id")
            private final List<Line> lines = new ArrayList<>();

            public Station(bi.lv.pv.model.station.Station station){
                this.stopId = station.getId();
                this.zone = station.getZone();
                this.zone2 = station.getZone2();
                this.intermediateZone1 = station.getIntermediateZone1();
                this.intermediateZone2 = station.getIntermediateZone2();
                this.name = station.getNameLv();
                this.nameEng = station.getNameEng();
                this.station = StationType.Station == station.getType();
                this.gps = new GPS(station.getLongitude(), station.getLatitude());
                station.getLineStations().forEach(lineStations -> this.lines.add(new Line(lineStations.getLine().getId())));
            }
        }

        @AllArgsConstructor
        @Getter
        public static class GPS {
            @JsonProperty("long")
            private final String longitude;
            @JsonProperty("lat")
            private final String latitude;
        }

        @AllArgsConstructor
        @Getter
        public static class Line {
            @JsonProperty("line_id")
            private Long id;
        }
    }

    @JsonView(Stop.class)
    @Getter
    public static class Stop {
        @JsonProperty("id_stop")
        private Long stopId;
        private String name;
        private String nameEng;
        private String zone;
        private String zone2;
        private String gps;

        public Stop(){ }

        public Stop(bi.lv.pv.model.station.Station station){
            this.stopId = station.getId();
            this.name = station.getNameLv();
            this.nameEng = station.getNameEng();
            this.zone = station.getZone();
            this.zone2 = station.getZone2();

            final String longitude = StringUtils.defaultIfBlank(station.getLongitude(), "");
            final String latitude = StringUtils.defaultIfBlank(station.getLatitude(), "");
            this.gps = latitude.concat(",").concat(longitude);
        }
    }

    @JsonView(DistributionStation.class)
    @Getter
    @NoArgsConstructor
    public static class DistributionStation {
        private Long stopId;
        private String distributionId;
        private String elronId;
        private String country;
        private String nameLv;
        private String nameEn;
        private String nameOriginal;
        private Long viviStationId;

        public DistributionStation(bi.lv.pv.model.distributionStation.DistributionStation station) {
            this.stopId = station.getId();
            this.distributionId = station.getDistributionId();
            this.elronId = station.getElronId();
            this.country = station.getCountry().name();
            this.nameLv = station.getNameLv();
            this.nameEn = station.getNameEn();
            this.nameOriginal = station.getNameOriginal();
            this.viviStationId = station.getStation() != null ? station.getStation().getId() : null;
        }
    }

    @JsonView(Lines.class)
    @Getter
    public static class Lines {
        private final List<Line> lines = new ArrayList<>();

        public Lines(Iterable<bi.lv.pv.model.line.Line> lines){
            lines.forEach(line -> this.lines.add(new Line(line)));
        }

        @Getter
        private static class Line {
            private final Long lineId;
            private final String color;
            private final String nameLv;
            private final String nameEng;
            private final String name2Lv;
            private final String name2Eng;
            private final ArrayList<Station> stations = new ArrayList<>();

            public Line(bi.lv.pv.model.line.Line line){
                this.lineId = line.getId();
                this.color = line.getColorHexCode();
                this.nameLv = line.getNameLv();
                this.nameEng = line.getNameEng();
                this.name2Lv = line.getName2Lv();
                this.name2Eng = line.getName2Eng();
                line.getLineStations().forEach(lineStations -> stations.add(new Station(lineStations.getStation().getId())));
            }
        }

        @AllArgsConstructor
        @Getter
        public static class Station {
            @JsonProperty("stop_id")
            private Long id;
        }
    }

    @JsonView(RouteStation.class)
    @Getter
    public static class RouteStation {
        @JsonProperty("id_stop")
        private Long id;
        private String name;
        private String zone;
        private String zone2;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime arrival;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime departure;
        @JsonProperty("departure_datetime")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime departureDatetime;

        public RouteStation(bi.lv.pv.model.route.RouteStation tripStation, LocalDate tripStationDate){
            this.id = tripStation.getStation().getId();
            this.name = tripStation.getStation().getNameLv();
            this.zone = tripStation.getStation().getZone();
            this.zone2 = tripStation.getStation().getZone2();
            this.arrival = tripStation.getTimeFrom();
            this.departure = tripStation.getTimeTo();
            this.departureDatetime = LocalDateTime.of(tripStationDate, tripStation.getTimeTo());
        }
    }

    @JsonView(RouteTrain.class)
    @Getter
    public static class RouteTrain {
        private static final HashMap<TrainType, String> FUEL_TYPE_MAP;
        static {
            FUEL_TYPE_MAP = new HashMap<>();
            FUEL_TYPE_MAP.put(TrainType.Diesel, "D");
            FUEL_TYPE_MAP.put(TrainType.Electric, "E");
        }
        private static final HashMap<String, String> DAYS_OF_WEEK = new HashMap<>(Map.of(
                "1234567", "E",
                "12345", "A",
                "67", "H"
        ));

        private Long scheduleId;
        private String name;
        private Long startStopId;
        private Long endStopId;
        private String train;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime departure;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime arrival;
        @JsonProperty("inroadtime")
        private Long inRoadTime;
        private String fuelType;
        private String daysType;
        private String days;
        private Integer comfort;
        @JsonProperty("extra_charge")
        private Double extraCharge;
        private Integer bus;
        private String flightClass;
        private String routeNo;
        private Integer seatCount;
        private Integer quotaCount;
        private Integer standingCount;
        private Integer luggageCount;
        private Integer bicycleCount;
        @JsonProperty("disallow_tickets")
        private Boolean disallowTickets;
        private List<RouteTrainTrainChange> changes = new ArrayList<>();

        public RouteTrain(bi.lv.pv.model.route.Route route){
            this.scheduleId = route.getId();
            this.name = route.getStationFrom().getNameLv() + " - " + route.getStationTo().getNameLv();
            this.startStopId = route.getStationFrom().getId();
            this.endStopId = route.getStationTo().getId();
            this.train = route.getNumber();
            this.departure = route.getRouteTime();
            this.arrival = route.getStations().get(route.getStations().size() - 1).getTimeFrom();
            this.inRoadTime = ChronoUnit.MINUTES.between(route.getStations().get(0).getTimeFrom(), route.getStations().get(route.getStations().size() - 1).getTimeFrom());
            this.fuelType = FUEL_TYPE_MAP.get(route.getPlannedTrain().getType());
            if (route.getRoutePlan() == null) {
                this.daysType = "L";
            } else {
                var weekOfDays = String.join("", route.getRoutePlan().getDaysOfWeek()
                        .stream()
                        .map(dayOfWeek -> String.valueOf(dayOfWeek.getValue()))
                        .toList());
                var daysType = DAYS_OF_WEEK.get(weekOfDays);
                this.daysType = daysType != null ? daysType : "W";
            }
            if (this.daysType.equals("W")) {
                this.days = String.join("", route.getRoutePlan().getDaysOfWeek()
                        .stream()
                        .map(dayOfWeek -> dayOfWeek.plus(1).getValue())
                        .sorted()
                        .map(String::valueOf)
                        .toList());
            } else if (this.daysType.equals("L")) {
                this.days = route.getRouteDate().toString().replaceAll("-", "");
            } else {
                this.days = null;
            }
            this.comfort = route.getRouteClass() == RouteClass.A ? 1 : 0;
            this.extraCharge = route.calcSurcharge(route, route.getStationFrom().getId());
            this.bus = route.getIsBus() ? 1 : 0;
            this.flightClass = route.getRouteClass().name();
            this.routeNo = route.getStationFrom().getId() + "-" + route.getStationTo().getId() + "-V";
            this.seatCount = route.getPlannedTrain().getSeatPlacesCount();
            this.quotaCount = route.getRouteSeatLT().getTotal();
            this.standingCount = route.getPlannedTrain().getStandingPlacesCount();
            this.luggageCount = route.getPlannedTrain().getLuggageCount();
            this.bicycleCount = route.getPlannedTrain().getBicycleCount();
            this.disallowTickets = route.getRouteClass() == RouteClass.A;
            route.getReplacements().forEach(change -> this.changes.add(new RouteTrainTrainChange(change)));
        }

        @Getter
        @Setter
        public static class RouteTrainTrainChange {
            private String type;
            private String action;
            private String fuel;
            private Long fromStopId;
            private Long toStopId;

            public RouteTrainTrainChange(RouteReplacement change) {
                this.fromStopId = change.getFromStation().getId();
                this.toStopId = change.getToStation().getId();
                this.type = change.getType();
                this.action = change.getAction();
                this.fuel = change.getFuel();
            }
        }
    }

    @JsonView(RoutePriceList.class)
    @Getter
    public static class RoutePriceList {
        private Long scheduleId;
        private String name;
        private Long startStopId;
        private Long endStopId;
        private String train;
        @JsonProperty("tariftype")
        private String tariffType;
        private List<RouteTrip> route = new ArrayList<>();

        public RoutePriceList(bi.lv.pv.model.route.Route route, Double discount, Double surcharge) {
            this.scheduleId = route.getId();
            this.name = route.getStationFrom().getNameLv() + " - " + route.getStationTo().getNameLv();
            this.startStopId = route.getStationFrom().getId();
            this.endStopId = route.getStationTo().getId();
            this.train = route.getPlannedTrain().getNumber();
            if (discount != 0) {
                this.tariffType = "M704";
            } else if (surcharge != 0) {
                this.tariffType = "M703";
            } else {
                this.tariffType = "M701";
            }
        }

        @Getter
        public static class RouteTrip {
            private Long fromStopId;
            private String fromZone;
            private String fromZone2;
            private Long toStopId;
            private String toZone;
            private String toZone2;
            private Double price;

            public RouteTrip(Station fromStation, Station toStation, Double price) {
                this.fromStopId = fromStation.getId();
                this.fromZone = fromStation.getZone();
                this.fromZone2 = fromStation.getZone2();
                this.toStopId = toStation.getId();
                this.toZone = toStation.getZone();
                this.toZone2 = toStation.getZone2();
                this.price = price;
            }
        }
    }

    @JsonView(Trip.class)
    @Getter
    @NoArgsConstructor
    public static class Trip {
        @JsonProperty("sellerId")
        private Long sellerId;
        @JsonProperty("clientId")
        private Long clientId;
        @JsonProperty("cardNo")
        private String cardNo;
        @JsonProperty("tripRefId")
        private Long tripRefId;
        @JsonProperty("tickets")
        private final List<Ticket> tickets = new ArrayList<>();

        public Trip(bi.lv.pv.model.ticket.Trip trip) {
            this.clientId = trip.getOrder().getClientId();
            this.tripRefId = trip.getTripRefId();

            trip.getTickets().forEach(ticket -> tickets.add(new Ticket(ticket)));
        }

        @Getter
        @NoArgsConstructor
        public static class Ticket {
            private String ticketCode;
            private Long startStopId;
            private Long endStopId;
            private String fromZone;
            private String toZone;
            private Long zoneTariffId;
            private Long routeId;
            private Long additionalRouteId;
            private String intermediateZone;
            private Long lineId;
            private Boolean fromRiga;
            private Long validFromStopId;
            private Long validToStopId;
            @JsonProperty("ticketRefId")
            private Long ticketRefId;
            private String ticketName;
            private Long ticketTypeId;
            private Long eksTicketTypeId;
            private Integer codeType;
            private Double price;
            private Boolean roundTrip;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
            private LocalDateTime startDateTime;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
            private LocalDateTime expirationDateTime;

            public Ticket(bi.lv.pv.model.ticket.Ticket ticket) {
                if (ticket.getTicketType().getSpecialType() == TicketSpecialType.Riga) {
                    this.ticketCode = ticket.getCode();
                    this.ticketRefId = ticket.getTicketRefId() != null ? Long.parseLong(ticket.getTicketRefId().substring(1)) : null;
                    this.ticketName = ticket.getName();
                    this.ticketTypeId = ticket.getTicketType().getId();
                    this.codeType = ticket.getCodeType() != null ? Math.toIntExact(ticket.getCodeType()) : null;
                    this.price = ticket.getPrice();
                } else {
                    this.ticketCode = ticket.getCode();
                    this.startStopId = ticket.getStartStation().getId();
                    this.endStopId = ticket.getStopStation().getId();
                    this.fromZone = ticket.getStartStation().getZone();
                    this.toZone = ticket.getStopStation().getZone();
                    this.zoneTariffId = ticket.getZoneTariff() != null ? ticket.getZoneTariff().getId() : null;
                    this.intermediateZone = ticket.getIntermediateZone();
                    this.validFromStopId = ticket.getValidFromStation().getId();
                    this.validToStopId = ticket.getValidToStation().getId();
                    this.routeId = ticket.getRoute() != null ? ticket.getRoute().getId() : null;
                    this.additionalRouteId = ticket.getAdditionalRoute() != null ? ticket.getAdditionalRoute().getId() : null;
                    this.lineId = ticket.getLine().getId();
                    this.fromRiga = ticket.getFromRiga();
                    this.ticketRefId = ticket.getTicketRefId() != null ? Long.parseLong(ticket.getTicketRefId().substring(1)) : null;
                    this.ticketName = ticket.getName();
                    this.ticketTypeId = ticket.getTicketType().getId();
                    this.eksTicketTypeId = ticket.getTicketType().getEksTicketType().getId();
                    this.codeType = ticket.getCodeType() != null ? Math.toIntExact(ticket.getCodeType()) : null;
                    this.price = ticket.getPrice();
                    this.roundTrip = ticket.getIsRoundTrip();
                    this.startDateTime = ticket.getStartDateTime();
                    this.expirationDateTime = ticket.getExpirationDateTime();
                }
            }
        }
    }

    @JsonView(TripAnswerWrapper.class)
    @Getter
    @Setter
    public static class TripAnswerWrapper {
        private List<TripAnswer> trips = new ArrayList<>();

        @JsonView(TripAnswer.class)
        @Getter
        @Setter
        public static class TripAnswer {
            private String status;
            @JsonProperty("tripId")
            private Long tripId;
            @JsonProperty("tickets")
            private final List<TicketAnswer> tickets = new ArrayList<>();

            @JsonView(TicketAnswer.class)
            @Getter
            @Setter
            @NoArgsConstructor
        public static class TicketAnswer {
                private Long ticketId;
                private String ticketCode;
                private Long startStopId;
                private Long endStopId;
                private String fromZone;
                private String toZone;
                private Long zoneTariffId;
                private Long routeId;
                private Long additionalRouteId;
                private String intermediateZone;
                private Long lineId;
                private Boolean fromRiga;
                private Long validFromStopId;
                private Long validToStopId;
                @JsonProperty("ticketRefId")
                private Long ticketRefId;
                private String ticketName;
                private Long ticketTypeId;
                private Long eksTicketTypeId;
                private Integer codeType;
                private Double price;
                private Boolean roundTrip;
                @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
                private LocalDateTime startDateTime;
                @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
                private LocalDateTime expirationDateTime;

                public TicketAnswer(String code, Ticket ticket) {
                    if (ticket.getTicketType().getSpecialType() == TicketSpecialType.Riga && ticket.getType() == ViviType.RS) {
                        this.ticketId = ticket.getId();
                        this.ticketCode = code;
                        this.ticketRefId = ticket.getTicketRefId() != null ? Long.parseLong(ticket.getTicketRefId().substring(1)) : null;
                        this.ticketName = ticket.getName();
                        this.ticketTypeId = ticket.getTicketType().getId();
                        this.codeType = ticket.getCodeType() != null ? Math.toIntExact(ticket.getCodeType()) : null;
                        this.price = ticket.getPrice();
                        this.startDateTime = ticket.getStartDateTime();
                        this.expirationDateTime = ticket.getExpirationDateTime();
                    } else {
                        this.ticketId = ticket.getId();
                        this.ticketCode = code;
                        this.startStopId = ticket.getStartStation().getId();
                        this.endStopId = ticket.getStopStation().getId();
                        this.fromZone = ticket.getStartStation().getZone();
                        this.toZone = ticket.getStopStation().getZone();
                        this.zoneTariffId = ticket.getZoneTariff() != null ? ticket.getZoneTariff().getId() : null;
                        this.intermediateZone = ticket.getIntermediateZone();
                        this.validFromStopId = ticket.getValidFromStation().getId();
                        this.validToStopId = ticket.getValidToStation().getId();
                        this.routeId = ticket.getRoute() != null ? ticket.getRoute().getId() : null;
                        this.additionalRouteId = ticket.getAdditionalRoute() != null ? ticket.getAdditionalRoute().getId() : null;
                        this.lineId = ticket.getLine().getId();
                        this.fromRiga = ticket.getFromRiga();
                        this.ticketRefId = ticket.getTicketRefId() != null ? Long.parseLong(ticket.getTicketRefId().substring(1)) : null;
                        this.ticketName = ticket.getName();
                        this.ticketTypeId = ticket.getTicketType().getId();
                        this.eksTicketTypeId = ticket.getTicketType().getEksTicketType() != null ? ticket.getTicketType().getEksTicketType().getId() : null;
                        this.codeType = ticket.getCodeType() != null ? Math.toIntExact(ticket.getCodeType()) : null;
                        this.price = ticket.getPrice();
                        this.roundTrip = ticket.getIsRoundTrip();
                        this.startDateTime = ticket.getStartDateTime();
                        this.expirationDateTime = ticket.getExpirationDateTime();
                    }
                }
            }
        }
    }

    @JsonView(TripCancellationRequest.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    @Getter
    @Setter
    public static class TripCancellationRequest {
        @JsonProperty("tripId")
        @JsonAlias({"trip_id"})
        private Long tripId;

        @JsonProperty("refundTickets")
        @JsonAlias({"tickets", "refunds"})
        private List<RefundTicketEntry> refundTickets = new ArrayList<>();

        @JsonView(RefundTicketEntry.class)
        @JsonIgnoreProperties(ignoreUnknown = true)
        @Getter
        @Setter
        public static class RefundTicketEntry {
            @JsonProperty("ticketRefId")
            @JsonAlias({"ticket_ref_id"})
            private String ticketRefId;

            @JsonProperty("refundAmount")
            @JsonAlias({"refund_amount"})
            private Double refundAmount;
        }
    }

    @JsonView(WebRoutes.class)
    @Getter
    @Setter
    public static class WebRoutes {
        private Long startStopId;
        private Long endStopId;
        @JsonProperty("departure_date")
        private LocalDate departureDate;
        private Long crossStationId;
        private Boolean allowRVBTicket;
        private List<WebRouteWrapper> trips = new ArrayList<>();

        @Getter
        @Setter
        @NoArgsConstructor
        public static class WebRouteWrapper {
            @JsonProperty("trip")
            private List<WebRoute> tripRoutes = new ArrayList<>();

            public WebRouteWrapper(WebRoute tripRoute){
                this.tripRoutes.add(tripRoute);
            }

            public WebRouteWrapper(List<WebRoute> tripRoutes){
                this.tripRoutes.addAll(tripRoutes);
            }
        }

        @Getter
        @Setter
        public static class WebRoute {
            private Long routeId;
            private Long scheduleId;
            @JsonFormat(pattern = "yyyy-MM-dd")
            private LocalDate routeDate;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime routeTime;
            private Long lineId;
            private Boolean fromRiga;
            private Long trainId;
            private String trainNo;
            private Long routeStationFromId;
            private Long routeStationToId;
            private Boolean isSkoda;
            private CompositionType compositionType;
            private String sanitaryZoneStationFrom;
            private String sanitaryZoneStationTo;
            private Boolean isHoist;
            private Boolean isForDisabledPeople;
            private Boolean isBusReplacement;
            private Boolean isTransportationOfBicycle;
            private Boolean isBicycleStand;
            private Boolean isWc;
            private Boolean isWifi;
            private Boolean isConditioner;
            private Boolean isConductor;
            private Boolean isPet;
            private Boolean isComfort;
            private Long startStopId;
            private Long endStopId;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime departure;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime arrival;
            private String fromZone;
            private String toZone;
            private String interZone1;
            private String interZone2;
            private String routeNo;
            private String trackNumber;
            private String routeName;
            private String routeClass;
            private Integer comfort;
            private Integer bus;
            private Double webDiscount;
            private Double discount;
            @JsonProperty("extra_charge")
            private Double extraCharge;
            private Double price;
            private Double baggagePrice;
            private Double family50Price;
            private Double family90Price;
            private Character fuelType;
            @JsonProperty("disallow_tickets")
            private Boolean disallowTickets;
            private Boolean freeBus;
            private Boolean isRouteLT;
            private Boolean isAvailableRouteSeatsLT;
            private Boolean isInZoneA;
            private Long routeSeatId;
            WebRouteTicketRegulation ticketRegulation;

            private List<WebRouteStation> stations = new ArrayList<>();
            private List<WebRouteSurcharge> surcharges = new ArrayList<>();
            private List<WebRouteTrainChange> changes = new ArrayList<>();
        }

        @Getter
        @Setter
        public static class WebRouteStation {
            private Long stationId;
            private String name;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime arrivalTime;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime departureTime;
            private Integer seq;
            private String zone;
            private String zone2;
            private Boolean isBus;
            private String commentLv;
            private String commentEng;
        }

        @Getter
        @Setter
        public static class WebRouteSurcharge {
            private Double value;
            private Long fromStationId;
            private Long toStationId;

            public WebRouteSurcharge(Double value, Long fromStationId, Long toStationId) {
                this.value = value;
                this.fromStationId = fromStationId;
                this.toStationId = toStationId;
            }
        }

        @Getter
        @Setter
        public static class WebRouteTrainChange {
            private String type;
            private String action;
            private String fuel;
            private Long fromStopId;
            private Long toStopId;

            public WebRouteTrainChange(WebRouteTemplate.WebRouteTrainChangeTemplate change) {
                this.fromStopId = change.getFromStopId();
                this.toStopId = change.getToStopId();
                this.type = change.getType();
                this.action = change.getAction();
                this.fuel = change.getFuel();
            }
        }

        @Getter
        @Setter
        public static class WebRouteTicketRegulation {
            private String nameLv;
            private String nameEn;

            public WebRouteTicketRegulation(TicketRegulation ticketRegulation) {
                this.nameLv = ticketRegulation.getNameLv();
                this.nameEn = ticketRegulation.getNameEn();
            }

            public WebRouteTicketRegulation(WebRouteTemplate.WebRouteTicketRegulationTemplate ticketRegulation) {
                this.nameLv = ticketRegulation.getNameLv();
                this.nameEn = ticketRegulation.getNameEn();
            }
        }
    }

    @JsonView(WebRouteVSKMAS.class)
    @Getter
    @Setter
    public static class WebRouteVSKMAS {
        private Long routeId;
        private String name;
        private Long startStopId;
        private Long endStopId;
        private String train;
        private String routeSource;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime departure;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime arrival;
        @JsonProperty("inroadtime")
        private Long inRoadTime;
        private Character fuelType;
        private Integer bus;
        private String routeNo;

        private List<WebRouteStationVSKMAS> stations = new ArrayList<>();
        private List<WebRouteTrainChangeVSKMAS> changes = new ArrayList<>();

        @Getter
        @Setter
        public static class WebRouteStationVSKMAS {
            private Long stationId;
            private String name;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime arrivalTime;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime departureTime;
            @JsonFormat(pattern = "yyyy-MM-dd")
            private LocalDate stationDate;
        }

        @Getter
        @Setter
        public static class WebRouteTrainChangeVSKMAS {
            private String type;
            private String action;
            private String fuel;
            private Long fromStopId;
            private Long toStopId;
        }
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.CLASS)
    @Getter
    @Setter
    public static class WebRouteTemplate {
        private Long routeId;
        private Long scheduleId;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate routeDate;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime routeTimeFrom;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime routeTimeTo;
        private Long lineId;
        private Boolean fromRiga;
        private Long trainId;
        private String trainNo;
        private String platformNumber;
        private Boolean isSkoda;
        private CompositionType compositionType;
        private String sanitaryZoneStationFrom;
        private String sanitaryZoneStationTo;
        private Boolean isHoist;
        private Boolean isForDisabledPeople;
        private Boolean isBusReplacement;
        private Boolean isTransportationOfBicycle;
        private Boolean isBicycleStand;
        private Boolean isWc;
        private Boolean isWifi;
        private Boolean isConditioner;
        private Boolean isConductor;
        private Boolean isPet;
        private Boolean isComfort;
        private Long routeStationFromId;
        private Long routeStationToId;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime departure;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime arrival;
        private String fromZone;
        private String toZone;
        private String interZone1;
        private String interZone2;
        private String routeNo;
        private String trackNumber;
        private String routeName;
        private RouteClass routeClass;
        private Boolean disableWebDiscount;
        private Integer comfort;
        private Integer bus;
        private Double discount;
        @JsonProperty("extra_charge")
        private Double extraCharge;
        private Double price;
        private Double baggagePrice;
        private Double family50Price;
        private Double family90Price;
        private Character fuelType;
        @JsonProperty("disallow_tickets")
        private Boolean disallowTickets;
        private Boolean freeBus;
        private Boolean isRouteLT;
        private Boolean isAvailableRouteSeatsLT;
        private Long routeSeatId;
        WebRouteTicketRegulationTemplate ticketRegulation;

        private List<WebRouteStationTemplate> stations = new ArrayList<>();
        private List<WebRouteTrainChangeTemplate> changes = new ArrayList<>();

        @Getter
        @Setter
        @NoArgsConstructor
        public static class WebRouteStationTemplate {
            private Long stationId;
            private String name;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime arrivalTime;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime departureTime;
            private Integer seq;
            private String zone;
            private String zone2;
            private Boolean isBus;
            private String commentLv;
            private String commentEng;
        }

        @Getter
        @Setter
        @NoArgsConstructor
        public static class WebRouteTrainChangeTemplate {
            private String type;
            private String action;
            private String fuel;
            private Long fromStopId;
            private Long toStopId;
        }

        @Getter
        @Setter
        @NoArgsConstructor
        public static class WebRouteTicketRegulationTemplate {
            private String nameLv;
            private String nameEn;

            public WebRouteTicketRegulationTemplate(TicketRegulation ticketRegulation) {
                this.nameLv = ticketRegulation.getNameLv();
                this.nameEn = ticketRegulation.getNameEn();
            }

            public WebRouteTicketRegulationTemplate(String nameLv, String nameEn) {
                this.nameLv = nameLv;
                this.nameEn = nameEn;
            }
        }
    }

    @JsonView(WebRoutesFreeSeatsWrapper.class)
    @Getter
    @Setter
    public static class WebRoutesFreeSeatsWrapper {
        private List<WebRoutesFreeSeats> routes = new ArrayList<>();

        @JsonView(WebRoutesFreeSeats.class)
        @Getter
        @Setter
        public static class WebRoutesFreeSeats {
            private Long id;
            private Integer freeSeats;
        }
    }

    @JsonView(PartnerWebRoutes.class)
    @Getter
    @Setter
    public static class PartnerWebRoutes {
        private Long startStopId;
        private Long endStopId;
        @JsonProperty("departure_date")
        private LocalDate departureDate;
        private List<PartnerWebRouteWrapper> trips = new ArrayList<>();

        @Getter
        @Setter
        public static class PartnerWebRouteWrapper {
            @JsonProperty("trip")
            private List<PartnerWebRoute> tripRoutes = new ArrayList<>();

            public PartnerWebRouteWrapper(PartnerWebRoute tripRoute){
                this.tripRoutes.add(tripRoute);
            }

            public PartnerWebRouteWrapper(List<PartnerWebRoute> tripRoutes){
                this.tripRoutes.addAll(tripRoutes);
            }
        }

        @Getter
        @Setter
        public static class PartnerWebRoute {
            private Long routeId;
            private Long startStopId;
            private Long endStopId;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime departure;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime arrival;
            private String routeNo;
            private String routeNameLv;
            private String routeNameEn;
            private Long routeStationFromId;
            private Long routeStationToId;
            private String ticketCommerceType;
            private String link;
            private Double price;

            private List<PartnerWebRouteStation> stations = new ArrayList<>();
        }

        @Getter
        @Setter
        public static class PartnerWebRouteStation {
            private Long stationId;
            private String name;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime arrivalTime;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime departureTime;
        }
    }

    @JsonView(TripRoutes.class)
    @Getter
    @Setter
    public static class TripRoutes {
        private Long startStopId;
        private Long endStopId;
        @JsonProperty("departure_date")
        private LocalDate departureDate;
        private Long crossStationId;
        private Set<Long> crossStations = new LinkedHashSet<>();
        private List<TripRouteWrapper> trips = new ArrayList<>();

        @Getter
        @Setter
        public static class TripRouteWrapper {
            @JsonProperty("trip")
            private List<TripRoute> tripRoutes = new ArrayList<>();

            public TripRouteWrapper(TripRoute tripRoute){
                this.tripRoutes.add(tripRoute);
            }

            public TripRouteWrapper(List<TripRoute> tripRoutes){
                this.tripRoutes.addAll(tripRoutes);
            }
        }

        @Getter
        @Setter
        public static class TripRoute {
            private Long routeId;
            private Long lineId;
            private Boolean fromRiga;
            private Long trainId;
            private String trainNo;
            private Boolean isSkoda;
            private Boolean isHoist;
            private Boolean isTransportationOfBicycle;
            private Boolean isForDisabledPeople;
            private Boolean isWc;
            private Boolean isComfort;
            private Long startStopId;
            private Long endStopId;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime departure;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime arrival;
            private String fromZone;
            private String toZone;
            private String interZone1;
            private String interZone2;
            private String routeNo;
            private String trackNumber;
            private String routeName;
            private String routeClass;
            private Integer comfort;
            private Integer bus;
            private Double discount;
            @JsonProperty("extra_charge")
            private Double extraCharge;
            private Double price;
            private Double baggagePrice;
            private Character fuelType;
            @JsonProperty("disallow_tickets")
            private Boolean disallowTickets;

            private List<TripRouteStation> stations = new ArrayList<>();
        }

        @Getter
        @Setter
        public static class TripRouteStation {
            private Long stationId;
            private String name;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime arrivalTime;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime departureTime;
        }
    }

    @JsonView(Route.class)
    @Getter
    @Setter
    public static class Route {
        private Long routeId;
        private String routeNo;
        private Long startStopId;
        private Long endStopId;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime departure;
        @JsonFormat(pattern = "HH:mm")
        private LocalTime arrival;
        private String trackNumber;
        private String routeName;
        private List<RouteStation> stations = new ArrayList<>();

        @Getter
        @Setter
        public static class RouteStation {
            private Long stationId;
            private String name;
            @JsonFormat(pattern = "HH:mm")
            private LocalTime arrivalTime;
        }
    }

    @JsonView(TicketTypePrices.class)
    @Getter
    @Setter
    public static class TicketTypePrices {
        @JsonProperty("tripPrice")
        private List<TripPrice> tripPrice = new ArrayList<>();

        @NoArgsConstructor
        @Getter
        @Setter
        public static class TripPrice {
            private Long routeId;
            private Long startStopId;
            private Long endStopId;
            private Boolean freeBus;
            private List<TicketType> tickets = new ArrayList<>();

            public TripPrice(Long routeId, Long startStopId, Long endStopId, Boolean freeBus, List<JsonViewsPublic.TicketTypePrices.TicketType> ticketType) {
                this.routeId = routeId;
                this.startStopId = startStopId;
                this.endStopId = endStopId;
                this.freeBus = freeBus;

                tickets.addAll(ticketType);
            }
        }

        @NoArgsConstructor
        @Getter
        @Setter
        public static class TicketType {
            private Long ticketTypeId;
            private String ticketCategoryId;
            private String ticketSpecialTypeId;
            private Boolean isLTTicket;
            private Boolean isBaggage;
            private String ticketTypeName;
            private String ticketTypeNameEng;
            private String ticketTypeNameShort;
            private String ticketTypeNameShortEng;
            private Double webDiscount;
            @JsonProperty("FullPrices")
            private Double fullPrices;
            @JsonProperty("PricesWithDiscount")
            private Double pricesWithDiscount;
            private Boolean roundTrip;
            private Integer days;
            private String discounts;

            public TicketType(bi.lv.pv.model.ticketType.TicketType dbTicketType, Double price, Double fullPrice, Double webDiscount, Integer numberOfDays){
                this.ticketTypeId = dbTicketType.getId();
                this.ticketCategoryId = dbTicketType.getType().name();
                this.ticketSpecialTypeId = dbTicketType.getSpecialType() != null ? dbTicketType.getSpecialType().name() : null;
                this.isLTTicket = dbTicketType.getSpecialType() == TicketSpecialType.Lietuva;
                this.isBaggage = dbTicketType.getIsBaggage();
                this.ticketTypeName = dbTicketType.getNameLv();
                this.ticketTypeNameEng = dbTicketType.getNameEng();
                this.ticketTypeNameShort = dbTicketType.getNameShortLv();
                this.ticketTypeNameShortEng = dbTicketType.getNameShortEng();
                this.pricesWithDiscount = price;
                this.roundTrip = dbTicketType.getType() == TicketSubType.Time || dbTicketType.getIsBack();
                this.days = numberOfDays;
                this.webDiscount = webDiscount;
                this.discounts = dbTicketType.getFamilyDiscountType().name();
                this.fullPrices = fullPrice;
            }
        }
    }

    @JsonView(TicketPush.class)
    @Getter
    @Setter
    public static class TicketPush {
        private static final HashMap<TrainType, String> ENGINE_TYPES = new HashMap<>(Map.of(
                TrainType.Diesel, "D",
                TrainType.Electric, "E"
        ));
        private static final HashMap<FamilyType, String> DISCOUNT_TYPES = new HashMap<>(Map.of(
                FamilyType.Family50, "3+50%",
                FamilyType.Family90, "atl DBG 90% skol_viė"
        ));

        @JsonProperty("mac")
        private String mac;
        @JsonProperty("seller_id")
        private Integer sellerId;
        @JsonProperty("client_id")
        private Integer clientId;
        @JsonProperty("schedule_id")
        private Integer scheduleId;
        @JsonProperty("sale_id")
        private String saleId;
        @JsonProperty("depart_id")
        private Integer departId;
        @JsonProperty("depart_name")
        private String departName;
        @JsonProperty("arrive_id")
        private Integer arriveId;
        @JsonProperty("arrive_name")
        private String arriveName;
        @JsonProperty("train_no")
        private String trainNo;
        @JsonProperty("route_name")
        private String routeName;
        @JsonProperty("purchase_time")
        private LocalDateTime purchaseTime;
        @JsonProperty("valid_time")
        private LocalDateTime validTime;
        @JsonProperty("valid_from_time")
        private LocalDateTime validFromTime;
        @JsonProperty("valid_time2")
        private LocalDateTime validTime2;
        @JsonProperty("valid_from_time2")
        private LocalDateTime validFromTime2;
        private Integer price;
        private String currency;
        @JsonProperty("ticket_type_id")
        private Integer ticketTypeId;
        @JsonProperty("premium_id")
        private Integer premiumId;
        @JsonProperty("premium_name")
        private String premiumName;
        @JsonProperty("discount_id")
        private Integer discountId;
        @JsonProperty("discount_name")
        private String discountName;
        @JsonProperty("zone_info")
        private String zoneInfo;
        @JsonProperty("engine_type")
        private String engineType;
        @JsonProperty("zone_tariff_id")
        private Integer zoneTariffId;
        @JsonProperty("bank_transaction_id")
        private String bankTransactionId;
        @JsonProperty("device_id")
        private String deviceId;
        @JsonProperty("device_time")
        private LocalDateTime deviceTime;
        @JsonProperty("barcode_type")
        private String barcodeType;
        @JsonProperty("ticket_code_type")
        private String ticketCodeType;

        public TicketPush(Ticket tripTicket, Long clientId, String zoneInfo, ZoneTariff zoneTariff, Optional<RouteSurcharge> routeSurchargeOpt) {
            this.mac = null;
            this.sellerId = 1;
            this.clientId = clientId.intValue();
            if (tripTicket.getRoute().getScheduleId() != null) {
                this.scheduleId = tripTicket.getRoute().getScheduleId().intValue();
            }
            this.saleId = tripTicket.getTicketRefId();
            this.departId = tripTicket.getStartStation().getId().intValue();
            this.departName = tripTicket.getStartStation().getNameLv();
            this.arriveId = tripTicket.getStopStation().getId().intValue();
            this.arriveName = tripTicket.getStopStation().getNameLv();
            this.routeName = tripTicket.getStartStation().getNameLv() + " - " + tripTicket.getStopStation().getNameLv();
            this.trainNo = tripTicket.getRoute().getNumber();
            this.purchaseTime = tripTicket.getPurchaseTime().truncatedTo(ChronoUnit.SECONDS);
            this.validFromTime = tripTicket.getStartDateTime();
            this.validTime = tripTicket.getExpirationDateTime();
            this.validFromTime2 = null;
            this.validTime2 = null;
            this.price = BigDecimal.valueOf(tripTicket.getPrice()).multiply(BigDecimal.valueOf(100)).intValue();
            this.currency = "EUR";
            this.ticketTypeId = tripTicket.getTicketType().getEksTicketType().getId().intValue();

            if (routeSurchargeOpt.isPresent()) {
                this.premiumId = routeSurchargeOpt.get().getSurcharge().getPremiumId();
                this.premiumName = routeSurchargeOpt.get().getSurcharge().getPremiumName();
            }

            if (tripTicket.getTicketType().getFamilyDiscountType() == FamilyType.Family50
                    || tripTicket.getTicketType().getFamilyDiscountType() == FamilyType.Family90) {
                this.discountName = DISCOUNT_TYPES.get(tripTicket.getTicketType().getFamilyDiscountType());
            }
            if (!zoneInfo.isBlank()) {
                this.zoneInfo = zoneInfo;
            }
            this.engineType = ENGINE_TYPES.get(tripTicket.getRoute().getPlannedTrain().getType());
            if (zoneTariff != null) {
                this.zoneTariffId = zoneTariff.getId().intValue();
            }
            this.ticketCodeType = "digits96";
        }
    }

    @JsonView(PassPush.class)
    @Getter
    @Setter
    public static class PassPush {
        private String mac;
        private String id;
        @JsonProperty("client_app_id")
        private String clientAppId;
        @JsonProperty("seller_id")
        private Integer sellerId;
        @JsonProperty("train_no")
        private String trainNo;
        @JsonProperty("engine_type")
        private String engineType;
        @JsonProperty("sale_id")
        private Integer saleId;
        @JsonProperty("schedule_id")
        private Integer scheduleId;
        @JsonProperty("depart_id")
        private Integer departId;
        @JsonProperty("depart_name")
        private String departName;
        @JsonProperty("arrive_id")
        private Integer arriveId;
        @JsonProperty("arrive_name")
        private String arriveName;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonProperty("purchase_time")
        private LocalDateTime purchaseTime;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonProperty("valid_to")
        private LocalDateTime validTo;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonProperty("valid_from")
        private LocalDateTime validFrom;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonProperty("valid_from_time")
        private LocalDateTime validFromTime;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonProperty("valid_time")
        private LocalDateTime validTime;
        @JsonProperty("zone_tariff_id")
        private Integer zoneTariffId;
        @JsonProperty("price")
        private Integer price;
        @JsonProperty("currency")
        private String currency;
        @JsonProperty("premium_name")
        private String premiumName;
        @JsonProperty("discount_name")
        private String discountName;
        @JsonProperty("ticket_type_id")
        private Integer ticketTypeId;

        public PassPush(Ticket tripTicket, String clientAppId, ZoneTariff zoneTariff) {
            this.mac = null;
            this.id = tripTicket.getId().toString();
            this.clientAppId = clientAppId;
            this.sellerId = 1;
            this.saleId = Integer.parseInt(tripTicket.getTicketRefId().substring(1));
            this.scheduleId = null;
            this.trainNo = null;
            this.engineType = null;
            this.departId = tripTicket.getStartStation().getId().intValue();
            this.departName = tripTicket.getStartStation().getNameLv();
            this.arriveId = tripTicket.getStopStation().getId().intValue();
            this.arriveName = tripTicket.getStopStation().getNameLv();
            this.zoneTariffId = zoneTariff != null ? zoneTariff.getId().intValue() : null;
            this.price = BigDecimal.valueOf(tripTicket.getPrice()).multiply(BigDecimal.valueOf(100)).intValue();
            this.purchaseTime = tripTicket.getPurchaseTime().truncatedTo(ChronoUnit.SECONDS);
            this.validFrom = tripTicket.getStartDateTime();
            this.validTo = tripTicket.getExpirationDateTime();
            this.validFromTime = null;
            this.validTime = null;
            this.currency = "EUR";
            this.ticketTypeId = tripTicket.getTicketType().getEksTicketType().getId().intValue();
        }
    }

    @JsonView(Vehicle.class)
    @Getter
    @Setter
    public static class Vehicle {
        private String registrationNo;
        private Long configurationID;
        private String vehicleSerie;
        private List<VehicleCarriage> vehicleCarriage = new ArrayList<>();

        @JsonView(VehicleCarriage.class)
        @Getter
        @Setter
        public static class VehicleCarriage {
            private String carriageNo;
            private String qrCode;
            private Boolean isWheelchairLift;
            private Long wheelChairPlaceCount;
            private Long bicyclePlaceCount;
            private Long bicycleHolderCount;
            private Long luggagePlaceCount;
            private Long standingPlaceCount;
        }
    }

    @JsonView(CardWrapper.class)
    @Getter
    @Setter
    public static class CardWrapper {
        private List<Card> cards = new ArrayList<>();

        @JsonView(Card.class)
        @Getter
        @Setter
        public static class Card {
            private String cardNo;
            private String persCodeHash;
            private String location;
            private Integer status;
            private String suspendedUntil;
        }
    }

    @JsonView(TicketValidationEventWrapper.class)
    @NoArgsConstructor
    @Getter
    @Setter
    public static class TicketValidationEventWrapper {
        private Long syncTimeStamp;
        private List<TicketValidationEvent> ticketValidationEvents = new ArrayList<>();

        @JsonView(TicketValidationEvent.class)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @NoArgsConstructor
        @Getter
        @Setter
        public static class TicketValidationEvent {
            private String routeNumber;
            private String ticketCode;
            private Long ticketType;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime validationDateTime;

            public TicketValidationEvent(bi.lv.pv.model.ticket.TicketValidationEvent ticketValidationEvent) {
                this.ticketCode = ticketValidationEvent.getTicketCode();
                this.ticketType = ticketValidationEvent.getTicketTypeId();
                this.validationDateTime = ticketValidationEvent.getValidationDateTime();
            }
        }
    }

    @JsonView(ValidateTicketAnswer.class)
    @Getter
    public static class ValidateTicketAnswer {
        private final Boolean allow;
        private final Integer status;
        private final String reason;
        private final Integer left;

        public ValidateTicketAnswer(final Boolean allow, final Integer status, final String reason, final Integer left) {
            this.allow = allow;
            this.status = status;
            this.reason = reason;
            this.left = left;
        }
    }

    @JsonView(Answer.class)
    @Getter
    public static class Answer {
        private final String message;

        public Answer(final String message) {
            this.message = message;
        }
    }

    @JsonView(RouteTicketWrapper.class)
    @Getter
    @Setter
    public static class RouteTicketWrapper {
        private Long syncTimeStamp;
        private List<RouteTicket> standardElectronicTickets = new ArrayList<>();
        private List<RouteTicket> subscriptionElectronicTickets = new ArrayList<>();
        @JsonProperty("ATD_tickets")
        private List<RouteTicket> ATDTickets = new ArrayList<>();
        @JsonProperty("physicalTickets")
        private List<RouteTicket> physicalTickets = new ArrayList<>();

        public RouteTicketWrapper(final List<Ticket> tickets, final List<ATDTicket> ATDTickets,
                                  final List<PhysicalTicket> physicalTickets, boolean fromRiga, Long syncTimeStamp) {
            this.syncTimeStamp = syncTimeStamp;
            tickets.forEach(ticket -> {
                if (ticket.getTicketType() != null && (ticket.getTicketType().getType() == TicketSubType.Day
                        || ticket.getTicketType().getType() == TicketSubType.Subscription || ticket.getTicketType().getType() == TicketSubType.Time)) {
                    this.subscriptionElectronicTickets.add(new RouteTicket(ticket, fromRiga));
                } else {
                    this.standardElectronicTickets.add(new RouteTicket(ticket));
                }
            });

            ATDTickets.forEach(ticket -> this.ATDTickets.add(new RouteTicket(ticket)));
            physicalTickets.forEach(ticket -> this.physicalTickets.add(new RouteTicket(ticket)));
        }

        @JsonView(RouteTicket.class)
        @Getter
        @Setter
        public static class RouteTicket {
            private String code;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime validFromTime;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime validToTime;
            private Long validFromStation;
            private Long validToStation;
            private String routeInfo;

            public RouteTicket(final Ticket ticket) {
                this.code = ticket.getCode();
                this.validFromTime = ticket.getStartDateTime();
                this.validToTime = ticket.getExpirationDateTime();
                this.validFromStation = ticket.getValidFromStation() != null ? ticket.getValidFromStation().getId() : null;
                this.validToStation = ticket.getValidToStation() != null ? ticket.getValidToStation().getId() : null;
                this.routeInfo = String.format("%s - %s", ticket.getStartStation() != null ? ticket.getStartStation().getNameLv() : "",
                        ticket.getStopStation() != null ? ticket.getStopStation().getNameLv() : "");
            }

            public RouteTicket(final Ticket ticket, boolean fromRiga) {
                this.code = ticket.getCode();
                this.validFromTime = ticket.getStartDateTime();
                this.validToTime = ticket.getExpirationDateTime();
                if ((fromRiga && ticket.getFromRiga()) || (!fromRiga && !ticket.getFromRiga())) {
                    this.validFromStation = ticket.getValidFromStation() != null ? ticket.getValidFromStation().getId() : null;
                    this.validToStation = ticket.getValidToStation() != null ? ticket.getValidToStation().getId() : null;
                    this.routeInfo = String.format("%s - %s", ticket.getStartStation() != null ? ticket.getStartStation().getNameLv() : "",
                            ticket.getStopStation() != null ? ticket.getStopStation().getNameLv() : "");
                } else {
                    this.validFromStation = ticket.getValidToStation() != null ? ticket.getValidToStation().getId() : null;
                    this.validToStation = ticket.getValidFromStation() != null ? ticket.getValidFromStation().getId() : null;
                    this.routeInfo = String.format("%s - %s", ticket.getStopStation() != null ? ticket.getStopStation().getNameLv() : "",
                            ticket.getStartStation() != null ? ticket.getStartStation().getNameLv() : "");
                }
            }

            public RouteTicket(final ATDTicket ticket) {
                this.code = ticket.getTicketCode();
                this.validFromTime = ticket.getValidFromTime();
                this.validToTime = ticket.getValidToTime();
                this.validFromStation = ticket.getStationFrom() != null ? ticket.getStationFrom().getId() : null;
                this.validToStation = ticket.getStationTo() != null ? ticket.getStationTo().getId() : null;
                this.routeInfo = String.format("%s - %s", ticket.getStationFrom() != null ? ticket.getStationFrom().getNameLv() : "",
                        ticket.getStationTo() != null ? ticket.getStationTo().getNameLv() : "");
            }

            public RouteTicket(final PhysicalTicket ticket) {
                this.code = ticket.getTicketCode();
                this.validFromTime = ticket.getValidFromTime();
                this.validToTime = ticket.getValidToTime();
                this.validFromStation = ticket.getStationFrom() != null ? ticket.getStationFrom().getId() : null;
                this.validToStation = ticket.getStationTo() != null ? ticket.getStationTo().getId() : null;
                this.routeInfo = String.format("%s - %s", ticket.getStationFrom() != null ? ticket.getStationFrom().getNameLv() : "",
                        ticket.getStationTo() != null ? ticket.getStationTo().getNameLv() : "");
            }
        }
    }

    @JsonView(TicketValidationAnswer.class)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Getter
    public static class TicketValidationAnswer {
        private final Boolean isValid;
        private final String reason;

        public TicketValidationAnswer(String reason, Boolean isValid) {
            this.isValid = isValid;
            this.reason = reason;
        }
    }

    @JsonView(TicketValidationSuccessAnswer.class)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Getter
    public static class TicketValidationSuccessAnswer extends TicketValidationAnswer {
        private final String ticketCode;
        private final String routeNo;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private final LocalDateTime validationDateTime;

        public TicketValidationSuccessAnswer(String ticketCode, String routeNo) {
            super("Success", true);
            this.ticketCode = ticketCode;
            this.routeNo = routeNo;
            this.validationDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
        }

        public TicketValidationSuccessAnswer(TicketValidationEvent ticketValidationEvent) {
            super("Already validated", true);
            this.ticketCode = ticketValidationEvent.getTicketCode();
            this.routeNo = ticketValidationEvent.getRouteNumber();
            this.validationDateTime = ticketValidationEvent.getValidationDateTime();
        }
    }

    @JsonView(TicketValidationErrorAnswer.class)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Getter
    public static class TicketValidationErrorAnswer extends TicketValidationAnswer {
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private final LocalDateTime validationErrorDateTime;

        public TicketValidationErrorAnswer(String reason) {
            super(reason, false);
            this.validationErrorDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
        }
    }

    @JsonView(FlightReport.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    @Getter
    @Setter
    public static class FlightReport {
        private String flightNr;
        private String flightName;
        private String flightDate;
        @JsonProperty("ticket")
        private List<Ticket> tickets = new ArrayList<>();

        @JsonView(Ticket.class)
        @JsonIgnoreProperties(ignoreUnknown = true)
        @Getter
        @Setter
        public static class Ticket {
            private String ticketNr;
            private String ticketType;
            private String ticketTypeNo;
            private String ticketStatus;
            private String stopCodeFrom;
            private String stopCodeTo;
            @JsonFormat(pattern = "[yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SSSSSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SSSSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SSSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ssXXX]", timezone = "Europe/Riga")
            private ZonedDateTime timeStamp;
        }
    }

    @JsonView(PotentialTicket.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    @Getter
    @Setter
    public static class PotentialTicket {
        private String ticketNr;
        private String status;
        private String stopCodeFrom;
        private String stopCodeTo;
        @JsonProperty("ticketStopCombination")
        private List<TicketStopCombination> ticketStopCombinations = new ArrayList<>();

        @JsonView(TicketStopCombination.class)
        @JsonIgnoreProperties(ignoreUnknown = true)
        @Getter
        @Setter
        public static class TicketStopCombination {
            private String stopCodeFrom;
            private String stopCodeTo;
        }
    }

    @JsonView(TicketDataLimited.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    @Getter
    @Setter
    public static class TicketDataLimited {
        private Integer limit;
        private Integer offset;
        private Integer count;
        @JsonProperty("ticket")
        private List<Ticket> tickets = new ArrayList<>();

        @JsonView(Ticket.class)
        @JsonIgnoreProperties(ignoreUnknown = true)
        @Getter
        @Setter
        public static class Ticket {
            private String nr;
            private String type;
            private String typeNo;
            private String statusLast;
            @JsonFormat(pattern = "[yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SSSSSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SSSSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SSSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SSXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ss.SXXX]" +
                    "[yyyy-MM-dd'T'HH:mm:ssXXX]", timezone = "Europe/Riga")
            private ZonedDateTime sysModifiedTimeStamp;
            @JsonProperty("stopCombination")
            private List<StopCombination> stopCombinations = new ArrayList<>();
            @JsonProperty("trip")
            private List<Trip> trips = new ArrayList<>();

            @JsonView(StopCombination.class)
            @JsonIgnoreProperties(ignoreUnknown = true)
            @Getter
            @Setter
            public static class StopCombination {
                private String stopCodeFrom;
                private String stopCodeTo;
            }

            @JsonView(Trip.class)
            @JsonIgnoreProperties(ignoreUnknown = true)
            @Getter
            @Setter
            public static class Trip {
                private String flightNr;
            }
        }
    }

    @JsonView(PhysicalTicketWrapper.class)
    @Getter
    @Setter
    public static class PhysicalTicketWrapper {
        private List<PhysicalTicket> physicalTickets = new ArrayList<>();
        private List<String> removeTickets = new ArrayList<>();

        @JsonView(PhysicalTicket.class)
        @Getter
        @Setter
        public static class PhysicalTicket {
            private String ticketCode;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime validFromTime;
            private Long zoneTariffId;
            private Long stationFromId;
            private Long stationToId;
            private Long ticketType;
            private Long quantity;
        }
    }

    @JsonView(RouteSeatAvailabilityLT.class)
    @Getter
    @Setter
    public static class RouteSeatAvailabilityLT extends ResponseMessageAnswer {
        private Integer total;
        private long occupied;

        public RouteSeatAvailabilityLT(Integer total, long occupied, Integer code, String message) {
            super(code, message);
            this.total = total;
            this.occupied = occupied;
        }
    }

    @JsonView(RouteSeatReservationLT.class)
    @Getter
    @Setter
    public static class RouteSeatReservationLT extends ResponseMessageAnswer {
        private Long orderId;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime reservationTill;

        public RouteSeatReservationLT(Long orderId, LocalDateTime reservationTill, Integer code, String message) {
            super(code, message);
            this.orderId = orderId;
            this.reservationTill = reservationTill;
        }
    }

    @JsonView(RouteSeatOccupationLT.class)
    @Getter
    @Setter
    public static class RouteSeatOccupationLT extends ResponseMessageAnswer {
        private Long orderId;

        public RouteSeatOccupationLT(Long orderId, Integer code, String message) {
            super(code, message);
            this.orderId = orderId;
        }
    }

    @JsonView(ResponseMessageAnswer.class)
    @Getter
    public static class ResponseMessageAnswer {
        private final Integer code;
        private final String message;

        public ResponseMessageAnswer(Integer code, String message) {
            this.code = code;
            this.message = message;
        }
    }

    @JsonView(RouteLT.class)
    @Getter
    @Setter
    public static class RouteLT {
        private String number;
        private LocalTime routeTime;
        private Integer total;
        private List<RouteStationLT> stations = new ArrayList<>();

        public RouteLT(bi.lv.pv.model.route.Route route) {
            this.number = route.getNumber();
            this.routeTime = route.getRouteTime();
            this.total = route.getRouteSeatLT().getTotal();

            route.getStations().forEach(routeStation -> this.stations.add(new RouteStationLT(routeStation.getStation())));
        }

        @Getter
        @Setter
        public static class RouteStationLT {
            private Long id;
            private String name;
            private Boolean isIntermediateZone;

            public RouteStationLT(Station station) {
                this.id = station.getId();
                this.name = station.getNameLv();
                this.isIntermediateZone = station.getId() == 1L || (StringUtils.isNotBlank(station.getZone()) && StringUtils.isNotBlank(station.getZone2()));
            }
        }
    }

    @JsonView(RSTicketControlWrapper.class)
    @Getter
    @Setter
    public static class RSTicketControlWrapper {
        private List<RSTicketControl> ticketControls = new ArrayList<>();

        @JsonView(RSTicketControl.class)
        @Getter
        @Setter
        public static class RSTicketControl {
            private String code;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime addRegistration;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime addControl;
        }
    }

    @JsonView(TicketControlResponse.class)
    @Getter
    @Setter
    public static class TicketControlResponse {
        private Long syncTimeStamp;
        private List<Surcharge> surcharges = new ArrayList<>();
        private List<Ticket> standardElectronicTickets = new ArrayList<>();
        private List<Ticket> subscriptionElectronicTickets = new ArrayList<>();
        private List<Ticket> rigaTickets = new ArrayList<>();
        @JsonProperty("ATDTickets")
        private List<Ticket> ATDTickets = new ArrayList<>();

        @JsonView(Surcharge.class)
        @Getter
        @Setter
        public static class Surcharge {
            private String code;

            public Surcharge(String code) {
                this.code = code;
            }
        }

        @JsonView(Ticket.class)
        @Getter
        @Setter
        public static class Ticket {
            private String code;
            @JsonFormat(pattern = "yyyy-MM-dd")
            private LocalDate validDate;
            private Long stationFromId;
            private Long stationToId;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime validFromTime;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime validToTime;
            private String vline;
            private String ticketTypeId;
            private Double price;
            private Boolean controllerAttention;
            private List<Discount> discounts = new ArrayList<>();
            private List<Surcharge> surcharges = new ArrayList<>();
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime lastRegistration;
            private String lastRegistrationRoute;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime lastControl;
            private String lastControlRoute;

            @JsonView(Discount.class)
            @Getter
            @Setter
            public static class Discount {
                private String code;

                public Discount(String code) {
                    this.code = code;
                }
            }

            @JsonView(Surcharge.class)
            @Getter
            @Setter
            public static class Surcharge {
                private String code;

                public Surcharge(String code) {
                    this.code = code;
                }
            }
        }
    }

    @JsonView(TicketResponse.class)
    @Getter
    @Setter
    public static class TicketResponse {
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate date;
        private List<Ticket> tickets = new ArrayList<>();

        @JsonView(Ticket.class)
        @Getter
        @Setter
        public static class Ticket {
            private String name;
            private String code;
            private Long ticketTypeId;
            private Double price;
            private Long startStationId;
            private Long stopStationId;
            private Long validFromStationId;
            private Long validToStationId;
            private Long lineId;
            private Long routeId;
            private Long additionalRouteId;
            private Long zoneTariffId;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime startDateTime;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime expirationDateTime;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime purchaseTime;
        }
    }

    @JsonView(JurmalaTicketData.class)
    @Getter
    @Setter
    public static class JurmalaTicketData {
        private Long ts;
        private List<JurmalaTicket> data = new ArrayList<>();

        @JsonView(JurmalaTicket.class)
        @Getter
        @Setter
        public static class JurmalaTicket {
            String jurmalaID;
            String ticketNr;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime purchaseTime;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime validTime;
            String departName;
            String arriveName;
            String zoneInfo;
            String trainNo;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime validFromTime;
            Double jurmalaPrice;
        }
    }

    @JsonView(JurmalaTicketValidatedData.class)
    @Getter
    @Setter
    public static class JurmalaTicketValidatedData {
        private Long ts;
        private List<JurmalaTicketValidated> data = new ArrayList<>();

        @JsonView(JurmalaTicketValidated.class)
        @Getter
        @Setter
        public static class JurmalaTicketValidated {
            String ticketNr;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime purchaseTime;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime controlTime;
        }
    }

    @JsonView(JurmalaTicketVoidData.class)
    @Getter
    @Setter
    public static class JurmalaTicketVoidData {
        private Long ts;
        private List<JurmalaTicketVoid> data = new ArrayList<>();

        @JsonView(JurmalaTicketVoid.class)
        @Getter
        @Setter
        public static class JurmalaTicketVoid {
            String ticketNr;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime purchaseTime;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime returnTime;
        }
    }

    @JsonView(RouteSeatOrderLT.class)
    @Getter
    @Setter
    public static class RouteSeatOrderLT {
        private Long id;
        private String stationFrom;
        private String stationTo;

        public RouteSeatOrderLT(bi.lv.pv.model.route.RouteSeatOrderLT order) {
            this.id = order.getId();
            this.stationFrom = order.getStationFromName();
            this.stationTo = order.getStationToName();
        }
    }

    @JsonView(PenaltyWrapper.class)
    @Getter
    @Setter
    public static class PenaltyWrapper {
        private List<Penalty> penalties = new ArrayList<>();

        @JsonView(Penalty.class)
        @Getter
        @Setter
        public static class Penalty {
            private String docType;
            private String docNumber;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime dateTime;
            private String passengerName;
            private String passengerPk;
            private String passengerAddress;
            private String additionalInfo;
            private String routeName;
            private String routeNumber;
            private String routLineCode;
            private Double penaltyAmount;
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime paymentTerm;
            private Double paymentAmount;
            private String conductorCode;
            private String controlDeviceId;
        }
    }

    @JsonView(PriceAdjustment.class)
    @Getter
    @Setter
    public static class PriceAdjustment {
        private List<Discount> discounts = new ArrayList<>();
        private List<Surcharge> surcharges = new ArrayList<>();

        @JsonView(Discount.class)
        @Getter
        @Setter
        public static class Discount {
            String name;
            String code;

            public Discount(String name, String code) {
                this.name = name;
                this.code = code;
            }
        }

        @JsonView(Surcharge.class)
        @Getter
        @Setter
        public static class Surcharge {
            String name;
            String code;

            public Surcharge(String name, String code) {
                this.name = name;
                this.code = code;
            }
        }
    }

    @JsonView(TicketTypeWrapper.class)
    @Getter
    @Setter
    public static class TicketTypeWrapper {
        private List<TicketType> ticketTypes = new ArrayList<>();

        @JsonView(TicketType.class)
        @Getter
        @Setter
        public static class TicketType {
            String id;
            String name;

            public TicketType(String id, String name) {
                this.id = id;
                this.name = name;
            }
        }
    }

    @JsonView(RoutePlan.class)
    @Getter
    @Setter
    public static class RoutePlan {
        private String train;
        private String daysOfWeek;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate dateFrom;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate dateTo;
    }

    @JsonView(ChangedRoute.class)
    @Getter
    @Setter
    public static class ChangedRoute {
        private String train;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate date;
        private Integer type;
    }

    @JsonView(PriceMatrix.class)
    @Getter
    @Setter
    public static class PriceMatrix {
        private Long stationFromID;
        private String stationFrom;
        private Long stationToID;
        private String stationTo;
        private Double price;
    }

    @JsonView(VoidPhysicalTicketWrapper.class)
    @Getter
    @Setter
    public static class VoidPhysicalTicketWrapper {
        private List<VoidPhysicalTicket> tickets = new ArrayList<>();

        @JsonView(VoidPhysicalTicket.class)
        @Getter
        @Setter
        public static class VoidPhysicalTicket {
            @JsonProperty("ticket_code")
            private String ticketCode;
            private Boolean canceled;
            @JsonProperty("cancelled_date")
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            private LocalDateTime cancelledDate;
        }
    }

    @JsonView(VoidPhysicalTicketAnswer.class)
    @Getter
    @Setter
    public static class VoidPhysicalTicketAnswer {
        private String message;
        private Integer restored;
        private Integer canceled;
        private List<String> nonExistentTickets = new ArrayList<>();
    }

    @JsonView(ATDRoutePlanWrapper.class)
    @Getter
    @Setter
    public static class ATDRoutePlanWrapper {
        private Long ts;
        private List<ATDRoutePlan> routePlans = new ArrayList<>();

        @JsonView(ATDRoutePlan.class)
        @Getter
        @Setter
        public static class ATDRoutePlan {
            String routeName;
            String routeNo;
            Integer carriages;
            Integer numberedCarriages;
            Integer repairWork;
            String flightNo;
            String flightName;
            Integer flightDirection;
            String weekday;
            Integer isHolidayFlight;
            @JsonFormat(pattern = "yyyy-MM-dd")
            LocalDate openDate;
            @JsonFormat(pattern = "yyyy-MM-dd")
            LocalDate cancelDate;
            @JsonProperty("tariftype")
            String tariffType;
            Long externalId;
            Integer commissioned;
            Integer comfort;
            Integer extraCharge;
            Integer express;
            @JsonFormat(pattern = "HH:mm")
            LocalTime startTime;
            @JsonFormat(pattern = "HH:mm")
            LocalTime endTime;
            String engineType;
            Integer seatCount;
            Integer standingPlaceCount;
            Integer luggagePlaceCount;
            Integer bicyclePlaceCount;
            String flightClass;
            List<RoutePlanStation> stations = new ArrayList<>();
            List<RoutePlanTariff> tariff = new ArrayList<>();

            @JsonView(RoutePlanStation.class)
            @Getter
            @Setter
            public static class RoutePlanStation {
                Integer orderNo;
                String stopId;
                @JsonFormat(pattern = "HH:mm")
                LocalTime arrivalTime;
                @JsonFormat(pattern = "HH:mm")
                LocalTime departureTime;
                Integer nextStopDistance;
                @JsonFormat(pattern = "HH:mm")
                LocalTime tripTime;
                Integer distanceFromStart;
            }

            @JsonView(RoutePlanTariff.class)
            @Getter
            @Setter
            public static class RoutePlanTariff {
                String fromStopId;
                String toStopId;
                Double price;
                Integer orderNo;
                Integer orderNoTo;
            }

            public void applyTariffTypeByDiscountAndSurcharge(Double discount, Double surcharge) {
                if (discount != 0) {
                    this.tariffType = "M704";
                } else if (surcharge != 0) {
                    this.tariffType = "M703";
                } else {
                    this.tariffType = "M701";
                }
            }
        }
    }
}
