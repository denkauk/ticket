package bi.lv.pv.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "request_sync")
@DynamicUpdate
@NoArgsConstructor
public class RequestSync extends BaseEntity {

    @Column
    private String serviceName;

    @Column
    private String routeNo;

    @Enumerated(EnumType.STRING)
    @Column
    private Platform platform;

    @Column
    @DateTimeFormat(pattern = "dd-MM-yyyy HH:mm:ss.SSS")
    private LocalDateTime nextSyncTime;

    public RequestSync(String requestName, Platform platform) {
        this.serviceName = requestName;
        this.platform = platform;
    }

    public RequestSync(String requestName, String routeNo, Platform platform) {
        this.serviceName = requestName;
        this.routeNo = routeNo;
        this.platform = platform;
    }
}
