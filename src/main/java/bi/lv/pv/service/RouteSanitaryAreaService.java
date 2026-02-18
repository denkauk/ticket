package bi.lv.pv.service;

import bi.lv.pv.model.routeSanitaryArea.RouteSanitaryArea;
import bi.lv.pv.repository.RouteSanitaryAreaRepository;
import bi.lv.pv.utils.ClearCache;
import com.google.common.collect.ImmutableMap;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;

@Service
public class RouteSanitaryAreaService extends BaseService<RouteSanitaryArea, RouteSanitaryAreaRepository> {

    public RouteSanitaryAreaService() {
        super(RouteSanitaryArea.class, new ImmutableMap.Builder<String, SearchMapping<RouteSanitaryArea>>()
                .put("routeNumber", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("routes")), "%" + value.toLowerCase() + "%"))
                .build());
    }

    public Iterable<RouteSanitaryArea> list(final Pageable pageable) {
        return repository.findAll(null, pageable);
    }

    public Iterable<RouteSanitaryArea> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        var routeSanitaryAreas = repository.findAll(spec, pageable);
        for (var routeSanitaryArea : routeSanitaryAreas) {
            routeSanitaryArea.setRoutes(routeSanitaryArea.getRoutes().replaceAll(",", ", "));
        }
        return routeSanitaryAreas;
    }

    public Optional<RouteSanitaryArea> findByRouteNo(String routeNo) {
        return repository.findByRouteNo(routeNo);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public Iterable<RouteSanitaryArea> findAll() {
        return repository.findAll();
    }

    public void save(RouteSanitaryArea routeSanitaryArea) {
        routeSanitaryArea.setCreatedDateTime(LocalDateTime.now(ZoneId.of("Europe/Riga")));

        repository.save(routeSanitaryArea);
        ClearCache.clearWebCache();
    }

    public void update(Long routeSanitaryAreaId, RouteSanitaryArea routeSanitaryArea) {
        var dbRouteSanitaryArea = get(routeSanitaryAreaId);
        routeSanitaryArea.setCreatedDateTime(dbRouteSanitaryArea.getCreatedDateTime());

        repository.save(routeSanitaryArea);
        ClearCache.clearWebCache();
    }
}
