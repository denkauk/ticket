package bi.lv.pv.model.partnerRoutePlan;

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
@Table(name = "partner_route_plan_stations")
public class PartnerRoutePlanStation extends BaseEntity {

    public PartnerRoutePlanStation(DistributionStation station, PartnerRoutePlan partnerRoutePlan, Integer seq){
        this.station = station;
        this.partnerRoutePlan = partnerRoutePlan;
        this.seq = seq;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_route_plan_id")
    private PartnerRoutePlan partnerRoutePlan;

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
