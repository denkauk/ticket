package bi.lv.pv.model.partnerPriceMatrix;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.partnerRoute.PartnerType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "partner_price_matrix")
public class PartnerPriceMatrix extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column
    private PartnerType partnerType;

    @OneToMany(mappedBy = "priceMatrix", fetch = FetchType.EAGER,
            cascade = {CascadeType.MERGE, CascadeType.REMOVE}, orphanRemoval = true)
    private List<PartnerPrice> prices = new ArrayList<>();
}
