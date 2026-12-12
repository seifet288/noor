package com.noor.app;

/**
 * The countdown text, kept pure so it can be tested: always HH:MM:SS, every field zero padded,
 * never a bare "3:15:3".
 */
public final class TimeFmt {

    private TimeFmt() { }

    public static String hms(long totalSeconds) {
        long s = Math.max(0L, totalSeconds);
        long h = s / 3600L;
        long m = (s % 3600L) / 60L;
        long sec = s % 60L;
        return String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, sec);
    }
}
