package bi.lv.pv.model.priceMatrix;

import bi.lv.pv.model.BaseEntity;
import bi.lv.pv.model.JsonViews;
import bi.lv.pv.model.station.Station;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "prices")
@JsonView(JsonViews.Price.class)
public class Price extends BaseEntity {

    public static final Double STANDARD_PRICE = 2.5;

    public Price(Station from, Station to){
        this.fromStation = from;
        this.toStation = to;
    }

    public Price(Station from, Station to, Double price) {
        this(from, to);
        this.price = price;
    }

    @ManyToOne
    @JsonBackReference
    @JoinColumn(name = "price_matrix_id")
    private PriceMatrix priceMatrix;

    @ManyToOne
    @JoinColumn(name = "from_station_id")
    private Station fromStation;

    @ManyToOne
    @JoinColumn(name = "to_station_id")
    private Station toStation;

    @Column
    private Double price;
}
