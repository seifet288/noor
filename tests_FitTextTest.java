package com.noor.app;

/**
 * JVM tests for the countdown sizing: for the lengths Saif named, the chosen size must make the
 * whole string fit the ring (no clipping) and must be the largest size that does.
 */
public final class FitTextTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String what, Object want, Object got) {
        if (String.valueOf(want).equals(String.valueOf(got))) passed++;
        else { failed++; System.out.println("FAIL " + what + ": want " + want + " got " + got); }
    }

    /** A stand-in for the font metrics: every character is 0.62 of the text size wide. */
    private static final FitText.Measure METRICS = new FitText.Measure() {
        @Override public float widthPx(String text, float sizePx) {
            return text.length() * 0.62f * sizePx;
        }
    };

    private static final String[] CASES = {
            "00:05:09", "03:15:03", "12:34:56", "23:59:59", "00:00:00", "100:00:00"
    };

    public static void main(String[] args) {
        float maxW = 200f, maxPx = 34f, minPx = 18f;
        for (String t : CASES) {
            float size = FitText.fit(t, maxW, maxPx, minPx, METRICS);
            check(t + " fits the ring", true, METRICS.widthPx(t, size) <= maxW);
            check(t + " never below the minimum", true, size >= minPx);
            check(t + " never above the maximum", true, size <= maxPx);
            // one step bigger must not fit, otherwise we left size on the table
            boolean biggerFits = size + 0.5f <= maxPx && METRICS.widthPx(t, size + 0.5f) <= maxW;
            check(t + " is the largest that fits", false, biggerFits);
            check(t + " length", true, t.length() >= 8);
        }
        // a short string keeps the full size
        check("short string keeps max", maxPx, FitText.fit("00:00", maxW, maxPx, minPx, METRICS));
        // a very long string bottoms out at the minimum instead of vanishing
        check("long string bottoms out", minPx,
                FitText.fit("100:00:00:00", 40f, maxPx, minPx, METRICS));
        // empty input is not a crash
        check("empty string", maxPx, FitText.fit("", maxW, maxPx, minPx, METRICS));
        System.out.println("passed: " + passed + "  failed: " + failed);
        System.out.println(failed == 0 ? "ALL PASS" : "TESTS FAILED");
        if (failed != 0) System.exit(1);
    }
}
