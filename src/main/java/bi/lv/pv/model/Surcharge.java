package bi.lv.pv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "surcharges")
public class Surcharge extends BaseEntity {
    @Column
    private String name;

    @Column
    private Double value;

    @Column
    private Integer premiumId;

    @Column
    private String premiumName;

    @Column
    private String code;

    @Column
    private Boolean isActive = Boolean.TRUE;
}
