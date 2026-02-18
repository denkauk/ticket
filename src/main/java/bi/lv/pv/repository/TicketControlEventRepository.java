package bi.lv.pv.repository;

import bi.lv.pv.model.ticket.TicketControlEvent;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.Optional;

public interface TicketControlEventRepository extends PagingAndSortingRepository<TicketControlEvent, Long>, JpaSpecificationExecutor<TicketControlEvent>, CrudRepository<TicketControlEvent, Long> {

    Optional<TicketControlEvent> findFirstByTicketCodeOrderByControlDateTimeAsc(String code);

}
