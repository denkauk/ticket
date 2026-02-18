package bi.lv.pv.model.discount;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.utils.Formats;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "special_discounts")
public class SpecialDiscount extends BaseEntity {

    @Column
    private String name;

    @Column
    private Double value;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate activeFrom;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate activeTo;
}
