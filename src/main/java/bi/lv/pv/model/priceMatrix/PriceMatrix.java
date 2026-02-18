package bi.lv.pv.model.priceMatrix;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.utils.Formats;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "price_matrix")
public class PriceMatrix extends BaseEntity {

    @Column
    private String name;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate activeFrom;

    @Column
    @DateTimeFormat(pattern = Formats.datePattern)
    private LocalDate activeTo;

    @OneToMany(mappedBy = "priceMatrix", fetch = FetchType.EAGER,
            cascade = {CascadeType.MERGE, CascadeType.REMOVE}, orphanRemoval = true)
    @JsonManagedReference
    private List<Price> prices = new ArrayList<>();
}
