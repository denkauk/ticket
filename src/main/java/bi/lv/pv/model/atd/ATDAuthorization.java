package bi.lv.pv.model.atd;

import bi.lv.pv.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "atd_authorizations")
public class ATDAuthorization extends BaseEntity {

    public static final String PROD_ENV = "prod";
    public static final String TEST_ENV = "test";
    public static final String DEV_ENV = "dev";
    public static final String LOCALHOST_ENV = "localhost";

    @Column
    private String userName;

    @Column
    private String accountUser;

    @Column
    private String password;

    @Column
    private String member;

    @Column
    private String memberCode;

    @Column
    private String nextPassword;

    @Column
    private String env;

    @Column
    private String token;

}
