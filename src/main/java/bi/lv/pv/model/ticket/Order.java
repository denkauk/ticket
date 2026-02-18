package bi.lv.pv.model.ticket;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "orders")
public class Order extends BaseEntity {

    @Column
    private Long sellerId;

    @Column(name = "client_id")
    private Long clientId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @Column(nullable = false, updatable = false)
    private LocalDateTime dateTime;

    @OneToMany(mappedBy = "order", fetch = FetchType.EAGER,
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE, CascadeType.DETACH}, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Trip> trips = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.dateTime = LocalDateTime.now(ZoneId.of("Europe/Riga"));
    }
}
