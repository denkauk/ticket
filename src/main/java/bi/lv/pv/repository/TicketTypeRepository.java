package bi.lv.pv.repository;

import bi.lv.pv.model.ticketType.TicketType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;

public interface TicketTypeRepository extends PagingAndSortingRepository<TicketType, Long>, JpaSpecificationExecutor<TicketType>, CrudRepository<TicketType, Long>  {

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllActive();

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.specialType IS NULL OR (tt.specialType <> 'Lietuva' AND tt.specialType <> 'Riga'))
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllActiveExcludeLT_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.specialType IS NULL OR tt.specialType <> 'Lietuva')
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllActiveExcludeLTPlusRS_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.specialType IS NULL OR (tt.specialType <> 'Jurmala' AND tt.specialType <> 'Lietuva' AND tt.specialType <> 'Riga'))
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllTwoLineTicketsInZoneExcludeLT_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.specialType IS NULL OR (tt.specialType <> 'Jurmala' AND tt.specialType <> 'Lietuva'))
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllTwoLineTicketsInZoneExcludeLTPlusRS_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.specialType IS NULL OR (tt.specialType <> 'Jurmala' AND tt.specialType <> 'Lietuva' AND tt.specialType <> 'Riga'))
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllTwoLineTicketsOutZoneExcludeLT_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND tt.familyDiscountType = 'None'
        AND tt.type = 'Standard'
        AND tt.isBaggage = FALSE
        AND (tt.specialType IS NULL OR tt.specialType <> 'Lietuva')
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> getStandardTicketTypeExcludeLT_WebRoute();

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.type = 'Standard' AND (tt.familyDiscountType = 'None' OR tt.familyDiscountType = 'Family50' OR tt.familyDiscountType = 'Family90'))
        AND (tt.specialType IS NULL OR (tt.specialType <> 'Lietuva' AND tt.specialType <> 'Riga'))
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> getStandardAndBaggageAndFamilyTicketTypesExcludeLT_WebRoute();

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.type = 'Standard' AND (tt.familyDiscountType = 'None' OR tt.familyDiscountType = 'Family50' OR tt.familyDiscountType = 'Family90'))
        AND (tt.specialType IS NULL OR (tt.specialType <> 'Lietuva' AND tt.specialType <> 'Riga'))
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> getStandardAndBaggageAndFamilyTicketTypesExcludeLT_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.type = 'Standard' AND (tt.familyDiscountType = 'None' OR tt.familyDiscountType = 'Family50' OR tt.familyDiscountType = 'Family90'))
        AND (tt.specialType IS NULL OR tt.specialType <> 'Lietuva')
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> getStandardAndBaggageAndFamilyTicketTypesExcludeLTPlusRS_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.specialType IS NULL OR (tt.specialType <> 'Jurmala' AND tt.specialType <> 'Lietuva' AND tt.specialType <> 'Riga'))
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllNotSpecialExcludeLT_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.specialType IS NULL OR (tt.specialType <> 'Jurmala' AND tt.specialType <> 'Lietuva'))
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllNotSpecialExcludeLTPlusRS_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.specialType = 'Lietuva' OR (tt.isBaggage = TRUE AND (tt.specialType IS NULL OR (tt.specialType <> 'Lietuva' AND tt.specialType <> 'Riga'))))
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllForLTRouteCase_TicketPrice(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
        AND (tt.type = 'Time' OR (tt.type = 'Special' AND (tt.specialType = 'Lietuva' OR tt.specialType = 'Riga')) OR (tt.type = 'Standard' AND tt.isBaggage = TRUE))
        AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
            AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
            AND tt.exceptionDates <> ?1)
            OR tt.exceptionDates IS NULL)
        ORDER BY tt.orderIndex ASC
    """)
    List<TicketType> findAllForLTRouteCasePlusRS_TicketPrice(String onDate);

    @Query("""
        SELECT EXISTS (
            SELECT 1 FROM TicketType tt
            WHERE ((tt.activeFrom IS NULL OR tt.activeFrom <= CURRENT_DATE) AND (tt.activeTo IS NULL OR tt.activeTo >= CURRENT_DATE))
            AND tt.type = 'Special'
            AND tt.specialType = 'Riga'
            AND ((tt.exceptionDates NOT LIKE CONCAT(?1, ';%')
                AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1, ';%')
                AND tt.exceptionDates NOT LIKE CONCAT('%; ', ?1)
                AND tt.exceptionDates <> ?1)
                OR tt.exceptionDates IS NULL)
        )
    """)
    boolean allowSellRVBTicket_WebRoute(String onDate);

    @Query("""
        SELECT tt FROM TicketType tt
        WHERE tt.type = 'Special'
        AND tt.specialType = 'Jurmala'
    """)
    TicketType getJurmalaTicketType();
}