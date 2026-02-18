package bi.lv.pv.model.ticketType;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.utils.Formats;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "atd_ticket_types")
@DynamicUpdate
public class ATDTicketType extends BaseEntity {

    @Column
    private String name;

    @Column
    private String code;

    @Enumerated(EnumType.STRING)
    @Column
    private ATDTicketSubType type = ATDTicketSubType.Standard;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate activeFrom;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate activeTo;

}
