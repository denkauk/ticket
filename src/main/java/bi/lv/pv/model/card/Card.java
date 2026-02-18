package bi.lv.pv.model.card;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "cards", uniqueConstraints = {
        @UniqueConstraint(name = "uk_card_number_pers_code_hash", columnNames = {"cardNumber", "persCodeHash"})
})
@DynamicUpdate
@NoArgsConstructor
public class Card extends BaseEntity {

    @Column
    private String cardNumber;

    @Column
    private String persCodeHash;

    @Column
    private String location;

    @Column
    private Integer status;

    @Column
    private LocalDateTime added;

    @Column
    private LocalDateTime updated;

}
