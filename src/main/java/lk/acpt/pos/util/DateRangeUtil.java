package lk.acpt.pos.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

public final class DateRangeUtil {

    public static final ZoneId COLOMBO_ZONE = ZoneId.of("Asia/Colombo");

    private DateRangeUtil() {
    }

    public static LocalDate today() {
        return LocalDate.now(COLOMBO_ZONE);
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(COLOMBO_ZONE);
    }

    public static LocalDateTime startOfDay(LocalDate date) {
        return date.atStartOfDay();
    }

    public static LocalDateTime endOfDay(LocalDate date) {
        return date.atTime(LocalTime.MAX);
    }

    public static LocalDate startOfWeek(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public static LocalDate endOfWeek(LocalDate date) {
        return date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    }

    public static LocalDate startOfMonth(int year, int month) {
        return YearMonth.of(year, month).atDay(1);
    }

    public static LocalDate endOfMonth(int year, int month) {
        return YearMonth.of(year, month).atEndOfMonth();
    }
}
