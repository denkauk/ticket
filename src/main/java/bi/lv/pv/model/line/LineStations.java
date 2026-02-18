package bi.lv.pv.model.line;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.station.Station;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "line_stations")
@NoArgsConstructor
public class LineStations extends BaseEntity {

    public LineStations(Integer seq, Line line, Station station) {
        this.line = line;
        this.station = station;
        this.seq = seq;
    }

    @ManyToOne
    @JoinColumn(name = "line_id", nullable = false)
    @JsonBackReference(value = "line-stations")
    private Line line;

    @ManyToOne
    @JoinColumn(name = "station_id", nullable = false)
    @JsonBackReference(value = "station-lines")
    private Station station;

    @Column
    private Integer seq = 0;
}
