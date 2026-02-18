package bi.lv.pv.model.ticket;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.ZoneTariff;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.station.Station;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "physical_tickets")
public class PhysicalTicket extends BaseEntity {

    @Column
    private String ticketCode;

    @Column
    private LocalDateTime validFromTime;

    @Column
    private LocalDateTime validToTime;

    @ManyToOne
    @JoinColumn(name = "line_id")
    private Line line;

    @ManyToOne
    @JoinColumn(name = "zone_tariff_id")
    private ZoneTariff zoneTariff;

    @ManyToOne
    @JoinColumn(name = "station_from_id")
    private Station stationFrom;

    @ManyToOne
    @JoinColumn(name = "station_to_id")
    private Station stationTo;

    @Column
    private Boolean fromRiga;

    @Column
    private Long ticketType;

    @Column
    private Long quantity;

    @Column
    private LocalDateTime addedDateTime;

    @Column
    private Boolean isCancelled = Boolean.FALSE;

    @Column
    private LocalDateTime cancelledDateTime;
}
