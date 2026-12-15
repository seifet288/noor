package com.noor.app;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * The day a prayer time belongs to.
 *
 * The app used to work out the times once, when a screen was built, and keep them for as long as
 * that screen lived. A phone that keeps the app in the background across midnight therefore kept
 * showing yesterday's times, and the "next prayer" countdown pointed at the wrong day. Every screen
 * that shows times now remembers the day it was built for and asks here whether that day is over.
 *
 * Pure Java so the tests can pin the exact instants either side of midnight.
 */
public final class DayChange {

    private DayChange() { }

    /** The local calendar day of a moment in a given zone, as yyyy-MM-dd. */
    public static String stamp(long millis, String tzId) {
        TimeZone tz = TimeZone.getTimeZone(tzId == null || tzId.length() == 0 ? "Africa/Cairo" : tzId);
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(millis);
        return String.format(Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    /** The local calendar day of now in the chosen governorate. */
    public static String now(String tzId) {
        return stamp(System.currentTimeMillis(), tzId);
    }

    /** True when the day a screen was built for is not the day it is now. */
    public static boolean changed(String shownDay, long millis, String tzId) {
        return shownDay == null || shownDay.length() == 0 || !shownDay.equals(stamp(millis, tzId));
    }

    public static boolean changed(String shownDay, String tzId) {
        return changed(shownDay, System.currentTimeMillis(), tzId);
    }

    /** The first moment of the next local day, used by the midnight rollover alarm. */
    public static long nextDayStart(long millis, String tzId) {
        TimeZone tz = TimeZone.getTimeZone(tzId == null || tzId.length() == 0 ? "Africa/Cairo" : tzId);
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_YEAR, 1);
        return c.getTimeInMillis();
    }
}
