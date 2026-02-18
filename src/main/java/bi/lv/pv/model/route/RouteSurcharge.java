package bi.lv.pv.model.route;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.Surcharge;
import bi.lv.pv.model.station.Station;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "route_surcharges")
public class RouteSurcharge extends BaseEntity {
    @ManyToOne
    @JoinColumn(name = "surcharge_id")
    private Surcharge surcharge;

    @ManyToOne
    @JoinColumn(name = "route_id")
    private Route route;

    @Column
    private Double value;

    @ManyToOne
    @JoinColumn(name = "from_station_id")
    private Station fromStation;

    @ManyToOne
    @JoinColumn(name = "to_station_id")
    private Station toStation;
}
