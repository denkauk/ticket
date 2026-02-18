package bi.lv.pv.service;

import bi.lv.pv.model.line.Line;
import bi.lv.pv.repository.LineRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;

@Service
public class LineService extends BaseService<Line, LineRepository>{

    public LineService(){
        super(Line.class, null);
    }

    public Iterable<Line> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<Line> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    public Optional<Line> getById(Long id) {
        return repository.findById(id);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<Line> findAll(){
        return repository.findAll();
    }

    public Iterable<Line> getAllByStationId(Long stationId) {
        return repository.findByStation(stationId);
    }

    public Line getLineInZones(Long fromStationId, Long toStationId) {
        return repository.getLineInZones(fromStationId, toStationId);
    }

    public Line findFirstByStations(Long stationFromId, Long stationToId) {
        return repository.findFirstByStations(stationFromId, stationToId);
    }

    public Boolean isFromRiga(Long stationFromId, Long stationToId) {
        return repository.isFromRiga(stationFromId, stationToId);
    }
}
