package bi.lv.pv.service;

import bi.lv.pv.model.ticketType.ATDTicketSubType;
import bi.lv.pv.model.ticketType.ATDTicketType;
import bi.lv.pv.repository.ATDTicketTypeRepository;
import com.google.common.collect.ImmutableMap;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ATDTicketTypeService extends BaseService<ATDTicketType, ATDTicketTypeRepository> {

    public ATDTicketTypeService() {
        super(ATDTicketType.class, new ImmutableMap.Builder<String, SearchMapping<ATDTicketType>>()
                .put("name", value -> (p, cq, cb) -> cb.equal(p.get("name"), value))
                .put("type", value -> (p, cq, cb) -> cb.equal(p.get("type"), ATDTicketSubType.valueOf(value)))
                .build());
    }

    public Iterable<ATDTicketType> list(final Pageable pageable) {
        return repository.findAll(null, pageable);
    }

    public Iterable<ATDTicketType> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<ATDTicketType> findAll() {
        return repository.findAll();
    }

    public List<ATDTicketType> findAllActive() {
        return repository.findAllActive();
    }

    public List<ATDTicketType> findAllActive(ATDTicketSubType subType) {
        return repository.findAllActive(subType);
    }
}
