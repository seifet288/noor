package com.noor.app;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * The bug Saif reported on 15 Dec 2026: "المواعيد بتاعت الاذان مش بتتحدث كل يوم".
 *
 * Two things have to hold for the times to move with the calendar:
 *   1. the calculator gives a different set of times for each day and for each governorate;
 *   2. the screens notice that the day has changed, so they stop showing yesterday's numbers.
 * Point 2 is what was missing: the times were worked out once when a screen was built and kept
 * for the life of the process, so an app left in the background across midnight kept yesterday.
 */
public final class DailyUpdateTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String what, Object want, Object got) {
        if (String.valueOf(want).equals(String.valueOf(got))) passed++;
        else { failed++; System.out.println("FAIL " + what + ": want " + want + " got " + got); }
    }

    private static long at(String tzId, int y, int m, int d, int h, int min) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone(tzId));
        c.clear();
        c.set(y, m - 1, d, h, min, 0);
        return c.getTimeInMillis();
    }

    private static double[] times(int y, int m, int d, double lat, double lon, String tz, int method) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone(tz));
        c.clear();
        c.set(y, m - 1, d, 12, 0, 0);
        return PrayerCalculator.computeFor(c, lat, lon, tz, method);
    }

    private static String hhmm(double hours) {
        return PrayerCalculator.format24(hours);
    }

    /** How many of the six times differ between two sets, ignoring seconds. */
    private static int differences(double[] a, double[] b) {
        int n = 0;
        for (int i = 0; i < a.length; i++) if (!hhmm(a[i]).equals(hhmm(b[i]))) n++;
        return n;
    }

    public static void main(String[] args) {
        final String CAIRO = "Africa/Cairo";
        final double GIZA_LAT = 30.0094, GIZA_LON = 31.2086;      // الجيزة
        final double ALEX_LAT = 31.2001, ALEX_LON = 29.9187;      // الإسكندرية
        final double ASWAN_LAT = 24.0889, ASWAN_LON = 32.8998;    // أسوان
        final int EGYPT = 2;                                      // الهيئة المصرية العامة للمساحة

        // 1. Two different days, same governorate: the times must move.
        double[] d15 = times(2026, 12, 15, GIZA_LAT, GIZA_LON, CAIRO, EGYPT);
        double[] d16 = times(2026, 12, 16, GIZA_LAT, GIZA_LON, CAIRO, EGYPT);
        double[] d17 = times(2026, 12, 17, GIZA_LAT, GIZA_LON, CAIRO, EGYPT);
        System.out.println("الجيزة 15/12: " + line(d15));
        System.out.println("الجيزة 16/12: " + line(d16));
        System.out.println("الجيزة 17/12: " + line(d17));
        check("two days differ (Giza)", true, differences(d15, d16) > 0);
        check("next day differs again", true, differences(d16, d17) > 0);

        // 2. Two different governorates, same day: the times must move.
        double[] alex15 = times(2026, 12, 15, ALEX_LAT, ALEX_LON, CAIRO, EGYPT);
        double[] aswan15 = times(2026, 12, 15, ASWAN_LAT, ASWAN_LON, CAIRO, EGYPT);
        System.out.println("الإسكندرية 15/12: " + line(alex15));
        System.out.println("أسوان 15/12: " + line(aswan15));
        check("two governorates differ (Alexandria vs Giza)", true, differences(d15, alex15) >= 3);
        check("two governorates differ (Aswan vs Giza)", true, differences(d15, aswan15) >= 3);
        check("Alexandria differs from Aswan", true, differences(alex15, aswan15) >= 3);

        // 3. Both governorates also move from one day to the next.
        check("Alexandria moves to the next day", true,
                differences(alex15, times(2026, 12, 16, ALEX_LAT, ALEX_LON, CAIRO, EGYPT)) > 0);
        check("Aswan moves to the next day", true,
                differences(aswan15, times(2026, 12, 16, ASWAN_LAT, ASWAN_LON, CAIRO, EGYPT)) > 0);

        // 4. Every day's set is still in the right order and on the right date.
        for (double[] t : new double[][]{d15, d16, d17, alex15, aswan15}) {
            check("ordered", true, t[0] < t[1] && t[1] < t[2] && t[2] < t[3] && t[3] < t[4] && t[4] < t[5]);
        }

        // 5. The screens' day guard: the day a screen was built for.
        String before = DayChange.stamp(at(CAIRO, 2026, 12, 15, 23, 59), CAIRO);
        String after = DayChange.stamp(at(CAIRO, 2026, 12, 16, 0, 1), CAIRO);
        check("stamp on 15 Dec", "2026-12-15", before);
        check("stamp on 16 Dec", "2026-12-16", after);
        check("midnight counts as a new day", true,
                DayChange.changed(before, at(CAIRO, 2026, 12, 16, 0, 1), CAIRO));
        check("same day does not count as a new day", false,
                DayChange.changed(before, at(CAIRO, 2026, 12, 15, 23, 59), CAIRO));
        check("a screen with no day yet is rebuilt", true, DayChange.changed(null, at(CAIRO, 2026, 12, 15, 9, 0), CAIRO));
        // Cairo is UTC+2 in December, so 22:30 UTC on the 15th is 00:30 on the 16th there: the
        // guard must follow the governorate's zone, not the device's.
        check("zone decides the day, not the device default", "2026-12-16",
                DayChange.stamp(at("UTC", 2026, 12, 15, 22, 30), CAIRO));
        check("21:30 UTC is still the 15th in Cairo", "2026-12-15",
                DayChange.stamp(at("UTC", 2026, 12, 15, 21, 30), CAIRO));
        check("next day starts at local midnight", "2026-12-16",
                DayChange.stamp(DayChange.nextDayStart(at(CAIRO, 2026, 12, 15, 10, 0), CAIRO), CAIRO));
        check("next day start is midnight exactly", "00:00",
                PrayerCalculator.format24(hoursOfDay(DayChange.nextDayStart(at(CAIRO, 2026, 12, 15, 10, 0), CAIRO), CAIRO)));

        System.out.println("passed: " + passed + "  failed: " + failed);
        System.out.println(failed == 0 ? "ALL PASS" : "TESTS FAILED");
        if (failed != 0) System.exit(1);
    }

    private static String line(double[] t) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < t.length; i++) sb.append(PrayerCalculator.NAMES[i]).append(" ").append(hhmm(t[i])).append("  ");
        return sb.toString();
    }

    private static double hoursOfDay(long millis, String tzId) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone(tzId));
        c.setTimeInMillis(millis);
        return c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0;
    }
}
