package bi.lv.pv.model.platform;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.utils.Formats;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "platforms")
@DynamicUpdate
@NoArgsConstructor
public class Platform extends BaseEntity {

    @Column
    private String platformNumber;

    @Column
    private String routes;

    @Column
    private String missingRoutes;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate dateFrom;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate dateTo;

    @Column
    private LocalDateTime createdDateTime;

}
