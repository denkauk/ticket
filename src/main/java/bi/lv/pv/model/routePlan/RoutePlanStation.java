package bi.lv.pv.model.routePlan;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.utils.Formats;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "route_plan_stations")
public class RoutePlanStation extends BaseEntity {

    public RoutePlanStation(Station station, RoutePlan routePlan, Integer seq){
        this.station = station;
        this.routePlan = routePlan;
        this.seq = seq;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_plan_id")
    private RoutePlan routePlan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id")
    private Station station;

    @Column
    @DateTimeFormat(pattern = Formats.timePattern)
    private LocalTime timeFrom;

    @Column
    @DateTimeFormat(pattern = Formats.timePattern)
    private LocalTime timeTo;

    @Column
    private Integer seq;
}
