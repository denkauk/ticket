package bi.lv.pv.model.vehicle;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@Entity
@Table(name = "carriages")
@DynamicUpdate
@NoArgsConstructor
public class Carriage extends BaseEntity {

    public Carriage(Vehicle vehicle, String carriageNo, String qrCode, Boolean isWheelchairLift, Long wheelChairPlaceCount,
                    Long bicyclePlaceCount, Long bicycleHolderCount, Long luggagePlaceCount, Long standingPlaceCount) {
        this.vehicle = vehicle;
        this.carriageNo = carriageNo;
        this.qrCode = qrCode;
        this.isWheelchairLift = isWheelchairLift;
        this.wheelChairPlaceCount = wheelChairPlaceCount;
        this.bicyclePlaceCount = bicyclePlaceCount;
        this.bicycleHolderCount = bicycleHolderCount;
        this.luggagePlaceCount = luggagePlaceCount;
        this.standingPlaceCount = standingPlaceCount;
    }

    @Column
    private String carriageNo;

    @Column
    private String qrCode;

    @ManyToOne
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column
    private Boolean isWheelchairLift = Boolean.FALSE;

    @Column
    private Long wheelChairPlaceCount;

    @Column
    private Long bicyclePlaceCount;

    @Column
    private Long bicycleHolderCount;

    @Column
    private Long luggagePlaceCount;

    @Column
    private Long standingPlaceCount;
}
