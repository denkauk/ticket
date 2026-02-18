package bi.lv.pv.model.ticket;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "rs_tickets")
public class RSTicket extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "ticket_id")
    private Ticket ticket;

    @Column
    private String ticketCode;

    @Column
    private String ticketTypeId;

    @Column
    private Integer purchasedTime;

    @Column
    private Integer ticketBatchNumber;

    @Column
    private String ticketSignature;

    @Column
    private LocalDateTime registrationTime;
}
