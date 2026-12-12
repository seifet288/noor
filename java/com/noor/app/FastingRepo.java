package com.noor.app;

import android.icu.util.IslamicCalendar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.TimeZone;

/**
 * Fasting days of the Hijri year.
 *
 * Hijri dates come from the Umm al-Qura calendar (android.icu, CALCULATION_UM_AL_QURA),
 * the calendar Saudi Arabia uses - not from the arithmetic estimate in HijriDate.
 * The moon sighting can still move a day; the page says so.
 */
public class FastingRepo {

    public static final int TYPE_MON_THU = 0;
    public static final int TYPE_WHITE = 1;
    public static final int TYPE_ASHURA = 2;
    public static final int TYPE_ARAFAT = 3;
    public static final int TYPE_SHAWWAL = 4;
    public static final int TYPE_RAMADAN = 5;

    public static class Day {
        public long millis;          // local noon of that day
        public int hy, hm, hd;       // hijri year / month (1-12) / day
        public String title;
        public String note;
        public int type;
    }

    private static IslamicCalendar ic(TimeZone tz) {
        IslamicCalendar c = new IslamicCalendar();
        c.setTimeZone(android.icu.util.TimeZone.getTimeZone(tz.getID()));
        c.setCalculationType(IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
        return c;
    }

    /** Local noon of a Hijri date, in millis. */
    public static long millisOf(int hy, int hm, int hd, TimeZone tz) {
        IslamicCalendar c = ic(tz);
        c.clear();
        c.set(hy, hm - 1, hd, 12, 0, 0);
        Calendar g = Calendar.getInstance(tz);
        g.setTimeInMillis(c.getTimeInMillis());
        g.set(Calendar.HOUR_OF_DAY, 12);
        g.set(Calendar.MINUTE, 0);
        g.set(Calendar.SECOND, 0);
        g.set(Calendar.MILLISECOND, 0);
        return g.getTimeInMillis();
    }

    /**
     * Number of days in a Hijri month: the device calendar decides, unless the published data file
     * has a correction for that month (a month that turned out to be 30 days, for example).
     */
    public static int monthLength(int hy, int hm, TimeZone tz) {
        IslamicCalendar c = ic(tz);
        c.clear();
        c.set(hy, hm - 1, 1, 12, 0, 0);
        int calendarLength = c.getActualMaximum(IslamicCalendar.DAY_OF_MONTH);
        return RemoteData.monthLength(hy, hm, calendarLength);
    }

    /** {year, month 1-12, day} for a given instant. */
    public static int[] hijriOf(long millis, TimeZone tz) {
        IslamicCalendar c = ic(tz);
        c.setTimeInMillis(millis);
        return new int[]{c.get(IslamicCalendar.YEAR), c.get(IslamicCalendar.MONTH) + 1, c.get(IslamicCalendar.DATE)};
    }

    public static int hijriYearNow(TimeZone tz) {
        return hijriOf(System.currentTimeMillis(), tz)[0];
    }

    private static long noon(long millis, TimeZone tz) {
        Calendar g = Calendar.getInstance(tz);
        g.setTimeInMillis(millis);
        g.set(Calendar.HOUR_OF_DAY, 12);
        g.set(Calendar.MINUTE, 0);
        g.set(Calendar.SECOND, 0);
        g.set(Calendar.MILLISECOND, 0);
        return g.getTimeInMillis();
    }

    public static String gregorianLabel(long millis, TimeZone tz) {
        Calendar g = Calendar.getInstance(tz);
        g.setTimeInMillis(millis);
        return g.get(Calendar.DAY_OF_MONTH) + " " + HijriDate.GREG_MONTHS[g.get(Calendar.MONTH)] + " " + g.get(Calendar.YEAR);
    }

    public static String weekdayLabel(long millis, TimeZone tz) {
        Calendar g = Calendar.getInstance(tz);
        g.setTimeInMillis(millis);
        return HijriDate.WEEKDAYS[g.get(Calendar.DAY_OF_WEEK) - 1];
    }

    public static String hijriLabel(Day d) {
        return d.hd + " " + HijriDate.MONTHS[d.hm - 1] + " " + d.hy + " هـ";
    }

    private static void add(List<Day> out, int hy, int hm, int hd, String title, String note, int type, TimeZone tz) {
        Day d = new Day();
        d.hy = hy;
        d.hm = hm;
        d.hd = hd;
        d.title = title;
        d.note = note;
        d.type = type;
        d.millis = millisOf(hy, hm, hd, tz);
        out.add(d);
    }

    /** Every marked fasting day of one Hijri year (Monday/Thursday excluded - they repeat weekly). */
    public static List<Day> yearDays(int hy, TimeZone tz) {
        List<Day> out = new ArrayList<>();
        for (int hm = 1; hm <= 12; hm++) {
            String m = HijriDate.MONTHS[hm - 1];
            if (hm == 9) {
                // Ramadan is the whole month, so every day is listed and the white days
                // have no separate meaning inside it. The length comes from the calendar:
                // Ramadan is 29 days in some years, and day 30 would roll into Shawwal.
                int len = monthLength(hy, 9, tz);
                for (int hd : FastingLogic.ramadanDays(len)) {
                    add(out, hy, 9, hd, "رمضان", FastingLogic.ramadanNote(hd, len), TYPE_RAMADAN, tz);
                }
                continue;
            }
            add(out, hy, hm, 13, "الأيام البيض", m + " — 13", TYPE_WHITE, tz);
            add(out, hy, hm, 14, "الأيام البيض", m + " — 14", TYPE_WHITE, tz);
            add(out, hy, hm, 15, "الأيام البيض", m + " — 15", TYPE_WHITE, tz);
        }
        add(out, hy, 1, 9, "تاسوعاء", "اليوم اللي قبل عاشوراء", TYPE_ASHURA, tz);
        add(out, hy, 1, 10, "عاشوراء", "صيامه يكفّر سنة اللي فاتت", TYPE_ASHURA, tz);
        for (int d = 2; d <= 7; d++) {
            add(out, hy, 10, d, "الست من شوال", "اليوم " + (d - 1) + " من 6", TYPE_SHAWWAL, tz);
        }
        add(out, hy, 12, 9, "يوم عرفة", "بيتبع وقفة الحج، وممكن يختلف يوم عن تقويم بلدك", TYPE_ARAFAT, tz);
        Collections.sort(out, new Comparator<Day>() {
            @Override public int compare(Day a, Day b) { return Long.compare(a.millis, b.millis); }
        });
        return out;
    }

    /** Monday and Thursday occurrences starting from today. */
    public static List<Day> monThu(TimeZone tz, int count) {
        List<Day> out = new ArrayList<>();
        Calendar g = Calendar.getInstance(tz);
        g.setTimeInMillis(noon(System.currentTimeMillis(), tz));
        for (int i = 0; i < 400 && out.size() < count; i++) {
            int dow = g.get(Calendar.DAY_OF_WEEK);
            if (dow == Calendar.MONDAY || dow == Calendar.THURSDAY) {
                long ms = g.getTimeInMillis();
                int[] h = hijriOf(ms, tz);
                if (h[1] != 9) { // Ramadan covers these days anyway
                    Day d = new Day();
                    d.millis = ms;
                    d.hy = h[0];
                    d.hm = h[1];
                    d.hd = h[2];
                    d.title = dow == Calendar.MONDAY ? "صيام الاثنين" : "صيام الخميس";
                    d.note = "تطوّع — بيتكرر كل أسبوع";
                    d.type = TYPE_MON_THU;
                    out.add(d);
                }
            }
            g.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    /** Marked days that fall on a given day (used by the evening reminder). */
    public static List<Day> onDay(long millis, TimeZone tz) {
        long target = noon(millis, tz);
        int[] h = hijriOf(target, tz);
        List<Day> out = new ArrayList<>();
        for (Day d : yearDays(h[0], tz)) {
            if (noon(d.millis, tz) == target) out.add(d);
        }
        Calendar g = Calendar.getInstance(tz);
        g.setTimeInMillis(target);
        int dow = g.get(Calendar.DAY_OF_WEEK);
        if ((dow == Calendar.MONDAY || dow == Calendar.THURSDAY) && h[1] != 9) {
            Day d = new Day();
            d.millis = target;
            d.hy = h[0];
            d.hm = h[1];
            d.hd = h[2];
            d.title = dow == Calendar.MONDAY ? "الاثنين" : "الخميس";
            d.note = "تطوّع";
            d.type = TYPE_MON_THU;
            out.add(d);
        }
        return out;
    }

    /** The next fasting days from today onward, mixed and sorted. */
    public static List<Day> upcoming(TimeZone tz, int limit) {
        long today = noon(System.currentTimeMillis(), tz);
        int hy = hijriYearNow(tz);
        List<Day> all = new ArrayList<>();
        all.addAll(yearDays(hy, tz));
        all.addAll(yearDays(hy + 1, tz));
        List<Day> out = new ArrayList<>();
        for (Day d : all) {
            if (noon(d.millis, tz) >= today) out.add(d);
        }
        // Monday/Thursday mixed in, unless Ramadan is running
        int[] h = hijriOf(today, tz);
        if (h[1] != 9) out.addAll(monThu(tz, 4));
        Collections.sort(out, new Comparator<Day>() {
            @Override public int compare(Day a, Day b) { return Long.compare(a.millis, b.millis); }
        });
        List<Day> cut = new ArrayList<>();
        for (Day d : out) {
            if (cut.size() >= limit) break;
            cut.add(d);
        }
        return cut;
    }

    /** Reminder text for the evening before, or null when tomorrow is not a fasting day. */
    public static String tomorrowReminder(TimeZone tz) {
        long now = System.currentTimeMillis();
        List<Day> days = onDay(now + 24L * 3600L * 1000L, tz);
        if (days.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        for (Day d : days) {
            if (sb.length() > 0) sb.append(" و");
            sb.append(d.title);
        }
        String title = sb.toString();
        String when = gregorianLabel(now + 24L * 3600L * 1000L, tz);
        return "متنساش بكره صيام: " + title + " (" + when + ")";
    }
}
