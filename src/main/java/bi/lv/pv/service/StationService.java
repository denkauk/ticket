package bi.lv.pv.service;

import bi.lv.pv.model.station.Station;
import bi.lv.pv.repository.StationRepository;
import com.google.common.collect.ImmutableMap;
import jakarta.persistence.EntityNotFoundException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class StationService extends BaseService<Station, StationRepository>{

    public StationService(){
        super(Station.class, new ImmutableMap.Builder<String, SearchMapping<Station>>()
                .put("nameLv", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("nameLv")), "%" + value.toLowerCase() + "%"))
                .put("platformTypes", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("platformTypes")), "%" + value.toLowerCase() + "%"))
                .put("acHoist", value -> (p, cq, cb) -> StringUtils.isNotBlank(value) ? cb.equal(p.get("acHoist"), Boolean.valueOf(value)) : cb.conjunction())
                .put("ldzHoist", value -> (p, cq, cb) -> StringUtils.isNotBlank(value) ? cb.equal(p.get("ldzHoist"), Boolean.valueOf(value)) : cb.conjunction())
                .build());
    }

    public Iterable<Station> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<Station> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    @Transactional
    @CacheEvict(value = "station", key = "#id")
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<Station> findAll(){
        return repository.findAll(Sort.by(Sort.Direction.ASC, "nameLv"));
    }

    @Cacheable(value = "stations")
    public Iterable<Station> findAllCached(){
        return repository.findAll(Sort.by(Sort.Direction.ASC, "nameLv"));
    }

    public Iterable<Station> findAllInLine(Long lineId) {
        return repository.findAllInLine(lineId);
    }

    public Station closestStation(String latitude, String longitude) {
        return repository.closestStation(latitude, longitude);
    }

    public boolean isJurmalaInRange(Long startStopId, Long endStopId) {
        return repository.isJurmalaStations(startStopId, endStopId);
    }

    @Cacheable(value = "station", key = "#id")
    public Station findByIdCached(Long id) {
        return repository.findById(id).orElseThrow(EntityNotFoundException::new);
    }
}
