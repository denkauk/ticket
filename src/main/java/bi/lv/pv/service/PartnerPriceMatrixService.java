package bi.lv.pv.service;

import bi.lv.pv.model.JsonViews;
import bi.lv.pv.model.distributionStation.DistributionStation;
import bi.lv.pv.model.partnerPriceMatrix.PartnerPrice;
import bi.lv.pv.model.partnerPriceMatrix.PartnerPriceMatrix;
import bi.lv.pv.model.partnerRoute.PartnerType;
import bi.lv.pv.repository.DistributionStationRepository;
import bi.lv.pv.repository.PartnerPriceMatrixRepository;
import com.google.common.collect.ImmutableMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PartnerPriceMatrixService extends BaseService<PartnerPriceMatrix, PartnerPriceMatrixRepository> {

    @Autowired
    private DistributionStationRepository distributionStationRepository;

    public PartnerPriceMatrixService() {
        super(PartnerPriceMatrix.class, new ImmutableMap.Builder<String, SearchMapping<PartnerPriceMatrix>>()
                .put("partnerType", value -> (p, cq, cb) -> cb.like(cb.lower(p.get("partnerType")), "%" + value.toLowerCase() + "%"))
                .build());
    }

    public Iterable<PartnerPriceMatrix> list(final Pageable pageable) {
        return repository.findAll(null, pageable);
    }

    public Iterable<PartnerPriceMatrix> list(final Map<String, String> search, Pageable pageable) {
        var spec = searchToSpec(search);
        return repository.findAll(spec, pageable);
    }

    public JsonViews.PartnerPriceMatrix getPriceMatrix(Long priceMatrixId) {
        List<List<PartnerPrice>> result = new ArrayList<>();
        List<DistributionStation> stations = distributionStationRepository.findAllByOrderByIndexAsc();
        List<PartnerPrice> prices = repository.getByFromStationInAndToStationIn(priceMatrixId, stations, stations);

        for (var toStation : stations) {
            List<PartnerPrice> row = new ArrayList<>();

            for (var fromStation : stations.subList(0, stations.indexOf(toStation))){
                var price = prices.stream().filter(pr -> pr.getFromStation() == fromStation && pr.getToStation() == toStation).findAny().orElse(new PartnerPrice(fromStation, toStation));
                row.add(price);
            }

            result.add(row);
        }

        return new JsonViews.PartnerPriceMatrix(stations, result);
    }

    public Optional<PartnerPrice> getPricesBetweenStations(Long fromStationId, Long toStationId, PartnerType type) {
        var price = repository.getByFromStationIdAndToStationId(fromStationId, toStationId, type);
        if (price.isEmpty()) {
            price = repository.getByFromStationIdAndToStationId(toStationId, fromStationId, type); // invert
        }

        return price;
    }

}
