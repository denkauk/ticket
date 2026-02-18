package bi.lv.pv.repository;

import bi.lv.pv.model.ticket.Trip;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TripRepository extends PagingAndSortingRepository<Trip, Long>, JpaSpecificationExecutor<Trip>, CrudRepository<Trip, Long> {

    List<Trip> getByOrderClientId(Long clientId);

    Optional<Trip> getByTripRefId(Long tripRefId);

    @Query(value = """
        select tr.*
        from trips tr
        join tickets t on t.trip_id = tr.id
        join ticket_types tt on tt.id = t.ticket_type_id
        join ticket_validation_events tve on tve.ticket_id = t.id
        where date(t.start_date_time) = ?1
        and date(t.expiration_date_time) = ?2
        and tt."type" = 'Special'
        and tt.special_type = 'Riga'
        and t."type" = 'PV'
        and tve.is_validated = true
    """, nativeQuery = true)
    List<Trip> findAllValidatedRVBTrips(LocalDate startDate, LocalDate endDate);
}
