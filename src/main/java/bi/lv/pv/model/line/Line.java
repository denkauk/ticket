package bi.lv.pv.model.line;

import bi.lv.pv.model.BaseEntity;
import com.fasterxml.jackson.annotation.JsonManagedReference;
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
@Table(name = "lines")
@DynamicUpdate
@NoArgsConstructor
public class Line extends BaseEntity {

    public Line(Long id, String nameLv, String name2Lv) {
        this.id = id;
        this.nameLv = nameLv;
        this.name2Lv = name2Lv;
    }

    @Column
    private String code;

    @Column
    private String nameLv;

    @Column
    private String nameEng;

    @Column(name = "name2_lv")
    private String name2Lv;

    @Column(name = "name2_eng")
    private String name2Eng;

    @Column
    private String colorHexCode;

    @OneToMany(mappedBy = "line",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE},
            orphanRemoval = true)
    @OrderBy("seq ASC")
    @JsonManagedReference(value = "line-stations")
    List<LineStations> lineStations = new ArrayList<>();
}
