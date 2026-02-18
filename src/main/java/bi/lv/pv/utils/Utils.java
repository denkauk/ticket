package bi.lv.pv.utils;

import bi.lv.pv.model.User;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.text.DecimalFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class Utils {

    public static User getCurrentUser() {
        final var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof UsernamePasswordAuthenticationToken token) {
            return (User) auth.getPrincipal();
        }
        return null;
    }

    public static String getSiteURL(HttpServletRequest request) {
        String siteURL = request.getRequestURL().toString();
        return siteURL.replace(request.getServletPath(), "");
    }

    public static List<Integer> pagination(final int totalPages, final int currentPage) {
        if (totalPages <= 10) {
            return IntStream.rangeClosed(1, totalPages).boxed().collect(Collectors.toList());
        }
        if (currentPage < 6) {
            return List.of(1, 2, 3, 4, 5, 6, -1, totalPages);
        }
        if (currentPage > totalPages - 5) {
            return List.of(1, -1, totalPages - 5, totalPages - 4, totalPages - 3, totalPages - 2, totalPages - 1, totalPages);
        }
        return List.of(1, -1, currentPage - 2, currentPage - 1, currentPage, currentPage + 1, currentPage + 2, -1, totalPages);
    }

    public static String numberWithSign(final Double num){
        return new DecimalFormat("+#.00;-#.00").format(num);
    }

    public static Long localDateTimeToEpochSecond(LocalDateTime dateTime) {
        return dateTime.atZone(ZoneId.of("Europe/Riga")).toInstant().getEpochSecond();
    }

    public static LocalDateTime epochSecondToLocalDateTime(Long epochSecond) {
        return Instant.ofEpochSecond(epochSecond).atZone(ZoneId.of("Europe/Riga")).toLocalDateTime();
    }

    public static LocalDateTime epochSecondToLocalDateTime(Integer epochSecond) {
        return Instant.ofEpochSecond(epochSecond).atZone(ZoneId.of("Europe/Riga")).toLocalDateTime();
    }

    public static LocalDateTime epochMilliToLocalDateTime(Long epochSecond) {
        return Instant.ofEpochMilli(epochSecond).atZone(ZoneId.of("Europe/Riga")).toLocalDateTime();
    }

    public static LocalDateTime epochMilliToLocalDateTime(Integer epochSecond) {
        return Instant.ofEpochMilli(epochSecond).atZone(ZoneId.of("Europe/Riga")).toLocalDateTime();
    }

    public static boolean isNumber(String str) {
        try {
            Integer.parseInt(str);
        } catch (NumberFormatException | NullPointerException e) {
            return false;
        }
        return true;
    }

    public static boolean isNotNumber(String str) {
        try {
            Integer.parseInt(str);
        } catch (NumberFormatException | NullPointerException e) {
            return true;
        }
        return false;
    }

    public static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        lat1 = Math.toRadians(lat1);
        lat2 = Math.toRadians(lat2);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.asin(Math.sqrt(a));

        return R * c;
    }

    public static int matrixIndex(int n) {
        if (n < 1) {
            return 0;
        }

        var result = 0;
        for (var i = 1; i <= n; i++) {
            result += i;
        }
        return result;
    }
}
