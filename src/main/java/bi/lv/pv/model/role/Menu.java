package bi.lv.pv.model.role;

import bi.lv.pv.model.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@NoArgsConstructor
@DynamicUpdate
@Table(name = "menus")
public class Menu extends BaseEntity {

    @Column
    private String name;

    @Column
    private String url;

    @Column
    private Integer index;

    @Enumerated(EnumType.STRING)
    @Column
    private MenuType type;

    @ManyToOne
    @OrderBy("index asc")
    @JsonIgnoreProperties("children")
    private Menu parent;

    @OneToMany(cascade = CascadeType.ALL, mappedBy = "parent", orphanRemoval = true)
    @OrderBy("index asc")
    private List<Menu> children = new ArrayList<>();

    public Menu(Menu menu) {
        this.id = menu.getId();
        this.name = menu.getName();
        this.url = menu.getUrl();
        this.index = menu.getIndex();
        this.parent = menu.getParent();
    }
}
