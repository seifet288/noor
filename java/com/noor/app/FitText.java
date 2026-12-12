package com.noor.app;

/**
 * Picks the largest text size that still fits a box, so a long string (a big countdown) shrinks
 * instead of being clipped. Pure maths behind a measure callback, so the tests can drive it.
 */
public final class FitText {

    public interface Measure {
        /** Width in pixels of this text at this text size in pixels. */
        float widthPx(String text, float sizePx);
    }

    private FitText() { }

    /**
     * The largest size between minPx and maxPx whose width fits maxWidthPx. Steps down by half a
     * pixel and never returns less than minPx: if even the smallest size is too wide the caller
     * still gets minPx rather than nothing.
     */
    public static float fit(String text, float maxWidthPx, float maxPx, float minPx, Measure m) {
        if (text == null || text.length() == 0) return maxPx;
        float size = maxPx;
        while (size > minPx && m.widthPx(text, size) > maxWidthPx) size -= 0.5f;
        return Math.max(minPx, size);
    }
}
