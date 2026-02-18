package bi.lv.pv.service;

import bi.lv.pv.model.publicHolidays.PublicHolidays;
import bi.lv.pv.repository.PublicHolidaysRepository;
import com.google.common.collect.ImmutableMap;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

@Service
public class PublicHolidaysService extends BaseService<PublicHolidays, PublicHolidaysRepository> {

    public PublicHolidaysService(){
        super(PublicHolidays.class, new ImmutableMap.Builder<String, SearchMapping<PublicHolidays>>()
                .put("shiftedDate", value -> (p, cq, cb) -> {
                    LocalDate firstDate = LocalDate.of(Integer.parseInt(value), 1, 1);
                    LocalDate lastDate = LocalDate.of(Integer.parseInt(value), 12, 31);
                    return cb.and(cb.greaterThanOrEqualTo(p.get("shiftedDate"), firstDate), cb.lessThanOrEqualTo(p.get("shiftedDate"), lastDate));
                })
                .build());
    }

    public Iterable<PublicHolidays> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<PublicHolidays> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }
}
