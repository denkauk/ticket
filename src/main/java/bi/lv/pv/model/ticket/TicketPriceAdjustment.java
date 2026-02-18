package bi.lv.pv.model.ticket;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.PriceAdjustmentType;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "ticket_price_adjustments")
@NoArgsConstructor
public class TicketPriceAdjustment extends BaseEntity {

    @Column
    private String name;

    @Column
    private Double value;

    @Column
    private String code;

    @Enumerated(EnumType.STRING)
    @Column
    private PriceAdjustmentType adjustmentType;

    @ManyToOne
    @JoinColumn(name = "ticket_id")
    @JsonBackReference
    private Ticket ticket;

    public TicketPriceAdjustment(String name, Double value, String code, Ticket ticket, PriceAdjustmentType adjustmentType) {
        this.name = name;
        this.value = value;
        this.code = code;
        this.ticket = ticket;
        this.adjustmentType = adjustmentType;
    }
}
