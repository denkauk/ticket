package bi.lv.pv.model.role;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@Entity
@DynamicUpdate
@Table(name = "permissions")
public class Permission extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "menu_id")
    private Menu menu;

    @Column
    private Boolean view = Boolean.FALSE;

    @Column
    private Boolean edit = Boolean.FALSE;
}
