package bi.lv.pv.repository;

import bi.lv.pv.model.vehicle.Carriage;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;

public interface CarriageRepository extends PagingAndSortingRepository<Carriage, Long>, JpaSpecificationExecutor<Carriage>, CrudRepository<Carriage, Long> {

    List<Carriage> findAllByQrCode(String qrCode);

}
