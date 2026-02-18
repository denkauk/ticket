package bi.lv.pv.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "rest_user_authorizations")
public class RestUserAuthorization extends BaseEntity {

    @Column
    private String token;

    @Column
    private String accountId;
}
