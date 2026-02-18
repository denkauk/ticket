package bi.lv.pv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "request_log")
public class RequestLog extends BaseEntity {

    @Column
    private String object;

    @Column
    private LocalDateTime requestDateTime;

    @Column
    private String request;

    @Column
    private String response;
}
