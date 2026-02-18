package bi.lv.pv.model;

import com.fasterxml.jackson.annotation.JsonView;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

public class JsonViews {

    public interface Base {}

    public interface Station extends Base {}

    public interface Price extends Station {}

    @Getter
    @JsonView(PriceMatrix.class)
    public static class PriceMatrix implements Price {
        private List<bi.lv.pv.model.station.Station> stations = new ArrayList<>();
        private List<List<bi.lv.pv.model.priceMatrix.Price>> prices = new ArrayList<>();

        public PriceMatrix(List<bi.lv.pv.model.station.Station> stations, List<List<bi.lv.pv.model.priceMatrix.Price>> prices){
            this.stations = stations;
            this.prices = prices;
        }
    }

    @Getter
    @JsonView(PartnerPriceMatrix.class)
    public static class PartnerPriceMatrix implements Price {
        private List<bi.lv.pv.model.distributionStation.DistributionStation> stations = new ArrayList<>();
        private List<List<bi.lv.pv.model.partnerPriceMatrix.PartnerPrice>> prices = new ArrayList<>();

        public PartnerPriceMatrix(List<bi.lv.pv.model.distributionStation.DistributionStation> stations, List<List<bi.lv.pv.model.partnerPriceMatrix.PartnerPrice>> prices) {
            this.stations = stations;
            this.prices = prices;
        }
    }

    @Getter
    @NoArgsConstructor
    @JsonView(Dataflow.class)
    public static class Dataflow {
        private String ticketCode;
        private String ticketType;
        private Boolean isInDatabase;
        private List<String> logFiles = new ArrayList<>();

        public Dataflow(String ticketCode, String ticketType, Boolean isInDatabase, List<String> logFiles) {
            this.ticketCode = ticketCode;
            this.ticketType = ticketType;
            this.isInDatabase = isInDatabase;
            this.logFiles = logFiles;
        }
    }
}
