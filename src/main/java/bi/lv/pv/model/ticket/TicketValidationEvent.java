package bi.lv.pv.model.ticket;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.Platform;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Getter
@Setter
@Entity
@Table(name = "ticket_validation_events")
@NoArgsConstructor
public class TicketValidationEvent extends BaseEntity {

    @Column
    private String routeNumber;

    @Column
    private Long ticketId;

    @Column
    private String ticketCode;

    @Column
    private Long ticketTypeId;

    @Enumerated(EnumType.STRING)
    @Column
    private Platform platform;

    @Column
    private Boolean isValidated = Boolean.FALSE;

    @Column
    private LocalDateTime validationDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));

    // Unsuccessful
    public TicketValidationEvent(String ticketCode, LocalDateTime validationDateTime, String routeNumber, Platform platform) {
        this(null, ticketCode, null, platform);
        this.validationDateTime = validationDateTime;
        this.routeNumber = routeNumber;
    }

    // Unsuccessful
    public TicketValidationEvent(Long ticketId, String ticketCode, Long ticketTypeId, Platform platform) {
        this(ticketId, platform);
        this.ticketCode = ticketCode;
        this.ticketTypeId = ticketTypeId;
    }

    // Unsuccessful
    public TicketValidationEvent(Long ticketId, Platform platform) {
        this.ticketId = ticketId;
        this.platform = platform;
    }

    // Unsuccessful
    public TicketValidationEvent(String ticketCode, Platform platform) {
        this.ticketCode = ticketCode;
        this.platform = platform;
    }



    // Successful
    public TicketValidationEvent(String ticketCode, Long ticketTypeId, LocalDateTime validationDateTime, String routeNumber, Platform platform) {
        this(null, ticketCode, ticketTypeId, validationDateTime, routeNumber, platform);
    }

    // Successful
    public TicketValidationEvent(Long ticketId, String ticketCode, Long ticketTypeId, LocalDateTime validationDateTime, String routeNumber, Platform platform) {
        this(ticketId, ticketCode, ticketTypeId, routeNumber, platform);
        this.validationDateTime = validationDateTime;
    }

    // Successful
    public TicketValidationEvent(Long ticketId, String ticketCode, Long ticketTypeId, String routeNumber, Platform platform) {
        this.ticketId = ticketId;
        this.ticketCode = ticketCode;
        this.ticketTypeId = ticketTypeId;
        this.routeNumber = routeNumber;
        this.platform = platform;
        this.isValidated = Boolean.TRUE;
    }
}
