package com.noor.app;

import java.util.Calendar;

/**
 * Gregorian to Hijri conversion.
 *
 * Uses the Umm al-Qura calendar (android.icu, the calendar Saudi Arabia prints), which is
 * the same source the fasting page uses, so the whole app shows one Hijri date.
 * The arithmetic algorithm stays as a fallback only. Moon sighting can still move a day.
 */
public final class HijriDate {
    public static final String[] MONTHS = {
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };
    public static final String[] WEEKDAYS = {
            "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    };
    public static final String[] GREG_MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };

    public int year, month, day;

    public HijriDate(int year, int month, int day) {
        this.year = year;
        this.month = month;
        this.day = day;
    }

    public static HijriDate fromGregorian(int y, int m, int d) {
        try {
            android.icu.util.IslamicCalendar ic = new android.icu.util.IslamicCalendar();
            ic.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
            ic.clear();
            ic.set(y, m - 1, d, 12, 0, 0);
            return new HijriDate(ic.get(android.icu.util.IslamicCalendar.YEAR),
                    ic.get(android.icu.util.IslamicCalendar.MONTH) + 1,
                    ic.get(android.icu.util.IslamicCalendar.DATE));
        } catch (Throwable t) {
            double jd = PrayerCalculator.julian(y, m, d);
            return fromJulian(jd);
        }
    }

    private static final long ISLAMIC_EPOCH = 227015L; // fixed day of 1 Muharram 1 AH

    private static long fixedFromJulian(double jd) {
        return (long) (jd + 0.5) - 1721425L;
    }

    private static long islamicToFixed(long year, long month, long day) {
        return day + (long) Math.ceil(29.5 * (month - 1)) + (year - 1) * 354
                + (long) Math.floor((3 + 11 * year) / 30.0) + ISLAMIC_EPOCH - 1;
    }

    public static HijriDate fromJulian(double jdValue) {
        long fixed = fixedFromJulian(jdValue);
        long year = (long) Math.floor((30.0 * (fixed - ISLAMIC_EPOCH) + 10646) / 10631.0);
        long month = Math.min(12, (long) Math.ceil((fixed - (29 + islamicToFixed(year, 1, 1))) / 29.5) + 1);
        long day = fixed - islamicToFixed(year, month, 1) + 1;
        return new HijriDate((int) year, (int) month, (int) day);
    }

    public static HijriDate today() {
        Calendar c = Calendar.getInstance();
        return fromGregorian(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public String monthName() {
        int i = month - 1;
        if (i < 0 || i >= MONTHS.length) i = 0;
        return MONTHS[i];
    }

    public String format() {
        return day + " " + monthName() + " " + year + " هـ";
    }

    public static String gregorian(Calendar c) {
        return c.get(Calendar.DAY_OF_MONTH) + " " + GREG_MONTHS[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR);
    }

    public static String weekday(Calendar c) {
        return WEEKDAYS[c.get(Calendar.DAY_OF_WEEK) - 1];
    }
}
