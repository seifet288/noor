package com.noor.app;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * JVM tests for the prayer times the reminders are built on. The expected values are the ones the
 * app itself showed on the device for Cairo on 12 Dec 2026 (Fajr 05:09, Dhuhr 11:49, Asr 14:37,
 * Maghrib 16:56, Isha 18:19), so a change in the calculator shows up here.
 */
public final class PrayerTimesTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String what, Object want, Object got) {
        if (String.valueOf(want).equals(String.valueOf(got))) passed++;
        else { failed++; System.out.println("FAIL " + what + ": want " + want + " got " + got); }
    }

    private static int minutes(double hours) {
        return (int) Math.round(hours * 60.0);
    }

    public static void main(String[] args) {
        TimeZone tz = TimeZone.getTimeZone("Africa/Cairo");
        Calendar day = Calendar.getInstance(tz);
        day.clear();
        day.set(2026, Calendar.DECEMBER, 12, 12, 0, 0);

        // Cairo, Egyptian General Authority method (2), the app's default
        double[] t = PrayerCalculator.computeFor(day, 30.0131, 31.2089, "Africa/Cairo", 2);

        int fajr = minutes(t[0]), sunrise = minutes(t[1]), dhuhr = minutes(t[2]);
        int asr = minutes(t[3]), maghrib = minutes(t[4]), isha = minutes(t[5]);
        check("fajr near 05:09", true, Math.abs(fajr - (5 * 60 + 9)) <= 4);
        check("sunrise after fajr", true, sunrise > fajr);
        check("dhuhr near 11:49", true, Math.abs(dhuhr - (11 * 60 + 49)) <= 4);
        check("asr near 14:37", true, Math.abs(asr - (14 * 60 + 37)) <= 4);
        check("maghrib near 16:56", true, Math.abs(maghrib - (16 * 60 + 56)) <= 4);
        check("isha near 18:19", true, Math.abs(isha - (18 * 60 + 19)) <= 4);
        // the order every day must keep
        check("times are ordered", true, fajr < sunrise && sunrise < dhuhr && dhuhr < asr && asr < maghrib && maghrib < isha);
        // a summer day must be different from a winter one, and still ordered
        Calendar summer = Calendar.getInstance(tz);
        summer.clear();
        summer.set(2026, Calendar.JUNE, 21, 12, 0, 0);
        double[] s = PrayerCalculator.computeFor(summer, 30.0131, 31.2089, "Africa/Cairo", 2);
        check("summer fajr is earlier than winter", true, minutes(s[0]) < fajr);
        check("summer maghrib is later than winter", true, minutes(s[4]) > maghrib);
        // formatting keeps two digits
        check("format 5:09", "05:09", PrayerCalculator.format24(5.15));
        check("format 18:19", "18:19", PrayerCalculator.format24(18.3167));

        System.out.println("passed: " + passed + "  failed: " + failed);
        System.out.println(failed == 0 ? "ALL PASS" : "TESTS FAILED");
        if (failed != 0) System.exit(1);
    }
}
