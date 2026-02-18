package bi.lv.pv.model.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
public class RouteStationDTO {
    private Long stationId;
    private String nameLv;
    private LocalTime timeFrom;
    private LocalTime timeTo;
    private Integer seq;
    private String zone;
    private String zone2;
    private String commentLv;
    private String commentEng;
}
