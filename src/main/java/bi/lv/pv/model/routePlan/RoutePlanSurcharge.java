package bi.lv.pv.model.routePlan;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.Surcharge;
import bi.lv.pv.model.station.Station;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "route_plan_surcharges")
public class RoutePlanSurcharge extends BaseEntity {
    @ManyToOne
    @JoinColumn(name = "surcharge_id")
    private Surcharge surcharge;

    @ManyToOne
    @JoinColumn(name = "route_plan_id")
    private RoutePlan routePlan;

    @Column
    private Double value;

    @ManyToOne
    @JoinColumn(name = "from_station_id")
    private Station fromStation;

    @ManyToOne
    @JoinColumn(name = "to_station_id")
    private Station toStation;
}
