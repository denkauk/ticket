package bi.lv.pv.repository;

import bi.lv.pv.model.card.Card;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface CardRepository extends PagingAndSortingRepository<Card, Long>, JpaSpecificationExecutor<Card>, CrudRepository<Card, Long> {

    Card findByCardNumberAndPersCodeHash(String cardNumber, String persCodeHash);

    Card findByCardNumber(String cardNumber);

}
