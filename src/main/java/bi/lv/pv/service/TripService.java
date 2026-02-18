package bi.lv.pv.service;

import bi.lv.pv.model.ticket.Trip;
import bi.lv.pv.model.ticket.ViviType;
import bi.lv.pv.repository.TripRepository;
import bi.lv.pv.utils.Formats;
import com.google.common.collect.ImmutableMap;
import jakarta.persistence.criteria.JoinType;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class TripService extends BaseService<Trip, TripRepository>{

    public TripService() {
        super(Trip.class, new ImmutableMap.Builder<String, SearchMapping<Trip>>()
                .put("date", value -> (p, cq, cb) -> {
                    var tickets = p.join("tickets", JoinType.LEFT);
                    return cb.and(
                            cb.isNotEmpty(p.get("tickets")),
                            cb.equal(
                                    cb.function("DATE", LocalDate.class, tickets.get("startDateTime")),
                                    LocalDate.parse(value, Formats.dateFormat)
                            )
                    );
                })
                .put("ticketType", value -> (p, cq, cb) -> {
                    var tickets = p.join("tickets", JoinType.LEFT);
                    var ticketType = tickets.join("ticketType", JoinType.LEFT);
                    return cb.and(
                            cb.isNotEmpty(p.get("tickets")),
                            cb.equal(ticketType.get("id"), value)
                    );
                })
                .put("code", value -> (p, cq, cb) -> {
                    var tickets = p.join("tickets", JoinType.LEFT);
                    return cb.and(
                            cb.isNotEmpty(p.get("tickets")),
                            cb.like(cb.lower(tickets.get("code")), "%" + value.toLowerCase() + "%")
                    );
                })
                .build());
    }

    public Iterable<Trip> list(final Map<String, String> search, Pageable pageable) {
        if (search == null || search.isEmpty() || StringUtils.isBlank(search.get("date"))) {
            return Page.empty(pageable);
        }
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    public List<Trip> getByClientId(Long clientId){
        return repository.getByOrderClientId(clientId);
    }

    public Optional<Trip> getByTripRefId(Long tripRefId) {
        return repository.getByTripRefId(tripRefId);
    }

    public List<Trip> findAllValidatedRVBTrips(LocalDate startDate, LocalDate endDate) {
        return repository.findAllValidatedRVBTrips(startDate, endDate);
    }
}
