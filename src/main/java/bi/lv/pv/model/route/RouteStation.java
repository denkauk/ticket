package bi.lv.pv.model.route;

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
@Table(name = "route_stations")
public class RouteStation extends BaseEntity {

    public RouteStation(Station station, Route route){
        this.station = station;
        this.route = route;
    }

    public RouteStation(Station station, Route route, Integer seq){
        this(station, route);
        this.seq = seq;
    }

    public RouteStation(Long id, Station station, Route route, Integer seq) {
        this(station, route, seq);
        this.id = id;
    }

    public RouteStation(Long id, Station station, Route route, Integer seq, LocalTime timeFrom) {
        this(station, route, seq);
        this.id = id;
        this.timeFrom = timeFrom;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id")
    private Route route;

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
