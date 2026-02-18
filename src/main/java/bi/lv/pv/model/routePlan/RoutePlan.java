package bi.lv.pv.model.routePlan;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.RoutePlanDaysOfWeekConverter;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.model.ticketRegulation.TicketRegulation;
import bi.lv.pv.model.train.Train;
import bi.lv.pv.utils.Formats;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Getter
@Setter
@Entity
@Table(name = "route_plans")
@DynamicUpdate
public class RoutePlan extends BaseEntity implements Cloneable {

    @Column
    private Long scheduleId;

    @Column
    private String number;

    @Column
    @DateTimeFormat(pattern = Formats.timePattern)
    private LocalTime timeFrom;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate dateFrom;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate dateTo;

    @Column
    private String dateExcept;

    @ManyToOne
    @JoinColumn(name = "station_from_id", nullable = false)
    private Station stationFrom;

    @ManyToOne
    @JoinColumn(name = "station_to_id", nullable = false)
    private Station stationTo;

    @Enumerated(EnumType.STRING)
    @Column
    private RouteClass routeClass;

    @ManyToOne
    @JoinColumn(name = "train_id", nullable = false)
    private Train train;

    @ManyToOne
    @JoinColumn(name = "line_id", nullable = false)
    private Line line;

    @Column
    private Boolean isAccessCityCenter = Boolean.FALSE;

    @Convert(converter = RoutePlanDaysOfWeekConverter.class)
    private List<DayOfWeek> daysOfWeek = new ArrayList<>();

    @OneToMany(mappedBy = "routePlan",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE}, orphanRemoval = true)
    @OrderBy("seq ASC")
    private List<RoutePlanStation> stations = new ArrayList<>();

    @OneToMany(mappedBy = "routePlan",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE}, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<RoutePlanReplacement> replacements = new ArrayList<>();

    @OneToMany(mappedBy = "routePlan",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE}, orphanRemoval = true)
    @OrderBy("id DESC")
    private List<RoutePlanDiscount> discounts = new ArrayList<>();

    @OneToMany(mappedBy = "routePlan",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE}, orphanRemoval = true)
    @OrderBy("id DESC")
    private List<RoutePlanSurcharge> surcharges = new ArrayList<>();

    @Column
    private Boolean disableWebDiscount = Boolean.FALSE;

    @Column
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column
    private RoutePlanStatus routePlanStatus;

    @Column
    private Boolean isBus = Boolean.FALSE;

    @Column
    private Boolean disallowTickets = Boolean.FALSE;

    @Column(name = "total_route_seat_lt")
    private Integer totalRouteSeatLT = 0;

    @Column(name = "is_route_lt")
    private Boolean isRouteLT = Boolean.FALSE;

    @ManyToOne
    @JoinColumn(name = "ticket_regulation_id")
    private TicketRegulation ticketRegulation;

    @Column
    private Boolean starRoute = Boolean.FALSE;

    @UpdateTimestamp
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @Column(nullable = false)
    private LocalDateTime updated;

    @Override
    public Object clone() throws CloneNotSupportedException {
        return super.clone();
    }

    public Double calcSurcharge(RoutePlan routePlan, Long startStopId) {
        var currentSeq = routePlan.getStations().stream()
                .filter(station -> station.getStation().getId().equals(startStopId))
                .map(RoutePlanStation::getSeq).findFirst().orElseThrow();
        return routePlan.getSurcharges().stream().map(surcharge -> {
            if (surcharge.getFromStation() != null && surcharge.getToStation() != null) {
                var startSeq = routePlan.getStations().stream()
                        .filter(station -> station.getStation().getId().equals(surcharge.getFromStation().getId()))
                        .map(RoutePlanStation::getSeq).findFirst().orElseThrow();
                var endSeq = routePlan.getStations().stream()
                        .filter(station -> station.getStation().getId().equals(surcharge.getToStation().getId()))
                        .map(RoutePlanStation::getSeq).findFirst().orElseThrow();
                if (currentSeq >= startSeq && currentSeq <= endSeq) {
                    return surcharge.getValue();
                }
                return 0d;
            } else {
                return surcharge.getValue();
            }
        }).reduce(0d, Double::sum);
    }

    public String daysOfWeek() {
        var daysOfWeekStr = daysOfWeek.stream().map(DayOfWeek::toString).collect(Collectors.joining(","));
        switch (daysOfWeekStr) {
            case "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY" -> {
                return "Darba dienās";
            }
            case "SATURDAY,SUNDAY" -> {
                return "Brīvdienās";
            }
            case "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY,SUNDAY" -> {
                return "Visās dienās";
            }
            default -> {
                return daysOfWeek.stream().map(dayOfWeek -> {
                    switch (dayOfWeek) {
                        case MONDAY -> {
                            return "1";
                        }
                        case TUESDAY -> {
                            return "2";
                        }
                        case WEDNESDAY -> {
                            return "3";
                        }
                        case THURSDAY -> {
                            return "4";
                        }
                        case FRIDAY -> {
                            return "5";
                        }
                        case SATURDAY -> {
                            return "6";
                        }
                        default -> {
                            return "7";
                        }
                    }
                }).collect(Collectors.joining(","));
            }
        }
    }
}
