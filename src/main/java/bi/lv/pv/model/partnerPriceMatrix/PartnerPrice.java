package bi.lv.pv.model.partnerPriceMatrix;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.JsonViews;
import bi.lv.pv.model.distributionStation.DistributionStation;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "partner_prices")
@JsonView(JsonViews.Price.class)
public class PartnerPrice extends BaseEntity {

    public PartnerPrice(DistributionStation from, DistributionStation to) {
        this.fromStation = from;
        this.toStation = to;
    }

    @ManyToOne
    @JoinColumn(name = "partner_price_matrix_id")
    private PartnerPriceMatrix priceMatrix;

    @ManyToOne
    @JoinColumn(name = "distribution_from_station_id")
    private DistributionStation fromStation;

    @ManyToOne
    @JoinColumn(name = "distribution_to_station_id")
    private DistributionStation toStation;

    @Column
    private Double price;
}
