package bi.lv.pv.service;

import bi.lv.pv.model.ticketType.TicketSpecialType;
import bi.lv.pv.model.ticketType.TicketSubType;
import bi.lv.pv.model.ticketType.TicketType;
import bi.lv.pv.repository.TicketTypeRepository;
import com.google.common.collect.ImmutableMap;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class TicketTypeService extends BaseService<TicketType, TicketTypeRepository>{

    public TicketTypeService(){
        super(TicketType.class, new ImmutableMap.Builder<String, SearchMapping<TicketType>>()
                .put("nameLv", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("nameLv")), "%" + value.toLowerCase() + "%"))
                .put("type", value -> (p, cq, cb) -> cb.equal(p.get("type"), TicketSubType.valueOf(value)))
                .put("specialType", value -> (p, cq, cb) -> cb.equal(p.get("specialType"), TicketSpecialType.valueOf(value)))
                .put("isBaggage", value -> (p, cq, cb) -> cb.equal(p.get("isBaggage"), true))
                .build());
    }

    public Iterable<TicketType> list(final Pageable pageable){
        return repository.findAll(null, pageable);
    }

    public Iterable<TicketType> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    @Transactional
    public void delete(final Long id) {
        repository.deleteById(id);
    }

    public List<TicketType> findAllActive(){
        return repository.findAllActive();
    }

    public List<TicketType> findAllActiveExcludeLT_TicketPrice(String onDate){
        return repository.findAllActiveExcludeLT_TicketPrice(onDate);
    }

    public List<TicketType> findAllActiveExcludeLTPlusRS_TicketPrice(String onDate){
        return repository.findAllActiveExcludeLTPlusRS_TicketPrice(onDate);
    }

    public List<TicketType> findAllNotSpecialExcludeLT_TicketPrice(String onDate){
        return repository.findAllNotSpecialExcludeLT_TicketPrice(onDate);
    }

    public List<TicketType> findAllNotSpecialExcludeLTPlusRS_TicketPrice(String onDate){
        return repository.findAllNotSpecialExcludeLTPlusRS_TicketPrice(onDate);
    }

    public List<TicketType> findAllTwoLineTicketsInZoneExcludeLT_TicketPrice(String onDate){
        return repository.findAllTwoLineTicketsInZoneExcludeLT_TicketPrice(onDate);
    }

    public List<TicketType> findAllTwoLineTicketsInZoneExcludeLTPlusRS_TicketPrice(String onDate){
        return repository.findAllTwoLineTicketsInZoneExcludeLTPlusRS_TicketPrice(onDate);
    }

    public List<TicketType> findAllTwoLineTicketsOutZoneExcludeLT_TicketPrice(String onDate){
        return repository.findAllTwoLineTicketsOutZoneExcludeLT_TicketPrice(onDate);
    }

    public List<TicketType> getStandardTicketTypeExcludeLT_WebRoute(){
        return repository.getStandardTicketTypeExcludeLT_WebRoute();
    }

    public List<TicketType> getStandardAndBaggageAndFamilyTicketTypesExcludeLT_WebRoute() {
        return repository.getStandardAndBaggageAndFamilyTicketTypesExcludeLT_WebRoute();
    }

    public List<TicketType> getStandardAndBaggageAndFamilyTicketTypesExcludeLT_TicketPrice(String onDate) {
        return repository.getStandardAndBaggageAndFamilyTicketTypesExcludeLT_TicketPrice(onDate);
    }

    public List<TicketType> getStandardAndBaggageAndFamilyTicketTypesExcludeLTPlusRS_TicketPrice(String onDate) {
        return repository.getStandardAndBaggageAndFamilyTicketTypesExcludeLTPlusRS_TicketPrice(onDate);
    }

    public List<TicketType> findAllForLTRouteCase_TicketPrice(String onDate){
        return repository.findAllForLTRouteCase_TicketPrice(onDate);
    }

    public List<TicketType> findAllForLTRouteCasePlusRS_TicketPrice(String onDate){
        return repository.findAllForLTRouteCasePlusRS_TicketPrice(onDate);
    }

    public boolean allowSellRVBTicket_WebRoute(String onDate) {
        return repository.allowSellRVBTicket_WebRoute(onDate);
    }

    public TicketType getJurmalaTicketType() {
        return repository.getJurmalaTicketType();
    }
}
