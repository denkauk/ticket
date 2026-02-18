package bi.lv.pv.model.atd;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "atd_authorizations_log")
public class ATDAuthorizationLog extends BaseEntity {

    public static final String STATUS_SUCCESS = "Success";
    public static final String STATUS_FAILED = "Failed";

    @Column
    @DateTimeFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime dateTime;

    @Column
    private String status;

    @Column
    private String message;

    public ATDAuthorizationLog(String status, String message) {
        this.status = status;
        this.message = message;
        this.dateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
    }
}
