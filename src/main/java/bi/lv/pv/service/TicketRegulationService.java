package bi.lv.pv.service;

import bi.lv.pv.model.ticketRegulation.TicketRegulation;
import bi.lv.pv.repository.TicketRegulationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class TicketRegulationService extends BaseService<TicketRegulation, TicketRegulationRepository>{

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketRegulationService.class);

    @Autowired
    private TicketRegulationRepository ticketRegulationRepository;

    public TicketRegulationService() {
        super(TicketRegulation.class, null);
    }

    public Iterable<TicketRegulation> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<TicketRegulation> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<TicketRegulation> findAll(){
        return repository.findAll();
    }

}
