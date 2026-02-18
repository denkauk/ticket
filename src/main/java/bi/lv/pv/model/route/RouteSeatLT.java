package bi.lv.pv.model.route;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "route_seats_lt")
public class RouteSeatLT extends BaseEntity {

    @OneToMany(mappedBy = "routeSeatLT",
            cascade = {CascadeType.REMOVE}, orphanRemoval = true)
    private List<RouteSeatOrderLT> routeSeatOrderLTs = new ArrayList<>();

    @Column
    private Integer total = 0;
}
