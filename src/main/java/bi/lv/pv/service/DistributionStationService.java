package bi.lv.pv.service;

import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.model.distributionStation.DistributionStationCountry;
import bi.lv.pv.repository.DistributionStationRepository;
import com.google.common.collect.ImmutableMap;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class DistributionStationService extends BaseService<DistributionStation, DistributionStationRepository> {

    public DistributionStationService() {
        super(DistributionStation.class, new ImmutableMap.Builder<String, SearchMapping<DistributionStation>>()
                .put("nameLv", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("nameLv")), "%" + value.toLowerCase() + "%"))
                .put("country", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("country")), "%" + value.toLowerCase() + "%"))
                .build());
    }

    public Iterable<DistributionStation> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<DistributionStation> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<DistributionStation> findAll(){
        return repository.findAll(Sort.by(Sort.Direction.ASC, "nameLv"));
    }

    public List<DistributionStation> findAllByCountry(DistributionStationCountry country){
        return repository.findAllByCountry(country);
    }
}
