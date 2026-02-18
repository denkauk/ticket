package bi.lv.pv.model.station;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.JsonViews;
import bi.lv.pv.model.line.LineStations;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "stations")
@DynamicUpdate
@NoArgsConstructor
public class Station extends BaseEntity {

    public Station(Long id, String nameLv, String zone) {
        this.id = id;
        this.nameLv = nameLv;
        this.zone = zone;
    }

    @JsonView(JsonViews.Station.class)
    @Column
    private String nameLv;

    @Column
    private String nameEng;

    @Column
    private String commentLv;

    @Column
    private String commentEng;

    @Column
    private String zone;

    @Column
    private String zone2;

    @Column
    private String intermediateZone1;

    @Column
    private String intermediateZone2;

    @Column
    private String latitude;

    @Column
    private String longitude;

    @Enumerated(EnumType.STRING)
    @Column
    private StationType type;

    @Column
    private Boolean freeBus = Boolean.FALSE;

    @Column
    private String platformTypes;

    @Column
    private Boolean acHoist = Boolean.FALSE;

    @Column
    private Boolean ldzHoist = Boolean.FALSE;

    @OneToMany(mappedBy = "station", cascade = {CascadeType.MERGE, CascadeType.REFRESH})
    @JsonManagedReference(value = "station-lines")
    private List<LineStations> lineStations = new ArrayList<>();
}
