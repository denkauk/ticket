package bi.lv.pv.service;

import bi.lv.pv.model.discount.Discount;
import bi.lv.pv.repository.DiscountRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DiscountService extends BaseService<Discount, DiscountRepository>{

    public DiscountService(){
        super(Discount.class, null);
    }

    public Iterable<Discount> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<Discount> findAll(){
        return repository.findAll();
    }

    public List<Discount> findAllActive() {
        return repository.findAllActive();
    }
}
