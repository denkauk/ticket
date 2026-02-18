package bi.lv.pv.service;

import bi.lv.pv.model.platform_exception.PlatformException;
import bi.lv.pv.repository.PlatformExceptionRepository;
import bi.lv.pv.utils.ClearCache;
import bi.lv.pv.utils.Formats;
import com.google.common.collect.ImmutableMap;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

@Service
public class PlatformExceptionService extends BaseService<PlatformException, PlatformExceptionRepository>{

    public PlatformExceptionService() {
        super(PlatformException.class, new ImmutableMap.Builder<String, SearchMapping<PlatformException>>()
                .put("platformNumber", value -> (p, cq, cb) -> cb.like(p.get("platformNumber"), value))
                .put("routeNumber", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("routes")), "%" + value.toLowerCase() + "%"))
                .put("date", value -> (p, cq, cb) -> cb.like(p.get("dates"), "%" + value + "%"))
                .build());
    }

    public Iterable<PlatformException> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<PlatformException> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        var platformExceptions = repository.findAll(spec, pageable);
        for (var platformException : platformExceptions) {
            platformException.setRoutes(platformException.getRoutes().replaceAll(",", ", "));
        }
        return platformExceptions;
    }

    @Cacheable(value = "platformException", key = "#onDate + ':' + #routePlanNumber")
    public Optional<PlatformException> findByRoutePlanNumberCached(String onDate, String routePlanNumber) {
        return repository.findByRoutePlanNumber(onDate, routePlanNumber);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<PlatformException> findAll(){
        return repository.findAll();
    }

    public void save(PlatformException platformException) {
        var dates = Arrays.stream(platformException.getDates().split("; "))
                .map(date -> LocalDate.parse(date, Formats.dateFormat)).toArray(LocalDate[]::new);
        var routeNumbers = platformException.getRoutes().split(",");
        var missingRoutes = repository.findMissingRouteNumbers(dates, routeNumbers);
        platformException.setMissingRoutes(String.join(",", missingRoutes));
        platformException.setCreatedDateTime(LocalDateTime.now(ZoneId.of("Europe/Riga")));

        repository.save(platformException);
        ClearCache.clearWebCache();
    }

    public void update(Long platformExceptionId, PlatformException platformException) {
        var dbPlatformException = get(platformExceptionId);
        var dates = Arrays.stream(platformException.getDates().split("; "))
                .map(date -> LocalDate.parse(date, Formats.dateFormat)).toArray(LocalDate[]::new);
        var routeNumbers = platformException.getRoutes().split(",");
        var missingRoutes = repository.findMissingRouteNumbers(dates, routeNumbers);
        platformException.setMissingRoutes(String.join(",", missingRoutes));
        platformException.setCreatedDateTime(dbPlatformException.getCreatedDateTime());

        repository.save(platformException);
        ClearCache.clearWebCache();
    }
}
