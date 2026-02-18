package bi.lv.pv.model.ticketRegulation;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "ticket_regulations")
public class TicketRegulation extends BaseEntity {

    @Column
    private String name;

    @Column
    private String nameLv;

    @Column
    private String nameEn;
}
