package bi.lv.pv.repository;

import bi.lv.pv.model.publicHolidays.PublicHolidays;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface PublicHolidaysRepository extends PagingAndSortingRepository<PublicHolidays, Long>, JpaSpecificationExecutor<PublicHolidays>, CrudRepository<PublicHolidays, Long> {
}
