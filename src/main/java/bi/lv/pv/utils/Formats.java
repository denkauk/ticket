package bi.lv.pv.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Formats {
    public static final String timePattern = "HH:mm";
    public static final String datePattern = "dd.MM.yyyy";
    public static final String dateTimePattern = "HH:mm dd.MM.yyyy";
    public static final String dateTimePattern2 = "dd.MM.yyyy HH:mm";
    public static final String datePatternTicketCode = "yyyyMMdd";
    public static final DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern(timePattern);
    public static final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern(datePattern);
    public static final DateTimeFormatter dateTimeFormat = DateTimeFormatter.ofPattern(dateTimePattern);
    public static final DateTimeFormatter dateTimeFormat2 = DateTimeFormatter.ofPattern(dateTimePattern2);
    public static final DateTimeFormatter dateFormatTicketCode = DateTimeFormatter.ofPattern(datePatternTicketCode);

    public static String format(LocalDate date) {
        if (date == null) {
            return "";
        }
        return dateFormat.format(date);
    }

    public static String format(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        return dateTimeFormat2.format(time);
    }

    public static String formatTicketCode(LocalDate date) {
        if (date == null) {
            return "";
        }
        return dateFormatTicketCode.format(date);
    }
}
