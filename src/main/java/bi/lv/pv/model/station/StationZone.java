package bi.lv.pv.model.station;

public enum StationZone {
    A(1),
    B(2),
    C(3),
    D(4),
    E(5);

    private final Integer value;

    StationZone(Integer val) {
        this.value = val;
    }

    public static StationZone zoneByValue(Integer val){
        for (StationZone zone : values()) {
            if (zone.value.equals(val))
                return zone;
        }

        return null;
    }

    public Integer getValue(){
        return this.value;
    }
}
