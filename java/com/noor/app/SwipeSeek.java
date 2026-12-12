package com.noor.app;

/**
 * The maths behind swiping the player card: how far a horizontal drag moves the recitation and
 * where it lands. Pure, so the tests can cover the edges without a touch screen.
 */
public final class SwipeSeek {

    /** A full-width swipe covers this much audio. */
    public static final int MAX_MS = 120000;

    private SwipeSeek() { }

    /**
     * @param dx    horizontal distance travelled by the finger, in pixels (can be negative)
     * @param width the width of the card, in pixels
     * @param rtl   true when the layout runs right to left, so swiping left moves forward
     */
    public static int deltaMs(float dx, int width, boolean rtl) {
        int w = Math.max(1, width);
        float f = dx / w;
        if (rtl) f = -f;
        int ms = (int) (f * MAX_MS);
        if (ms > MAX_MS) ms = MAX_MS;
        if (ms < -MAX_MS) ms = -MAX_MS;
        return ms;
    }

    /** Where a jump lands, never before 0 and never past the end of the stream. */
    public static int targetMs(int positionMs, int deltaMs, int durationMs) {
        int target = Math.max(0, positionMs) + deltaMs;
        if (target < 0) target = 0;
        if (durationMs > 0 && target > durationMs) target = durationMs;
        return target;
    }
}
