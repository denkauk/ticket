package bi.lv.pv.model.partnerRoute;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.model.partnerRoutePlan.PartnerRoutePlan;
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
@Table(name = "partner_routes")
@Entity
@DynamicUpdate
public class PartnerRoute extends BaseEntity implements Cloneable {

    @Column
    private String number;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate routeDate;

    @Column
    @DateTimeFormat(pattern = Formats.timePattern)
    private LocalTime routeTime;

    @ManyToOne
    @JoinColumn(name = "distribution_station_from_id", nullable = false)
    private DistributionStation stationFrom;

    @ManyToOne
    @JoinColumn(name = "distribution_station_to_id", nullable = false)
    private DistributionStation stationTo;

    @Enumerated(EnumType.STRING)
    @Column
    private PartnerRouteStatus routeStatus;

    @OneToMany(mappedBy = "partnerRoute",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE, CascadeType.DETACH}, orphanRemoval = true)
    @OrderBy("seq ASC")
    private List<PartnerRouteStation> stations = new ArrayList<>();

    @Column
    private String comment;

    @ManyToOne
    @JoinColumn(name = "partner_route_plan_id")
    private PartnerRoutePlan routePlan;

    @Enumerated(EnumType.STRING)
    @Column
    private PartnerType partnerType;

    @Override
    public Object clone() throws CloneNotSupportedException {
        return super.clone();
    }
}
