package bi.lv.pv.model.route;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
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
@Table(name = "route_generation_log")
public class RouteGenerationLog extends BaseEntity {

    public static final String STATUS_SUCCESS = "Success";
    public static final String STATUS_FAILED = "Failed";

    public static final String TYPE_PROCESSOR = "Processor";
    public static final String TYPE_RECORD = "Record";

    @Column
    @DateTimeFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime dateTime;

    @Column
    private Long generatedRouteId;

    @Column
    private Long routePlanId;

    @Column
    private String status;

    @Column
    private String error;

    @Column
    private String type;

    @Column
    private String routeEnv;

    public RouteGenerationLog(String type, Long routePlanId, Long routeId, String status, String routeEnv){
        this.type = type;
        this.routePlanId = routePlanId;
        this.generatedRouteId = routeId;
        this.status = status;
        this.dateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
        this.routeEnv = routeEnv;
    }

    public RouteGenerationLog(String type, Long routePlanId, Long routeId, String status, String error, String routeEnv){
        this(type, routePlanId, routeId, status, routeEnv);
        this.error = error;
    }

    public RouteGenerationLog(String type, String status, String error, String routeEnv){
        this(type, status, routeEnv);
        this.error = error;
    }
    public RouteGenerationLog(String type, String status, String routeEnv){
        this.type = type;
        this.status = status;
        this.dateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
        this.routeEnv = routeEnv;
    }
}
