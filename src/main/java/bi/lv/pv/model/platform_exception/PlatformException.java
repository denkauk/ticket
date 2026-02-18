package bi.lv.pv.model.platform_exception;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "platform_exceptions")
@DynamicUpdate
@NoArgsConstructor
public class PlatformException extends BaseEntity {

    @Column
    private String platformNumber;

    @Column
    private String routes;

    @Column
    private String missingRoutes;

    @Column
    private String dates;

    @Column
    private LocalDateTime createdDateTime;

}
