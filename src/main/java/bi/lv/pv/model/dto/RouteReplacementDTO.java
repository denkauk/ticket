package bi.lv.pv.model.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RouteReplacementDTO {
    private Long fromStationId;
    private Long toStationId;
    private String action;
    private String type;
    private String fuel;
}
