package bi.lv.pv.model.routePlan;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.discount.Discount;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "route_plan_discounts")
public class RoutePlanDiscount extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "discount_id")
    private Discount discount;

    @ManyToOne
    @JoinColumn(name = "route_plan_id")
    private RoutePlan routePlan;

    @Column
    private Double percents;
}
