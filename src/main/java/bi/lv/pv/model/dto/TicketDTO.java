package bi.lv.pv.model.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface TicketDTO {
    String getTicketCode();
    LocalDate getStartDate();
    Long getStationFromId();
    Long getStationToId();
    LocalDateTime getValidFromTime();
    LocalDateTime getValidToTime();
    String getLineCode();
    LocalDateTime getValidationDateTime();
    String getValidationRouteNumber();
    LocalDateTime getControlDateTime();
    String getControlRouteNumber();
    String getTicketTypeId();
    Double getPrice();
    String getType();
    Boolean getControllerAttention();
    List<Map<String, Object>> getPriceAdjustments();
}
