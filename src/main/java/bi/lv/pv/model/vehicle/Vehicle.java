package bi.lv.pv.model.vehicle;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "vehicles")
@DynamicUpdate
@NoArgsConstructor
public class Vehicle extends BaseEntity {

    @Column
    private String registrationNo;

    @Column
    private Long configurationId;

    @Column
    private String vehicleSerie;

    @OneToMany(mappedBy = "vehicle", fetch = FetchType.EAGER,
            cascade = {CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE, CascadeType.DETACH}, orphanRemoval = true)
    private List<Carriage> carriages = new ArrayList<>();
}
