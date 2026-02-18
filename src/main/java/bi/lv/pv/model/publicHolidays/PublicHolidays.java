package bi.lv.pv.model.publicHolidays;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.utils.Formats;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "public_holidays")
@DynamicUpdate
public class PublicHolidays extends BaseEntity {

    @Column
    private String name;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate date;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate shiftedDate;
}
