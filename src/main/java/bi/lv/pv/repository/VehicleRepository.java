package bi.lv.pv.repository;

import bi.lv.pv.model.vehicle.Vehicle;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.Optional;

public interface VehicleRepository extends PagingAndSortingRepository<Vehicle, Long>, JpaSpecificationExecutor<Vehicle>, CrudRepository<Vehicle, Long> {

    Optional<Vehicle> findByRegistrationNo(String regNo);

}
