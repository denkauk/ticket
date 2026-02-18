package bi.lv.pv.repository;

import bi.lv.pv.model.ticketType.ATDTicketSubType;
import bi.lv.pv.model.ticketType.ATDTicketType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;

public interface ATDTicketTypeRepository extends PagingAndSortingRepository<ATDTicketType, Long>, JpaSpecificationExecutor<ATDTicketType>, CrudRepository<ATDTicketType, Long> {

    @Query("""
        SELECT att FROM ATDTicketType att
        WHERE ((att.activeFrom IS NULL OR att.activeFrom <= CURRENT_DATE) AND (att.activeTo IS NULL OR att.activeTo >= CURRENT_DATE))
    """)
    List<ATDTicketType> findAllActive();

    @Query("""
        SELECT att FROM ATDTicketType att
        WHERE ((att.activeFrom IS NULL OR att.activeFrom <= CURRENT_DATE) AND (att.activeTo IS NULL OR att.activeTo >= CURRENT_DATE))
        AND att.type = ?1
    """)
    List<ATDTicketType> findAllActive(ATDTicketSubType subType);

}
