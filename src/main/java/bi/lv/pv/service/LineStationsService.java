package bi.lv.pv.service;

import bi.lv.pv.model.line.LineStations;
import bi.lv.pv.repository.LineStationsRepository;
import org.springframework.stereotype.Service;

@Service
public class LineStationsService extends BaseService<LineStations, LineStationsRepository> {

    public LineStationsService() {
        super(LineStations.class, null);
    }

    public LineStations getFirstStationByLineAndZone(Long lineId, String zone) {
        return repository.getFirstByLineIdAndStationZoneOrStationZone2OrderBySeqAsc(lineId, zone);
    }

    public LineStations getLastStationByLineAndZone(Long lineId, String zone) {
        return repository.getFirstByLineIdAndStationZoneOrderBySeqDesc(lineId, zone);
    }
}
