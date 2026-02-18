package bi.lv.pv.model.dto;

import java.time.LocalDateTime;

public interface TicketValidationDTO {
    String getCode();
    LocalDateTime getAddedDateTime();
    LocalDateTime getValidationDateTime();
}
