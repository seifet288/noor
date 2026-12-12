package com.noor.app;

/**
 * The reader's position maths, kept free of Android so it can be tested on its own.
 * One rule everywhere: the position is a single number clamped to 1..count.
 */
public final class Nav {

    private Nav() { }

    public static int clamp(int ayah, int count) {
        if (count < 1) return 1;
        if (ayah < 1) return 1;
        return Math.min(ayah, count);
    }

    /** Where "next"/"previous" goes inside one surah. Stays on the edge instead of jumping. */
    public static int target(int current, int delta, int count) {
        return clamp(clamp(current, count) + delta, count);
    }

    /** True when the move leaves the surah: -1 = before the first ayah, +1 = after the last. */
    public static boolean leavesSurah(int current, int delta, int count) {
        int t = clamp(current, count) + delta;
        return t < 1 || t > count;
    }
}
