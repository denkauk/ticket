package bi.lv.pv.service;

import bi.lv.pv.model.train.Train;
import bi.lv.pv.model.train.TrainType;
import bi.lv.pv.repository.TrainRepository;
import bi.lv.pv.utils.ClearCache;
import com.google.common.collect.ImmutableMap;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class TrainService extends BaseService<Train, TrainRepository> {

    public TrainService(){
        super(Train.class, new ImmutableMap.Builder<String, SearchMapping<Train>>()
                .put("number", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("number")), "%" + value.toLowerCase() + "%"))
                .put("type", value -> (p, cq, cb) -> cb.equal(p.get("type"), TrainType.valueOf(value)))
                .build());
    }

    public Iterable<Train> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<Train> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    public Iterable<Train> findAll(){
        return repository.findAll();
    }

    public void save(final Train train) {
        repository.save(train);
        ClearCache.clearWebCache();
    }

    public void update(final Long id, final Train train) {
        repository.save(train);
        ClearCache.clearWebCache();
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
        ClearCache.clearWebCache();
    }

}
