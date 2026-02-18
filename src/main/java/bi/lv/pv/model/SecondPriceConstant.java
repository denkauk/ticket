package bi.lv.pv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "second_price_constant")
public class SecondPriceConstant extends BaseEntity {

    @Column
    private String name;

    @Column
    private Double value;
}
