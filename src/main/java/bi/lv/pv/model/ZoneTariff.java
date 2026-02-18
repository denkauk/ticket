package bi.lv.pv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@Table(name = "zone_tariffs")
@Entity
public class ZoneTariff {

    @Id
    @Column
    private Long id;

    @Column
    private String line1;

    @Column
    private Long fromRiga1;

    @Column
    private String line2;

    @Column
    private Long fromRiga2;

    @Column
    private String zone1;

    @Column
    private String zone2;

    @Column
    private LocalDate validFrom;

    @Column
    private LocalDate validTo;

}
