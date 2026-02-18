package bi.lv.pv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@Entity
@DynamicUpdate
@Table(name = "cashiers")
public class Cashier extends BaseEntity {

    @Column(nullable = false, unique = true)
    @NotBlank
    private String number;

    @Column(nullable = false)
    @NotBlank
    private String firstName;

    @Column(nullable = false)
    @NotBlank
    private String lastName;

    @Column
    private Boolean isBlocked = Boolean.FALSE;

    public String getFullName() {
        return firstName + " " + lastName;
    }
}
