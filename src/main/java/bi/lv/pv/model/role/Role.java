package bi.lv.pv.model.role;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@NoArgsConstructor
@DynamicUpdate
@Table(name = "roles")
public class Role extends BaseEntity {

    @Column(nullable = false)
    @NotBlank
    private String name;

    @Column
    private Boolean refreshCache = Boolean.FALSE;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id")
    private List<Permission> permissions = new ArrayList<>();

    public Role(List<Permission> permissions) {
        this.permissions.addAll(permissions);
    }
}
