package bi.lv.pv.repository;

import bi.lv.pv.model.ticket.RefundTicketInfo;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface RefundTicketInfoRepository extends PagingAndSortingRepository<RefundTicketInfo, Long>,
        JpaSpecificationExecutor<RefundTicketInfo>, CrudRepository<RefundTicketInfo, Long> {
}
