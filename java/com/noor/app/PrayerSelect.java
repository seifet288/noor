package com.noor.app;

import java.util.Calendar;

/**
 * One place for the prayer-selection maths, shared by the home card and the full
 * prayer-times screen: which prayer is next, when it lands, whether it is tomorrow,
 * and where the ring starts counting from.
 */
public final class PrayerSelect {

    /** Times array positions of the five prayers (sunrise at index 1 is skipped). */
    public static final int[] IDX = {0, 2, 3, 4, 5};

    private PrayerSelect() { }

    public static long epochFor(Calendar day, double hours) {
        Calendar d = (Calendar) day.clone();
        d.set(Calendar.HOUR_OF_DAY, 0);
        d.set(Calendar.MINUTE, 0);
        d.set(Calendar.SECOND, 0);
        d.set(Calendar.MILLISECOND, 0);
        return d.getTimeInMillis() + Math.round(hours * 3600000.0);
    }

    public static double nowHours(Calendar cal) {
        return cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0;
    }

    /** Times array position of the next prayer, or -1 after Isha. */
    public static int nextIndex(double[] times, double nowH) {
        int idx = -1;
        double best = Double.MAX_VALUE;
        for (int i : IDX) {
            if (times[i] > nowH && times[i] - nowH < best) {
                best = times[i] - nowH;
                idx = i;
            }
        }
        return idx;
    }

    /** What the card shows for one prayer. */
    public static class Target {
        public int idx;              // position in the times array
        public long millis;          // when it happens
        public boolean tomorrow;     // the time already passed today
        public long previousMillis;  // the prayer before it, for the ring's elapsed part
        public String timeLabel;     // "٥:٠٩ ص" or "٥:٠٩ ص · غدًا"
    }

    /**
     * @param selectedIdx the prayer the user picked, or -1 for "the next one"
     */
    public static Target target(int selectedIdx, double[] times, double[] tomorrowTimes,
                                double[] yesterdayTimes, Calendar cal) {
        Target t = new Target();
        double now = nowHours(cal);
        if (selectedIdx < 0) {
            int n = nextIndex(times, now);
            if (n < 0) { t.idx = 0; t.tomorrow = true; }
            else { t.idx = n; t.tomorrow = false; }
        } else {
            t.idx = selectedIdx;
            t.tomorrow = !(times[selectedIdx] > now);
        }
        Calendar base = (Calendar) cal.clone();
        if (t.tomorrow) base.add(Calendar.DAY_OF_YEAR, 1);
        double hours = t.tomorrow ? tomorrowTimes[t.idx] : times[t.idx];
        t.millis = epochFor(base, hours);
        t.timeLabel = PrayerCalculator.format(hours) + (t.tomorrow ? " · غدًا" : "");
        t.previousMillis = previous(t.idx, base, t.tomorrow ? tomorrowTimes : times, yesterdayTimes);
        return t;
    }

    /** The prayer before {@code idx} on the same day, or Isha of the day before. */
    public static long previous(int idx, Calendar base, double[] dayTimes, double[] yesterdayTimes) {
        int pos = 0;
        for (int k = 0; k < IDX.length; k++) if (IDX[k] == idx) pos = k;
        if (pos > 0) return epochFor(base, dayTimes[IDX[pos - 1]]);
        Calendar y = (Calendar) base.clone();
        y.add(Calendar.DAY_OF_YEAR, -1);
        return epochFor(y, yesterdayTimes[5]);
    }

    /** "٢:١٤:٠٩" style countdown, hours dropped when under an hour. */
    public static String countdown(long targetMillis, long nowMillis) {
        long diff = targetMillis - nowMillis;
        if (diff < 0) diff = 0;
        long total = diff / 1000;
        long hh = total / 3600, mm = (total % 3600) / 60, ss = total % 60;
        return (hh > 0 ? Ui.two((int) hh) + ":" : "") + Ui.two((int) mm) + ":" + Ui.two((int) ss);
    }
}
