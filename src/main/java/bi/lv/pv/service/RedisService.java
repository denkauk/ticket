package bi.lv.pv.service;

import bi.lv.pv.model.dto.RouteDTO;
import bi.lv.pv.utils.ClearCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
public class RedisService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RedisService.class);

    @Autowired
    private StationService stationService;

    @Autowired
    private RouteService routeService;

    @Autowired
    CacheManager cacheManager;

    private String station = "";
    private final AtomicInteger stationIndex = new AtomicInteger(0);
    private final AtomicInteger stationTotal = new AtomicInteger(0);

    @Transactional
    public void refreshWebRoutesCache() {
        this.station = "";
        this.stationIndex.set(0);
        this.stationTotal.set(0);

        var webRoutesCache = cacheManager.getCache("webRoutes");
        if (webRoutesCache != null) {
            webRoutesCache.clear();
        }
        var platformExceptionCache = cacheManager.getCache("platformException");
        if (platformExceptionCache != null) {
            platformExceptionCache.clear();
        }
        var routeAvailabilityCache = cacheManager.getCache("routeAvailability");
        if (routeAvailabilityCache != null) {
            routeAvailabilityCache.clear();
        }
        var stationsCache = cacheManager.getCache("stations");
        if (stationsCache != null) {
            stationsCache.clear();
        }
        var stationCache = cacheManager.getCache("station");
        if (stationCache != null) {
            stationCache.clear();
        }

        var stations = stationService.findAllCached();

        var start = System.currentTimeMillis();
        LOGGER.debug("Creating web routes cache for {} days", 10);
        var stationsSize = ((Collection<?>) stations).size();
        this.stationTotal.set(stationsSize);
        this.stationIndex.incrementAndGet();
        for (var station : stations) {
            this.station = station.getNameLv();
            var routes = routeService.findRoutesForNext10Days(station.getId());
            var routesGrp = routes.stream().collect(Collectors.groupingBy(RouteDTO::getRouteDate, Collectors.groupingBy(RouteDTO::getFromRiga)));
            for (var o : routesGrp.entrySet()) {
                for (var o1 : o.getValue().entrySet()) {
                    routeService.createWebRoutesCache(station, o.getKey(), o1.getKey(), o1.getValue(), this.stationIndex.get(), stationsSize);
                }
            }
            this.stationIndex.incrementAndGet();
        }
        LOGGER.debug("Web routes cache created in {}ms", System.currentTimeMillis() - start);

        ClearCache.clearWebCache();
    }

    public record ProcessingStatus(String station, int stationIndex, int stationTotal) {}

    public ProcessingStatus getCurrentStatus() {
        return new ProcessingStatus(this.station, this.stationIndex.get(), this.stationTotal.get());
    }

}
