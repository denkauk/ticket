package bi.lv.pv.model.penalty;

import bi.lv.pv.model.BaseEntity;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Getter
@Setter
@Entity
@Table(name = "penalties")
@DynamicUpdate
public class Penalty extends BaseEntity {

    @Column
    private String docType;

    @Column
    private String docNumber;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime dateTime;

    @Column
    private String passengerName;

    @Column
    private String passengerPk;

    @Column
    private String passengerAddress;

    @Column
    private String additionalInfo;

    @Column
    private String routeName;

    @Column
    private String routeNumber;

    @Column
    private String routLineCode;

    @Column
    private Double penaltyAmount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime paymentTerm;

    @Column
    private Double paymentAmount;

    @Column
    private String conductorCode;

    @Column
    private String controlDeviceId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @Column(nullable = false, updatable = false)
    private LocalDateTime addedDateTime;

    @PrePersist
    public void prePersist() {
        this.addedDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
    }

}
