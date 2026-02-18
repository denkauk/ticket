package bi.lv.pv.model.routeSanitaryArea;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.station.Station;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "route_sanitary_areas")
@DynamicUpdate
@NoArgsConstructor
public class RouteSanitaryArea extends BaseEntity {

    @Column
    private String routes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_from_id")
    private Station stationFrom;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_to_id")
    private Station stationTo;

    @Column
    private LocalDateTime createdDateTime;

}
