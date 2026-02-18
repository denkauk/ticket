package bi.lv.pv.service;

import bi.lv.pv.model.Cashier;
import bi.lv.pv.repository.CashierRepository;
import com.google.common.collect.ImmutableMap;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;

@Service
public class CashierService extends BaseService<Cashier, CashierRepository> {

    public CashierService() {
        super(Cashier.class, new ImmutableMap.Builder<String, SearchMapping<Cashier>>()
                .put("id", value -> (p, cq, cb) -> cb.equal(p.get("id"), Long.valueOf(value)))
                .put("firstName", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("firstName")), "%" + value.toLowerCase() + "%"))
                .put("lastName", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("lastName")), "%" + value.toLowerCase() + "%"))
                .put("number", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("number")), "%" + value.toLowerCase() + "%"))
                .build());
    }

    public Optional<Cashier> findByNumber(String number) {
        return repository.findByNumber(number);
    }

    public Iterable<Cashier> list(Pageable pageable) {
        return repository.findAll(null, pageable);
    }

    public Iterable<Cashier> list(Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec.and((Specification<Cashier>) (r, q, cb) -> cb.greaterThan(r.get("id"), 0)), pageable);
    }

    @Transactional(readOnly = true)
    public Cashier get(Long id) {
        return getOptional(id)
                .orElseThrow(() -> new EntityNotFoundException(String.format("%s with id=%d not found", Cashier.class.getName(), id)));
    }

    @Transactional(readOnly = true)
    public Optional<Cashier> getOptional(Long id) {
        return repository.findById(id);
    }

    @Transactional
    public void update(Long id, Cashier entity) {
        repository.save(entity);
    }

    @Transactional
    public void add(Cashier cashier) {
        repository.save(cashier);
    }

    @Transactional(readOnly = false)
    public void delete(final Long id) {
        repository.deleteById(id);
    }
}
