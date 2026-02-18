package bi.lv.pv.service;

import bi.lv.pv.model.SecondPriceConstant;
import bi.lv.pv.repository.SecondPriceConstantRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class SecondPriceConstantService extends BaseService<SecondPriceConstant, SecondPriceConstantRepository>{

    public SecondPriceConstantService(){
        super(SecondPriceConstant.class, null);
    }

    public Iterable<SecondPriceConstant> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<SecondPriceConstant> findAll(){
        return repository.findAll();
    }

    public Optional<SecondPriceConstant> findDefault() {
        return repository.findDefault();
    }
}
