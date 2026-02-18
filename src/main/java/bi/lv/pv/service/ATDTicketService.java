package bi.lv.pv.service;

import bi.lv.pv.model.ticket.ATDTicket;
import bi.lv.pv.repository.ATDTicketRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ATDTicketService extends BaseService<ATDTicket, ATDTicketRepository> {

    public ATDTicketService(){
        super(ATDTicket.class, null);
    }

    public List<ATDTicket> findATDTickets(String number, LocalDate departDate, LocalDateTime currentDateTime, boolean fromRiga, LocalDateTime syncDateTime) {
        return repository.findATDTickets(number, departDate, currentDateTime, fromRiga, syncDateTime);
    }

    public List<ATDTicket> findATDTickets(String number, LocalDate departDate, LocalDateTime currentDateTime, boolean fromRiga) {
        return repository.findATDTickets(number, departDate, currentDateTime, fromRiga);
    }

    public Optional<ATDTicket> getByCode(String ticketCode) {
        return repository.getByCode(ticketCode);
    }

    public Optional<ATDTicket> findByCodeAndDate(String ticketCode, LocalDate date) {
        return repository.findByTicketCodeAndDate(ticketCode, date);
    }

}
