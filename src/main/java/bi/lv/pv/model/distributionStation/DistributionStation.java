package bi.lv.pv.model.distributionStation;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.station.Station;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@Entity
@Table(name = "distribution_stations")
@DynamicUpdate
@NoArgsConstructor
public class DistributionStation extends BaseEntity {

    @Column
    private String distributionId;

    @Column
    private String elronId;

    @Column
    private String nameLv;

    @Column
    private String nameEn;

    @Column
    private String nameOriginal;

    @Enumerated(EnumType.STRING)
    @Column
    private DistributionStationCountry country;

    @OneToOne
    @JoinColumn(name = "station_id")
    private Station station;

    @Column
    private Integer index;
}
