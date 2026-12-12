package com.noor.app;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * When the recurring reminders fire. Pure calendar maths, no Android, so the tests can check the
 * exact instants: the 8pm fasting reminder, the salawat rhythm with its quiet hours, and the
 * morning/evening adhkar offsets from the prayer times.
 */
public final class Reminders {

    private Reminders() { }

    /** The next time the clock reads hour:minute in this timezone, today or tomorrow. */
    public static long nextDaily(long nowMillis, TimeZone tz, int hour, int minute) {
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(nowMillis);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= nowMillis) c.add(Calendar.DAY_OF_YEAR, 1);
        return c.getTimeInMillis();
    }

    /**
     * The next salawat reminder: now + everyHours, pushed into the awake window when quiet hours
     * are on. Never returns a moment in the past.
     */
    public static long nextSalawat(long nowMillis, TimeZone tz, int everyHours, boolean allDay,
                                   int quietStart, int quietEnd) {
        int every = Math.max(1, Math.min(12, everyHours));
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(nowMillis);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.HOUR_OF_DAY, every);
        if (!allDay) {
            int h = c.get(Calendar.HOUR_OF_DAY);
            if (h < quietStart) {
                c.set(Calendar.HOUR_OF_DAY, quietStart);
                c.set(Calendar.MINUTE, 0);
            } else if (h >= quietEnd) {
                c.add(Calendar.DAY_OF_YEAR, 1);
                c.set(Calendar.HOUR_OF_DAY, quietStart);
                c.set(Calendar.MINUTE, 0);
            }
        }
        if (c.getTimeInMillis() <= nowMillis + 60000L) {
            return nowMillis + (long) every * 3600000L;
        }
        return c.getTimeInMillis();
    }

    /** Morning adhkar: half an hour after Fajr (may pass 24 when Fajr is late). */
    public static double morningHour(double fajrHour) {
        return fajrHour + 0.5;
    }

    /** Evening adhkar: half an hour after Maghrib. */
    public static double eveningHour(double maghribHour) {
        return maghribHour + 0.5;
    }

    /** Converts a decimal hour of a given day into a timestamp, wrapping past midnight. */
    public static long atHour(long dayStartMillis, double hour, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(dayStartMillis);
        int h = (int) Math.floor(hour);
        int m = (int) Math.round((hour - h) * 60.0);
        if (m >= 60) { h += 1; m -= 60; }
        c.add(Calendar.DAY_OF_YEAR, h / 24);
        c.set(Calendar.HOUR_OF_DAY, h % 24);
        c.set(Calendar.MINUTE, m);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
