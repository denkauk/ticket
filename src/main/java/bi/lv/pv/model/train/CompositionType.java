package bi.lv.pv.model.train;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
public enum CompositionType {
    @JsonProperty("AC")
    AC("AC"),
    @JsonProperty("DV")
    DV("DV"),
    @JsonProperty("EV")
    EV("EV"),
    @JsonProperty("16Ev")
    EV16("16Ev"),
    @JsonProperty("PESA")
    PESA("PESA"),
    @JsonProperty("Stadler")
    STADLER("Stadler");

    private final String value;

    CompositionType(String value) {
        this.value = value;
    }

}
