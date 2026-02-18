package bi.lv.pv.model.route;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.Platform;
import bi.lv.pv.model.station.Station;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "route_seat_orders_lt")
public class RouteSeatOrderLT extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "route_seat_lt_id")
    private RouteSeatLT routeSeatLT;

    @Column
    private LocalDateTime reservationTill;

    @ManyToOne
    @JoinColumn(name = "station_from_id")
    private Station stationFrom;

    @Column(name = "station_from")
    private String stationFromName;

    @Column
    private Integer fromSeq;

    @ManyToOne
    @JoinColumn(name = "station_to_id")
    private Station stationTo;

    @Column(name = "station_to")
    private String stationToName;

    @Column
    private Integer toSeq;

    @Enumerated(EnumType.STRING)
    @Column
    private Platform platform;
}
