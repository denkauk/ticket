package bi.lv.pv.service;

import bi.lv.pv.model.platform.Platform;
import bi.lv.pv.repository.PlatformRepository;
import bi.lv.pv.utils.Formats;
import com.google.common.collect.ImmutableMap;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;

@Service
public class PlatformService extends BaseService<Platform, PlatformRepository>{

    public PlatformService() {
        super(Platform.class, new ImmutableMap.Builder<String, SearchMapping<Platform>>()
                .put("platformNumber", value -> (p, cq, cb) -> cb.like(p.get("platformNumber"), value))
                .put("routeNumber", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("routes")), "%" + value.toLowerCase() + "%"))
                .put("date", value -> (p, cq, cb) -> cb.and(cb.lessThanOrEqualTo(p.get("dateFrom"), LocalDate.parse(value, Formats.dateFormat)), cb.greaterThanOrEqualTo(p.get("dateTo"), LocalDate.parse(value, Formats.dateFormat))))
                .build());
    }

    public Iterable<Platform> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<Platform> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        var platforms = repository.findAll(spec, pageable);
        for (var platform : platforms) {
            platform.setRoutes(platform.getRoutes().replaceAll(",", ", "));
        }
        return platforms;
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<Platform> findAll(){
        return repository.findAll();
    }

    public Optional<Platform> findByRoutePlanNumber(LocalDate onDate, String routePlanNumber) {
        return repository.findByRoutePlanNumber(onDate, routePlanNumber);
    }

    public void save(Platform platform) {
        var routeNumbers = platform.getRoutes().split(",");
        var missingRoutes = repository.findMissingRouteNumbers(platform.getDateFrom(), platform.getDateTo(), routeNumbers);
        platform.setMissingRoutes(String.join(",", missingRoutes));
        platform.setCreatedDateTime(LocalDateTime.now(ZoneId.of("Europe/Riga")));

        repository.save(platform);
    }

    public void update(Long platformId, Platform platform) {
        var dbPlatform = get(platformId);
        var routeNumbers = platform.getRoutes().split(",");
        var missingRoutes = repository.findMissingRouteNumbers(platform.getDateFrom(), platform.getDateTo(), routeNumbers);
        platform.setMissingRoutes(String.join(",", missingRoutes));
        platform.setCreatedDateTime(dbPlatform.getCreatedDateTime());

        repository.save(platform);
    }
}
