package bi.lv.pv.service;

import bi.lv.pv.model.Surcharge;
import bi.lv.pv.repository.SurchargeRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class SurchargeService extends BaseService<Surcharge, SurchargeRepository>{

    public SurchargeService(){
        super(Surcharge.class, null);
    }

    public Iterable<Surcharge> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<Surcharge> findAll(){
        return repository.findAll();
    }

    public List<Surcharge> findAllActive() {
        return repository.findAllActive();
    }

    public Optional<Surcharge> findSurchargeOutsideZone() {
        return repository.findSurchargeOutsideZone();
    }
}
