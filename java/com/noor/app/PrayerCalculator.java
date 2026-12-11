package com.noor.app;

import java.util.Calendar;

/**
 * Prayer time calculation, ported from the well known PrayTimes algorithm
 * (Hamid Zarrabi-Zadeh), with the calculation methods used by the major
 * Islamic authorities. Pure Java: no Android dependencies.
 */
public final class PrayerCalculator {

    public static final String[] METHODS = {
            "رابطة العالم الإسلامي",
            "الجمعية الإسلامية لأمريكا الشمالية",
            "الهيئة المصرية العامة للمساحة",
            "جامعة أم القرى — مكة المكرمة",
            "جامعة العلوم الإسلامية — كراتشي",
            "دبي",
            "الكويت",
            "قطر",
            "سنغافورة",
            "تركيا — ديانت",
            "طهران",
            "الجعفري"
    };

    private static final double[] FAJR = {18, 15, 19.5, 18.5, 18, 18.2, 18, 18, 20, 18, 17.7, 16};
    private static final double[] ISHA = {17, 15, 17.5, 0, 18, 18.2, 17.5, 18, 18, 17, 14, 14};
    private static final int[] ISHA_MINUTES = {0, 0, 0, 90, 0, 0, 0, 0, 0, 0, 0, 0};
    private static final double[] MAGHRIB_ANGLE = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 4.5, 4};

    public static final int DEFAULT_METHOD = 2;

    public static final String[] NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    public static final String[] KEYS = {"fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"};

    private PrayerCalculator() {}

    private static double dtr(double d) { return d * Math.PI / 180.0; }
    private static double rtd(double r) { return r * 180.0 / Math.PI; }
    private static double sin(double d) { return Math.sin(dtr(d)); }
    private static double cos(double d) { return Math.cos(dtr(d)); }
    private static double tan(double d) { return Math.tan(dtr(d)); }
    private static double arcsin(double x) { return rtd(Math.asin(x)); }
    private static double arccos(double x) { return rtd(Math.acos(x)); }
    private static double arctan2(double y, double x) { return rtd(Math.atan2(y, x)); }
    private static double arccot(double x) { return rtd(Math.atan(1.0 / x)); }

    private static double fixAngle(double a) {
        a = a - 360.0 * Math.floor(a / 360.0);
        return a < 0 ? a + 360.0 : a;
    }

    private static double fixHour(double a) {
        a = a - 24.0 * Math.floor(a / 24.0);
        return a < 0 ? a + 24.0 : a;
    }

    public static double julian(int year, int month, int day) {
        int y = year, m = month;
        if (m <= 2) { y -= 1; m += 12; }
        double a = Math.floor(y / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5;
    }

    private static double[] sunPosition(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * sin(g) + 0.020 * sin(2 * g));
        double e = 23.439 - 0.00000036 * d;
        double ra = fixHour(arctan2(cos(e) * sin(l), cos(l)) / 15.0);
        double decl = arcsin(sin(e) * sin(l));
        double eq = q / 15.0 - ra;
        return new double[]{decl, eq};
    }

    private static double midDay(double jd, double t) {
        double eq = sunPosition(jd + t)[1];
        return fixHour(12.0 - eq);
    }

    private static double sunAngleTime(double jd, double angle, double t, double lat, boolean ccw) {
        double decl = sunPosition(jd + t)[0];
        double noon = midDay(jd, t);
        double cosArg = (-sin(angle) - sin(decl) * sin(lat)) / (cos(decl) * cos(lat));
        if (cosArg > 1.0 || cosArg < -1.0) return Double.NaN;
        double t2 = arccos(cosArg) / 15.0;
        return noon + (ccw ? -t2 : t2);
    }

    private static double asrTime(double jd, double factor, double t, double lat) {
        double decl = sunPosition(jd + t)[0];
        double angle = -arccot(factor + tan(Math.abs(lat - decl)));
        return sunAngleTime(jd, angle, t, lat, false);
    }

    /**
     * @return six local-time values in hours: fajr, sunrise, dhuhr, asr, maghrib, isha
     */
    public static double[] compute(int year, int month, int day, double lat, double lon,
                                   double tzHours, int method, boolean hanafi) {
        int m = Math.max(0, Math.min(METHODS.length - 1, method));
        double fajrAngle = FAJR[m];
        double ishaAngle = ISHA[m];
        int ishaMinutes = ISHA_MINUTES[m];
        double maghribAngle = MAGHRIB_ANGLE[m];
        double asrFactor = hanafi ? 2.0 : 1.0;

        double jd = julian(year, month, day) - lon / 360.0;
        double[] times = new double[6];
        times[0] = sunAngleTime(jd, fajrAngle, 5.0 / 24.0, lat, true);
        times[1] = sunAngleTime(jd, 0.833, 6.0 / 24.0, lat, true);
        times[2] = midDay(jd, 12.0 / 24.0);
        times[3] = asrTime(jd, asrFactor, 13.0 / 24.0, lat);
        if (maghribAngle > 0) {
            times[4] = sunAngleTime(jd, maghribAngle, 18.0 / 24.0, lat, false);
        } else {
            times[4] = sunAngleTime(jd, 0.833, 18.0 / 24.0, lat, false);
        }
        if (ishaMinutes > 0) {
            times[5] = times[4] + ishaMinutes / 60.0;
        } else {
            times[5] = sunAngleTime(jd, ishaAngle, 18.0 / 24.0, lat, false);
        }

        double offset = tzHours - lon / 15.0;
        for (int i = 0; i < times.length; i++) {
            if (!Double.isNaN(times[i])) times[i] = fixHour(times[i] + offset);
        }

        // high latitude fallback: split the night proportionally when the angle is never reached
        if (Double.isNaN(times[0]) || Double.isNaN(times[5])) {
            double night = 24.0 - (times[4] - times[1]);
            if (Double.isNaN(times[0])) times[0] = times[1] - night * (fajrAngle / 60.0);
            if (Double.isNaN(times[5])) times[5] = times[4] + night * (ishaAngle / 60.0);
        }
        return times;
    }

    public static double[] computeFor(Calendar day, double lat, double lon, String tzId, int method) {
        java.util.TimeZone tz = java.util.TimeZone.getTimeZone(tzId);
        double offset = tz.getOffset(day.getTimeInMillis()) / 3600000.0;
        return compute(day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH),
                lat, lon, offset, method, false);
    }

    public static String format(double hours) {
        if (Double.isNaN(hours)) return "--:--";
        int total = (int) Math.round(hours * 60.0);
        total = ((total % 1440) + 1440) % 1440;
        int h = total / 60, min = total % 60;
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        return h12 + ":" + (min < 10 ? "0" + min : String.valueOf(min)) + (h < 12 ? " ص" : " م");
    }

    public static String format24(double hours) {
        if (Double.isNaN(hours)) return "--:--";
        int total = (int) Math.round(hours * 60.0);
        total = ((total % 1440) + 1440) % 1440;
        int h = total / 60, min = total % 60;
        return (h < 10 ? "0" + h : String.valueOf(h)) + ":" + (min < 10 ? "0" + min : String.valueOf(min));
    }
}
