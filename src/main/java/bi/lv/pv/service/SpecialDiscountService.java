package bi.lv.pv.service;

import bi.lv.pv.model.discount.SpecialDiscount;
import bi.lv.pv.repository.SpecialDiscountRepository;
import com.google.common.collect.ImmutableMap;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

@Service
public class SpecialDiscountService extends BaseService<SpecialDiscount, SpecialDiscountRepository>{

    public SpecialDiscountService(){
        super(SpecialDiscount.class, new ImmutableMap.Builder<String, SearchMapping<SpecialDiscount>>()
                .put("name", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("name")), "%" + value.toLowerCase() + "%"))
                .build());
    }

    public Iterable<SpecialDiscount> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<SpecialDiscount> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<SpecialDiscount> findAll(){
        return repository.findAll();
    }

    public SpecialDiscount findActiveOnDate(LocalDate date) {
        return repository.findActiveOnDate(date);
    }
}
