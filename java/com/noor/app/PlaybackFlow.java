package com.noor.app;

/**
 * What the player does when a surah finishes: repeat it, repeat the ayah, move on to the next
 * surah, or stop. Pure maths so the JVM tests can drive every branch without a device.
 */
public final class PlaybackFlow {

    public static final int REPEAT_OFF = 0;
    public static final int REPEAT_AYAH = 1;
    public static final int REPEAT_SURAH = 2;

    private PlaybackFlow() { }

    /** Where to go next; stop=true means nothing is left to play. */
    public static final class Step {
        public final int surah;
        public final int ayah;
        public final boolean stop;

        Step(int surah, int ayah, boolean stop) {
            this.surah = surah;
            this.ayah = ayah;
            this.stop = stop;
        }

        @Override public String toString() {
            return stop ? "stop" : surah + ":" + ayah;
        }
    }

    /**
     * @param repeat   one of the three REPEAT_* modes
     * @param autoNext whether the user wants the next surah played automatically
     */
    public static Step onFinished(int repeat, int surah, int ayah, boolean autoNext, int surahCount) {
        int max = Math.max(1, surahCount);
        if (repeat == REPEAT_SURAH) return new Step(surah, 1, false);
        if (repeat == REPEAT_AYAH) return new Step(surah, Math.max(1, ayah), false);
        if (autoNext && surah < max) return new Step(surah + 1, 1, false);
        return new Step(surah, Math.max(1, ayah), true);
    }

    /** The next mode when the repeat button is tapped: off -> surah -> ayah -> off. */
    public static int cycle(int repeat) {
        if (repeat == REPEAT_OFF) return REPEAT_SURAH;
        if (repeat == REPEAT_SURAH) return REPEAT_AYAH;
        return REPEAT_OFF;
    }

    public static String label(int repeat) {
        if (repeat == REPEAT_SURAH) return "تكرار السورة";
        if (repeat == REPEAT_AYAH) return "تكرار الآية";
        return "التكرار متوقف";
    }
}
