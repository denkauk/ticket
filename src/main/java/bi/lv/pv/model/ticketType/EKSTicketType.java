package bi.lv.pv.model.ticketType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Getter
@Table(name = "eks_ticket_types")
@Entity
public class EKSTicketType {

    @Id
    @Column
    private Long id;

    @Column
    private String name;

    @Column
    private Boolean isActive = Boolean.FALSE;

}
