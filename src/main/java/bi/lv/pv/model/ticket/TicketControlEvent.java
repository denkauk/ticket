package bi.lv.pv.model.ticket;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.Platform;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ticket_control_events")
public class TicketControlEvent extends BaseEntity {

    @Column
    private Long ticketId;

    @Column
    private String ticketCode;

    @Column
    private String userNumber;

    @Column
    private String routeNumber;

    @Column
    private Boolean isControlled = Boolean.FALSE;

    @Column
    private LocalDateTime controlDateTime;

    @Enumerated(EnumType.STRING)
    @Column
    private Platform platform;

    // Unsuccessful
    public TicketControlEvent(String ticketCode, String userNumber, LocalDateTime controlDateTime, String routeNumber, Platform platform) {
        this.ticketCode = ticketCode;
        this.userNumber = userNumber;
        this.routeNumber = routeNumber;
        this.platform = platform;
        this.controlDateTime = controlDateTime;
    }


    // Successful
    public TicketControlEvent(Long ticketId, String ticketCode, String userNumber, LocalDateTime controlDateTime, String routeNumber, Platform platform) {
        this.ticketId = ticketId;
        this.ticketCode = ticketCode;
        this.userNumber = userNumber;
        this.routeNumber = routeNumber;
        this.platform = platform;
        this.controlDateTime = controlDateTime;
        this.isControlled = Boolean.TRUE;
    }
}
