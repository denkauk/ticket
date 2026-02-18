package bi.lv.pv.model.route;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.routePlan.RoutePlan;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.model.ticketRegulation.TicketRegulation;
import bi.lv.pv.model.train.Train;
import bi.lv.pv.model.routePlan.RouteClass;
import bi.lv.pv.model.vehicle.Vehicle;
import bi.lv.pv.utils.Formats;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Table(name = "routes")
@Entity
@DynamicUpdate
public class Route extends BaseEntity implements Cloneable {

    @Column
    private Long scheduleId;

    @Column
    private String number;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate routeDate;

    @Column
    @DateTimeFormat(pattern = Formats.timePattern)
    private LocalTime routeTime;

    @Column
    @DateTimeFormat(pattern = Formats.timePattern)
    private LocalTime routeTimeTo;

    @Column
    private Boolean fromRiga = Boolean.TRUE;

    @ManyToOne
    @JoinColumn(name = "station_from_id", nullable = false)
    private Station stationFrom;

    @ManyToOne
    @JoinColumn(name = "station_to_id", nullable = false)
    private Station stationTo;

    @ManyToOne
    @JoinColumn(name = "planned_train_id", nullable = false)
    private Train plannedTrain;

    @ManyToOne
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "line_id", nullable = false)
    private Line line;

    @Column
    private Boolean isAccessCityCenter = Boolean.FALSE;

    @Column
    private String platformNumber;

    @Enumerated(EnumType.STRING)
    @Column
    private RouteStatus routeStatus;

    @Column
    private Boolean isBus = Boolean.FALSE;

    @OneToMany(mappedBy = "route",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE, CascadeType.DETACH}, orphanRemoval = true)
    @OrderBy("seq ASC")
    private List<RouteStation> stations = new ArrayList<>();

    @OneToMany(mappedBy = "route",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE}, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<RouteReplacement> replacements = new ArrayList<>();

    @OneToMany(mappedBy = "route",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE}, orphanRemoval = true)
    @OrderBy("id DESC")
    private List<RouteDiscount> discounts = new ArrayList<>();

    @OneToMany(mappedBy = "route",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE}, orphanRemoval = true)
    @OrderBy("id DESC")
    private List<RouteSurcharge> surcharges = new ArrayList<>();

    @Column
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column
    private RouteClass routeClass;

    @ManyToOne
    @JoinColumn(name = "route_plan_id")
    private RoutePlan routePlan;

    @Column
    private Boolean disableWebDiscount = Boolean.FALSE;

    @Column
    private Boolean disallowTickets = Boolean.FALSE;

    @OneToOne(cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE}, orphanRemoval = true)
    @JoinColumn(name = "route_seat_lt_id")
    private RouteSeatLT routeSeatLT = new RouteSeatLT();

    @Column(name = "is_route_lt")
    private Boolean isRouteLT = Boolean.FALSE;

    @ManyToOne
    @JoinColumn(name = "ticket_regulation_id")
    private TicketRegulation ticketRegulation;

    @Override
    public Object clone() throws CloneNotSupportedException {
        return super.clone();
    }

    public boolean applyWebDiscount() {
        return !this.disableWebDiscount && this.routeClass != RouteClass.A;
    }

    public Double calcSurcharge(Route route, Long startStopId) {
        final Integer currentSeq = route.getStations().stream()
                .filter(station -> station.getStation().getId().equals(startStopId))
                .map(RouteStation::getSeq).findFirst().orElseThrow();
        return route.getSurcharges().stream().map(surcharge -> {
            if (surcharge.getFromStation() != null && surcharge.getToStation() != null) {
                Integer startSeq = route.getStations().stream()
                        .filter(station -> station.getStation().getId().equals(surcharge.getFromStation().getId()))
                        .map(RouteStation::getSeq).findFirst().orElseThrow();
                Integer endSeq = route.getStations().stream()
                        .filter(station -> station.getStation().getId().equals(surcharge.getToStation().getId()))
                        .map(RouteStation::getSeq).findFirst().orElseThrow();
                if (currentSeq >= startSeq && currentSeq <= endSeq) {
                    return surcharge.getValue();
                }
                return 0d;
            } else {
                return surcharge.getValue();
            }
        }).reduce(0d, Double::sum);
    }
}
