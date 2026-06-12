package com.group12.miata.util;

/** Converts engine tick counts into an in-game calendar date for display. */
public final class GameCalendar {
    public static final int DAYS_PER_MONTH = 30;
    public static final int MONTHS_PER_YEAR = 12;
    public static final int START_YEAR = 2024;

    private static final String[] MONTH_NAMES = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private GameCalendar() {
    }

    public static int daysPerYear() {
        return DAYS_PER_MONTH * MONTHS_PER_YEAR;
    }

    public static int ticksPerYear() {
        return daysPerYear();
    }

    public static String format(long tickCount) {
        int dayOfYear = (int) (tickCount % daysPerYear());
        int year = START_YEAR + (int) (tickCount / daysPerYear());

        int month = dayOfYear / DAYS_PER_MONTH;
        int day = (dayOfYear % DAYS_PER_MONTH) + 1;

        return MONTH_NAMES[month] + " " + day + ", " + year;
    }
}
