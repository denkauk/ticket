package bi.lv.pv.repository;

import bi.lv.pv.model.ticketRegulation.TicketRegulation;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface TicketRegulationRepository extends PagingAndSortingRepository<TicketRegulation, Long>, JpaSpecificationExecutor<TicketRegulation>, CrudRepository<TicketRegulation, Long> {

}
