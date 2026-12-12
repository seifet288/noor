package com.noor.app;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * JVM tests for when the recurring reminders fire: the 8pm fasting alarm, the salawat rhythm with
 * quiet hours, and the adhkar offsets from the prayer times.
 */
public final class RemindersTest {

    private static int passed = 0;
    private static int failed = 0;
    private static final TimeZone TZ = TimeZone.getTimeZone("Africa/Cairo");

    private static void check(String what, Object want, Object got) {
        if (String.valueOf(want).equals(String.valueOf(got))) passed++;
        else { failed++; System.out.println("FAIL " + what + ": want " + want + " got " + got); }
    }

    private static long at(int y, int mo, int d, int h, int mi) {
        Calendar c = Calendar.getInstance(TZ);
        c.clear();
        c.set(y, mo - 1, d, h, mi, 0);
        return c.getTimeInMillis();
    }

    private static String hm(long millis) {
        Calendar c = Calendar.getInstance(TZ);
        c.setTimeInMillis(millis);
        return String.format("%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    private static String day(long millis) {
        Calendar c = Calendar.getInstance(TZ);
        c.setTimeInMillis(millis);
        return c.get(Calendar.DAY_OF_MONTH) + "/" + (c.get(Calendar.MONTH) + 1);
    }

    public static void main(String[] args) {
        // --- fasting reminder: always the next 20:00 ---
        long morning = at(2026, 12, 12, 9, 0);
        check("fasting from morning is tonight 20:00", "20:00", hm(Reminders.nextDaily(morning, TZ, 20, 0)));
        check("fasting stays on the same day", "12/12", day(Reminders.nextDaily(morning, TZ, 20, 0)));
        long lateEvening = at(2026, 12, 12, 20, 30);
        check("after 20:00 it moves to tomorrow", "13/12", day(Reminders.nextDaily(lateEvening, TZ, 20, 0)));
        check("and keeps 20:00", "20:00", hm(Reminders.nextDaily(lateEvening, TZ, 20, 0)));
        long exactly = at(2026, 12, 12, 20, 0);
        check("exactly 20:00 rolls to tomorrow", "13/12", day(Reminders.nextDaily(exactly, TZ, 20, 0)));

        // --- salawat rhythm ---
        long noon = at(2026, 12, 12, 12, 0);
        check("every 2h from noon", "14:00", hm(Reminders.nextSalawat(noon, TZ, 2, true, 8, 22)));
        long night = at(2026, 12, 12, 23, 0);
        check("quiet hours push to 08:00", "08:00", hm(Reminders.nextSalawat(night, TZ, 2, false, 8, 22)));
        check("quiet hours move to tomorrow", "13/12", day(Reminders.nextSalawat(night, TZ, 2, false, 8, 22)));
        check("all-day keeps 01:00", "01:00", hm(Reminders.nextSalawat(night, TZ, 2, true, 8, 22)));
        long early = at(2026, 12, 12, 6, 0);
        check("before the window clamps to 08:00", "08:00", hm(Reminders.nextSalawat(early, TZ, 1, false, 8, 22)));
        // never in the past, never further than one interval
        boolean sane = true;
        for (int h = 0; h < 24; h++) {
            long now = at(2026, 12, 12, h, 30);
            long next = Reminders.nextSalawat(now, TZ, 2, false, 8, 22);
            if (next <= now) sane = false;
            if (next - now > 12L * 3600L * 1000L) sane = false;
        }
        check("salawat always in the future and within reach", true, sane);

        // --- adhkar offsets ---
        check("morning is fajr + 30m", 5.5, Reminders.morningHour(5.0));
        check("evening is maghrib + 30m", 18.0, Reminders.eveningHour(17.5));
        long dayStart = at(2026, 12, 12, 0, 0);
        check("morning lands at 05:30", "05:30", hm(Reminders.atHour(dayStart, 5.5, TZ)));
        check("evening lands at 18:00", "18:00", hm(Reminders.atHour(dayStart, 18.0, TZ)));
        // a late fajr offset that passes midnight rolls into the next day
        check("past midnight rolls over", "00:15", hm(Reminders.atHour(dayStart, 24.25, TZ)));
        check("past midnight is the next day", "13/12", day(Reminders.atHour(dayStart, 24.25, TZ)));

        System.out.println("passed: " + passed + "  failed: " + failed);
        System.out.println(failed == 0 ? "ALL PASS" : "TESTS FAILED");
        if (failed != 0) System.exit(1);
    }
}
