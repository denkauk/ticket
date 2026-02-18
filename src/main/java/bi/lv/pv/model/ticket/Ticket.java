package bi.lv.pv.model.ticket;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.ZoneTariff;
import bi.lv.pv.model.line.Line;
import bi.lv.pv.model.route.Route;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.model.ticketType.TicketType;
import bi.lv.pv.utils.TicketCodeGenerator;
import jakarta.persistence.*;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "tickets")
public class Ticket extends BaseEntity {

    @GeneratorType(type = TicketCodeGenerator.class, when = GenerationTime.INSERT)
    @Column
    private String code;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "start_station_id")
    private Station startStation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stop_station_id")
    private Station stopStation;

    @Column
    private String intermediateZone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_tariff_id")
    private ZoneTariff zoneTariff;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id")
    private Route route;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "additional_route_id")
    private Route additionalRoute;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "line_id")
    private Line line;

    @Column
    private Boolean fromRiga = Boolean.FALSE;

    @Column(unique = true)
    private String ticketRefId; // id from third-party integration system. Required for the sync

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "valid_from_station_id")
    private Station validFromStation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "valid_to_station_id")
    private Station validToStation;

    @Column
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_type_id")
    private TicketType ticketType;

    @Column
    private Long codeType;

    @Column
    private Double price;

    @Column
    private Boolean isRoundTrip = Boolean.FALSE;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @Column(nullable = false, updatable = false)
    private LocalDateTime purchaseTime;

    @Column
    private LocalDateTime startDateTime;

    @Column
    private LocalDateTime expirationDateTime;

    @Enumerated(EnumType.STRING)
    @Column
    private ViviType type = ViviType.PV;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id")
    private Trip trip;

    @OneToMany(mappedBy = "ticket",
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE},
            orphanRemoval = true)
    List<TicketPriceAdjustment> priceAdjustments = new ArrayList<>();

    @Column
    private Boolean isCancelled = Boolean.FALSE;

    @Column
    private LocalDateTime cancelledDateTime;

    @PrePersist
    public void prePersist() {
        this.purchaseTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
    }
}
