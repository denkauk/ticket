package bi.lv.pv.model.ticket;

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
@Table(name = "atd_ticket_import_log")
public class ATDTicketImportLog extends BaseEntity {

    public static final String STATUS_SUCCESS = "Success";
    public static final String STATUS_FAILED = "Failed";

    public static final String TYPE_PROCESSOR = "Processor";
    public static final String TYPE_RECORD = "Record";

    public static final String OPERATION_SAVE = "Saved";
    public static final String OPERATION_DELETE = "Deleted";

    @Column
    @DateTimeFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime dateTime;

    @Column
    private String ticketCode;

    @Column
    private Long ticketId;

    @Column
    private String status;

    @Column
    private String error;

    @Column
    private String type;

    @Column
    private String operation;

    public ATDTicketImportLog(String type, String ticketCode, Long ticketId, String status, String operation) {
        this.type = type;
        this.ticketCode = ticketCode;
        this.ticketId = ticketId;
        this.status = status;
        this.operation = operation;
        this.dateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
    }

    public ATDTicketImportLog(String type, String ticketCode, Long ticketId, String status, String error, String operation) {
        this(type, ticketCode, ticketId, status, operation);
        this.error = error;
    }

    public ATDTicketImportLog(String type, String status, String error) {
        this(type, status);
        this.error = error;
    }

    public ATDTicketImportLog(String type, String status) {
        this.type = type;
        this.status = status;
        this.dateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
    }
}
