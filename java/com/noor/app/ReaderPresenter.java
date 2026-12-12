package com.noor.app;

/**
 * The reading position as a small state machine: which surah, which ayah, what the label says,
 * and where "next"/"previous" go. Kept free of Android so the exact code the screen runs can
 * also be driven from a plain JVM test.
 */
public final class ReaderPresenter {

    /** What the presenter needs to know about the book; the app answers it from QuranRepo. */
    public interface Counts {
        int ayahs(int surah);
        int surahs();
    }

    public static final class Pos {
        public final int surah;
        public final int ayah;

        Pos(int surah, int ayah) {
            this.surah = surah;
            this.ayah = ayah;
        }

        @Override public String toString() {
            return surah + ":" + ayah;
        }
    }

    private final Counts counts;
    private int surah;
    private int ayah;

    public ReaderPresenter(Counts counts, int surah, int ayah) {
        this.counts = counts;
        this.surah = clampSurah(surah);
        this.ayah = Nav.clamp(ayah, ayahCount());
    }

    public int surah() {
        return surah;
    }

    public int ayah() {
        return ayah;
    }

    public int ayahCount() {
        return Math.max(1, counts.ayahs(surah));
    }

    /** The label under the reader: "الآية ٣ من ٧". */
    public String posText() {
        return "الآية " + arabicNum(ayah) + " من " + arabicNum(ayahCount());
    }

    /** Follows the reader without stepping: a tap on a row, a scroll, or the player. */
    public void goTo(int a) {
        ayah = Nav.clamp(a, ayahCount());
    }

    /**
     * One step forward (+1) or back (-1). At the edges it rolls into the neighbouring surah
     * (first ayah going forward, last ayah going back). Returns null when there is nowhere
     * left to go: before the first ayah of the first surah, or past the last ayah of the last.
     */
    public Pos step(int delta) {
        if (!Nav.leavesSurah(ayah, delta, ayahCount())) {
            ayah = Nav.target(ayah, delta, ayahCount());
            return new Pos(surah, ayah);
        }
        int next = surah + (delta < 0 ? -1 : 1);
        if (next < 1 || next > Math.max(1, counts.surahs())) return null;
        surah = next;
        ayah = delta < 0 ? ayahCount() : 1;
        return new Pos(surah, ayah);
    }

    private int clampSurah(int s) {
        int max = Math.max(1, counts.surahs());
        if (s < 1) return 1;
        return Math.min(s, max);
    }

    static String arabicNum(int n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') b.append((char) ('\u0660' + (ch - '0')));
            else b.append(ch);
        }
        return b.toString();
    }
}
