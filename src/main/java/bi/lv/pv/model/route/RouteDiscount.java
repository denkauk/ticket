package bi.lv.pv.model.route;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.discount.Discount;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "route_discounts")
public class RouteDiscount extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "discount_id")
    private Discount discount;

    @ManyToOne
    @JoinColumn(name = "route_id")
    private Route route;

    @Column
    private Double percents;
}
