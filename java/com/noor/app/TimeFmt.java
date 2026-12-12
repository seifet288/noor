package com.noor.app;

/**
 * The countdown text, kept pure so it can be tested: always HH:MM:SS, every field zero padded,
 * never a bare "3:15:3".
 */
public final class TimeFmt {

    private TimeFmt() { }

    /** Wall-clock HH:MM of an instant, in the device timezone. */
    public static String clock(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(millis);
        return String.format(java.util.Locale.US, "%02d:%02d",
                c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE));
    }

    public static String hms(long totalSeconds) {
        long s = Math.max(0L, totalSeconds);
        long h = s / 3600L;
        long m = (s % 3600L) / 60L;
        long sec = s % 60L;
        return String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, sec);
    }
}
