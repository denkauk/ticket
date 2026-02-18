package bi.lv.pv.model.train;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@Entity
@Table(name = "trains")
@DynamicUpdate
@NoArgsConstructor
public class Train extends BaseEntity {

    @Column
    private String number;

    @Enumerated(EnumType.STRING)
    @Column
    private TrainType type;

    @Column
    private Integer wagonsCount;

    @Column
    private Integer numberedWagonsCount;

    @Column
    private Integer seatPlacesCount;

    @Column
    private Integer standingPlacesCount;

    @Column
    private Integer luggageCount;

    @Column
    private Integer bicycleCount;
}
