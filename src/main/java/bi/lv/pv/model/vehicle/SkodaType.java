package bi.lv.pv.model.vehicle;

public enum SkodaType {
    SKODA_16Ev("16Ev"),
    SKODA_Ev16("Ev16");

    private final String value;

    SkodaType(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }
}
