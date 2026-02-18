package bi.lv.pv.model.ticketType;

import java.util.List;

public class ATDTicketName {
    public static final String STANDARD = "Biļete vienam braucienam uz vienu reisu bez garantētas sēdvietas";
    public static final String STANDARD_FAMILY_50 = "3+ / Goda - pieaugušajam 50% bez garantētas sēdvietas uz konkrētu reisu";
    public static final String STANDARD_FAMILY_90 = "3+ / Goda - bērnam 90% bez garantētas sēdvietas uz konkrētu reisu";
    public static final String STANDARD_FAMILY_100 = "3+ / Goda - 100% svētku bez garantētas sēdvietas uz konkrētu reisu";
    public static final String TIME = "Biļete vienam braucienam bez garantētas sēdvietas";
    public static final String TIME_BAGGAGE = "Bagāžas vienam braucienam";
    public static final String TIME_FAMILY_50 = "3+ / Goda - pieaugušajam 50% bez garantētas sēdvietas";
    public static final String TIME_FAMILY_90 = "3+ / Goda - bērnam 90% bez garantētas sēdvietas";
    public static final String TIME_FAMILY_100 = "3+ / Goda - 100% svētku bez garantētas sēdvietas";

    public static List<String> values() {
        return List.of(STANDARD, STANDARD_FAMILY_50, STANDARD_FAMILY_90, STANDARD_FAMILY_100,
                TIME, TIME_BAGGAGE, TIME_FAMILY_50, TIME_FAMILY_90, TIME_FAMILY_100);
    }
}
