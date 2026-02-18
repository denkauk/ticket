package bi.lv.pv.repository;

import bi.lv.pv.model.route.RouteGenerationLog;
import bi.lv.pv.model.ticket.ATDTicketImportLog;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface ATDTicketImportLogRepository extends PagingAndSortingRepository<ATDTicketImportLog, Long>, JpaSpecificationExecutor<ATDTicketImportLog>, CrudRepository<ATDTicketImportLog, Long> {

}
