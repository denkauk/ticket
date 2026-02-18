package bi.lv.pv.model.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TicketPriceAdjustmentDTO {
    private String code;
    private String adjustmentType;
}
