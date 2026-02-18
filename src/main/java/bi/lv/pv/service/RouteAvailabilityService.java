package bi.lv.pv.service;

import bi.lv.pv.model.rest.JsonViewsPublic;
import bi.lv.pv.model.routeAvailability.RouteAvailability;
import bi.lv.pv.model.station.PlatformType;
import bi.lv.pv.model.station.Station;
import bi.lv.pv.model.train.CompositionType;
import bi.lv.pv.repository.RouteAvailabilityRepository;
import bi.lv.pv.utils.ClearCache;
import com.google.common.collect.ImmutableMap;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;

@Service
public class RouteAvailabilityService extends BaseService<RouteAvailability, RouteAvailabilityRepository> {

    @Autowired
    private RouteSanitaryAreaService sanitaryAreaService;

    public RouteAvailabilityService() {
        super(RouteAvailability.class, new ImmutableMap.Builder<String, SearchMapping<RouteAvailability>>()
                .put("routeNumber", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("routes")), "%" + value.toLowerCase() + "%"))
                .build());
    }

    public Iterable<RouteAvailability> list(final Pageable pageable) {
        return repository.findAll(null, pageable);
    }

    public Iterable<RouteAvailability> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        var routeAvailabilities = repository.findAll(spec, pageable);
        for (var routeAvailability : routeAvailabilities) {
            routeAvailability.setRoutes(routeAvailability.getRoutes().replaceAll(",", ", "));
        }
        return routeAvailabilities;
    }

    @Cacheable(value = "routeAvailability", key = "#routeNo + ':' + #day")
    public Optional<RouteAvailability> findByRouteNoAndDayCached(String routeNo, Integer day) {
        return repository.findByRouteNoAndDay(routeNo, day.toString());
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<RouteAvailability> findAll() {
        return repository.findAll();
    }

    public void save(RouteAvailability routeAvailability) {
        routeAvailability.setCreatedDateTime(LocalDateTime.now(ZoneId.of("Europe/Riga")));

        repository.save(routeAvailability);
        ClearCache.clearWebCache();
    }

    public void update(Long routeAvailabilityId, RouteAvailability routeAvailability) {
        var dbRouteAvailability = get(routeAvailabilityId);
        routeAvailability.setCreatedDateTime(dbRouteAvailability.getCreatedDateTime());

        repository.save(routeAvailability);
        ClearCache.clearWebCache();
    }

    public boolean isHoist(Optional<RouteAvailability> routeAvailability, CompositionType compositionType, String routeNo,
                           Station startStation, Station endStation) {
        if (routeAvailability.isPresent()) {
            if (routeAvailability.get().getIsExceptionRoad() && (startStation.getId() == 1L || endStation.getId() == 1L)) {
                return false;
            }
        } else {
            var defaultCompositionType = getDefaultCompositionType(routeNo);
            if (defaultCompositionType == null) {
                return false;
            }
        }

        if (compositionType == CompositionType.AC) {
            return (startStation.getAcHoist() && endStation.getAcHoist()) || (startStation.getLdzHoist() && endStation.getLdzHoist());
        } else if (compositionType == CompositionType.DV) {
            return startStation.getLdzHoist() && endStation.getLdzHoist();
        } else if (compositionType == CompositionType.EV16 || compositionType == CompositionType.PESA || compositionType == CompositionType.STADLER) {
            return StringUtils.isNotBlank(startStation.getPlatformTypes()) && startStation.getPlatformTypes().contains(PlatformType.AP.name())
                    && StringUtils.isNotBlank(endStation.getPlatformTypes()) && endStation.getPlatformTypes().contains(PlatformType.AP.name());
        }
        return false;
    }

    public boolean isForDisabledPeople(Optional<RouteAvailability> routeAvailability, CompositionType compositionType,
                                       String routeNo, Station startStation, Station endStation) {
        if (routeAvailability.isPresent()) {
            if (routeAvailability.get().getIsExceptionRoad() && (startStation.getId() == 1L || endStation.getId() == 1L)) {
                return false;
            }
        } else {
            var defaultCompositionType = getDefaultCompositionType(routeNo);
            if (defaultCompositionType == null) {
                return false;
            }
        }

        if (compositionType == CompositionType.DV || compositionType == CompositionType.AC) {
            return startStation.getLdzHoist() && endStation.getLdzHoist();
        } else if (compositionType == CompositionType.EV16 || compositionType == CompositionType.PESA || compositionType == CompositionType.STADLER) {
            return StringUtils.isNotBlank(startStation.getPlatformTypes()) && StringUtils.isNotBlank(endStation.getPlatformTypes())
                    && ((startStation.getPlatformTypes().contains(PlatformType.AP.name())
                        || startStation.getPlatformTypes().contains(PlatformType.PP.name()))
                    && (endStation.getPlatformTypes().contains(PlatformType.AP.name())
                        || endStation.getPlatformTypes().contains(PlatformType.PP.name())));
        }
        return false;
    }

    public boolean isBusReplacement(boolean isBus) {
        return !isBus;
    }

    public boolean isTransportationOfBicycle(boolean isBus) {
        return isBus;
    }

    public boolean isWc(JsonViewsPublic.WebRoutes.WebRoute webRoute, CompositionType compositionType, String routeNo) {
        if (compositionType == CompositionType.EV) {
            return false;
        } else if (compositionType == CompositionType.EV16 || compositionType == CompositionType.PESA || compositionType == CompositionType.STADLER || compositionType == CompositionType.AC) {
            return true;
        } else if (compositionType == CompositionType.DV) {
            var sanitaryArea = sanitaryAreaService.findByRouteNo(routeNo);
            if (sanitaryArea.isPresent()) {
                webRoute.setSanitaryZoneStationFrom(sanitaryArea.get().getStationFrom().getNameLv());
                webRoute.setSanitaryZoneStationTo(sanitaryArea.get().getStationTo().getNameLv());
            }
            return true;
        }
        return false;
    }

    public boolean isWifi() {
        return true;
    }

    public boolean isConditioner(CompositionType compositionType) {
        return compositionType == CompositionType.EV16 || compositionType == CompositionType.PESA || compositionType == CompositionType.STADLER || compositionType == CompositionType.AC;
    }

    public boolean isConductor() {
        return true;
    }

    public boolean isPet() {
        return true;
    }

    public CompositionType getDefaultCompositionType(String routeNo) {
        switch (routeNo.length()) {
            case 3 -> {
                return CompositionType.DV;
            }
            case 4 -> {
                return CompositionType.EV16;
            }
            default -> {
                return null;
            }
        }
    }
}
