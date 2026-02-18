package bi.lv.pv.model.routePlan;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.station.Station;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "route_plan_replacements")
public class RoutePlanReplacement extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "route_plan_id")
    private RoutePlan routePlan;

    @ManyToOne
    @JoinColumn(name = "from_station_id", nullable = false)
    private Station fromStation;

    @ManyToOne
    @JoinColumn(name = "to_station_id", nullable = false)
    private Station toStation;

    @Column
    private String action;

    @Column
    private String type;

    @Column
    private String fuel;
}
