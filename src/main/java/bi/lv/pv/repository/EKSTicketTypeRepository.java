package bi.lv.pv.repository;

import bi.lv.pv.model.ticketType.EKSTicketType;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EKSTicketTypeRepository extends ReadOnlyRepository<EKSTicketType, Long>  {

    @Query("""
        SELECT tt FROM EKSTicketType tt
        WHERE tt.isActive = TRUE
        ORDER BY tt.id ASC
    """)
    List<EKSTicketType> findAllActive();

}
