package bi.lv.pv.model.ticket;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.Platform;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.route.Route;
import bi.lv.pv.model.station.Station;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Getter
@Setter
@Entity
@Table(name = "atd_tickets")
public class ATDTicket extends BaseEntity {

    @Column
    private String ticketCode;

    @Column
    private String ticketType;

    @Column
    private LocalDateTime validFromTime;

    @Column
    private LocalDateTime validToTime;

    @ManyToOne
    @JoinColumn(name = "route_id")
    private Route route;

    @ManyToOne
    @JoinColumn(name = "line_id")
    private Line line;

    @ManyToOne
    @JoinColumn(name = "station_from_id")
    private Station stationFrom;

    @ManyToOne
    @JoinColumn(name = "station_to_id")
    private Station stationTo;

    @Column
    private Boolean fromRiga;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @Column(nullable = false, updatable = false)
    private LocalDateTime addedDateTime;

    @Enumerated(EnumType.STRING)
    @Column
    private Platform platform;

    @PrePersist
    public void prePersist() {
        this.addedDateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
    }

}
