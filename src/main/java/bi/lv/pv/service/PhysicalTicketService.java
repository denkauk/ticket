package bi.lv.pv.service;

import bi.lv.pv.model.ticket.PhysicalTicket;
import bi.lv.pv.repository.PhysicalTicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PhysicalTicketService extends BaseService<PhysicalTicket, PhysicalTicketRepository> {

    public PhysicalTicketService(){
        super(PhysicalTicket.class, null);
    }

    public Optional<PhysicalTicket> findByCode(String code) {
        return repository.findByTicketCode(code);
    }

    public List<PhysicalTicket> findAllByCode(String code) {
        return repository.findAllByTicketCode(code);
    }

    public Optional<PhysicalTicket> findByCodeAndDate(String code, LocalDate date) {
        return repository.findByTicketCodeAndDate(code, date);
    }

    public List<PhysicalTicket> findPhysicalTickets(String number, LocalDate departDate, LocalDateTime currentDateTime, boolean fromRiga, LocalDateTime syncDateTime) {
        return repository.findPhysicalTickets(number, departDate, currentDateTime, fromRiga, syncDateTime);
    }

    public List<PhysicalTicket> findPhysicalTickets(String number, LocalDate departDate, LocalDateTime currentDateTime, boolean fromRiga) {
        return repository.findPhysicalTickets(number, departDate, currentDateTime, fromRiga);
    }

    @Transactional
    public void delete(final String ticketCode) {
        repository.deleteByTicketCode(ticketCode);
    }

}
