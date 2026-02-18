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
@Table(name = "ticket_types")
@DynamicUpdate
public class TicketType extends BaseEntity {

    @Column
    private String nameLv;

    @Column
    private String nameEng;

    @Column
    private String nameShortLv;

    @Column
    private String nameShortEng;

    @Enumerated(EnumType.STRING)
    @Column
    private TicketSubType type = TicketSubType.Standard;

    @ManyToOne
    @JoinColumn(name = "eks_ticket_type_id")
    private EKSTicketType eksTicketType;

    @Column
    private Boolean isBack = Boolean.FALSE; /* isRoundTrip */

    @Column
    private Double backDiscount;

    @Column
    private Integer numberOfDays;

    @Column
    private Double numberOfTrips;

    @Column
    private Double discount;

    @Enumerated(EnumType.STRING)
    @Column
    private FamilyType familyDiscountType;

    @Column
    private Double discountForAboveStandardPrice;

    @Column
    private Double discountForBelowStandardPrice;

    @Column
    private Integer orderIndex;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate activeFrom;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate activeTo;

    @Column(name = "is_lt")
    private Boolean isLT = Boolean.FALSE; /* is Lithuanian ticket */

    @Column
    private Boolean isBaggage = Boolean.FALSE;

    @Enumerated(EnumType.STRING)
    @Column
    private TicketSpecialType specialType;

    @Column
    private Double price;

    @Column
    private Boolean controllerAttention = Boolean.FALSE;

    @Column
    private String exceptionDates;

    @Transient
    private Boolean isActive = Boolean.FALSE;

    @PostLoad
    private void setIsActive() {
        var currentDate = LocalDate.now();
        if (this.activeFrom == null) {
            if (this.activeTo == null) {
                this.isActive = Boolean.TRUE;
            } else {
                this.isActive = !this.activeTo.isBefore(currentDate);
            }
        } else {
            if (this.activeTo == null) {
                this.isActive = !this.activeFrom.isAfter(currentDate);
            } else {
                this.isActive = !this.activeFrom.isAfter(currentDate) && !this.activeTo.isBefore(currentDate);
            }
        }
    }
}
