package bi.lv.pv.model.partnerRoute;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.distributionStation.DistributionStation;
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
@Table(name = "partner_route_stations")
public class PartnerRouteStation extends BaseEntity {

    public PartnerRouteStation(DistributionStation station, PartnerRoute partnerRoute){
        this.station = station;
        this.partnerRoute = partnerRoute;
    }

    public PartnerRouteStation(DistributionStation station, PartnerRoute route, Integer seq){
        this(station, route);
        this.seq = seq;
    }

    public PartnerRouteStation(Long id, DistributionStation station, PartnerRoute route, Integer seq) {
        this(station, route, seq);
        this.id = id;
    }

    public PartnerRouteStation(Long id, DistributionStation station, PartnerRoute route, Integer seq, LocalTime timeFrom) {
        this(station, route, seq);
        this.id = id;
        this.timeFrom = timeFrom;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_route_id")
    private PartnerRoute partnerRoute;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "distribution_station_id")
    private DistributionStation station;

    @Column
    @DateTimeFormat(pattern = Formats.timePattern)
    private LocalTime timeFrom;

    @Column
    @DateTimeFormat(pattern = Formats.timePattern)
    private LocalTime timeTo;

    @Column
    private Integer seq;
}
