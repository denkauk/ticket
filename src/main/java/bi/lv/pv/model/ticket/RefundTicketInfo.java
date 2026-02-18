package bi.lv.pv.model.ticket;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "refund_ticket_info",
        uniqueConstraints = @UniqueConstraint(name = "refund_ticket_info_ticket_ref_id_refund_time_uk",
                columnNames = {"ticket_ref_id", "refund_time"}))
public class RefundTicketInfo extends BaseEntity {

    @Column(name = "ticket_ref_id", nullable = false)
    private String ticketRefId;

    @Column
    private String name;

    @Column(name = "ticket_type_id")
    private Long ticketTypeId;

    @Column
    private Double price;

    @Column
    private String code;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @Column(name = "refund_time", nullable = false)
    private LocalDateTime refundTime;

}
