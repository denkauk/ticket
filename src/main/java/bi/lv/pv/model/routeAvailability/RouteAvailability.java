package bi.lv.pv.model.routeAvailability;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.train.CompositionType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "route_availabilities")
@DynamicUpdate
@NoArgsConstructor
public class RouteAvailability extends BaseEntity {

    @Column
    private String routes;

    @Column
    private String days;

    @Enumerated(EnumType.STRING)
    @Column
    private CompositionType type;

    @Column
    private Boolean isExceptionRoad = Boolean.FALSE;

    @Column
    private LocalDateTime createdDateTime;

}
