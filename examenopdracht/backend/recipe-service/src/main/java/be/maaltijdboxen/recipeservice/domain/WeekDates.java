package be.maaltijdboxen.recipeservice.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

public final class WeekDates {

    public static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");

    private WeekDates() {
    }

    public static LocalDate currentWeekStart() {
        return LocalDate.now(BRUSSELS).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public static boolean isMonday(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.MONDAY;
    }
}
