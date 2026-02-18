package bi.lv.pv.model.partnerRoutePlan;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.RoutePlanDaysOfWeekConverter;
import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.model.partnerRoute.PartnerType;
import bi.lv.pv.utils.Formats;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Getter
@Setter
@Entity
@Table(name = "partner_route_plans")
@DynamicUpdate
public class PartnerRoutePlan extends BaseEntity implements Cloneable {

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
    @JoinColumn(name = "distribution_station_from_id", nullable = false)
    private DistributionStation stationFrom;

    @ManyToOne
    @JoinColumn(name = "distribution_station_to_id", nullable = false)
    private DistributionStation stationTo;

    @Convert(converter = RoutePlanDaysOfWeekConverter.class)
    private List<DayOfWeek> daysOfWeek = new ArrayList<>();

    @OneToMany(mappedBy = "partnerRoutePlan",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE}, orphanRemoval = true)
    @OrderBy("seq ASC")
    private List<PartnerRoutePlanStation> stations = new ArrayList<>();

    @Column
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column
    private PartnerRoutePlanStatus routePlanStatus;

    @Enumerated(EnumType.STRING)
    @Column
    private PartnerType partnerType;

    @Override
    public Object clone() throws CloneNotSupportedException {
        return super.clone();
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
