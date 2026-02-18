package bi.lv.pv.model.discount;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "discounts")
public class Discount extends BaseEntity {

    @Column
    private String name;

    @Column
    private Double value;

    @Column
    private String code;

    @Column
    private Boolean isActive = Boolean.TRUE;
}
