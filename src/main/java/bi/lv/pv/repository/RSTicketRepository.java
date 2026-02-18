package bi.lv.pv.repository;

import bi.lv.pv.model.ticket.RSTicket;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.Optional;

public interface RSTicketRepository extends PagingAndSortingRepository<RSTicket, Long>, JpaSpecificationExecutor<RSTicket>, CrudRepository<RSTicket, Long> {

    Optional<RSTicket> findFirstByTicketCodeOrderByPurchasedTimeDesc(String ticketCode);

}
