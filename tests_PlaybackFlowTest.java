package com.noor.app;

/**
 * JVM tests for the two new player behaviours: what happens when a surah ends (repeat surah,
 * repeat ayah, next surah, or stop) and where a swipe on the player card lands. Both drive the
 * same classes the app runs: PlaybackFlow and SwipeSeek.
 *
 * Run:  javac -d out PlaybackFlow.java SwipeSeek.java PlaybackFlowTest.java
 *       java -cp out com.noor.app.PlaybackFlowTest
 */
public final class PlaybackFlowTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String what, Object want, Object got) {
        if (String.valueOf(want).equals(String.valueOf(got))) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL " + what + ": want " + want + " got " + got);
        }
    }

    private static String step(PlaybackFlow.Step s) {
        return s == null ? "null" : s.toString();
    }

    public static void main(String[] args) {

        // ---- repeat surah: the end of the surah goes back to its first ayah ----
        PlaybackFlow.Step s1 = PlaybackFlow.onFinished(PlaybackFlow.REPEAT_SURAH, 3, 200, true, 114);
        check("repeat surah -> same surah", 3, s1.surah);
        check("repeat surah -> first ayah", 1, s1.ayah);
        check("repeat surah never stops", false, s1.stop);
        // five laps of a surah with repeat on must always land back on 3:1
        for (int lap = 0; lap < 5; lap++) {
            PlaybackFlow.Step again = PlaybackFlow.onFinished(PlaybackFlow.REPEAT_SURAH, 3, 200, true, 114);
            check("lap " + lap + " surah", 3, again.surah);
            check("lap " + lap + " ayah", 1, again.ayah);
        }
        // repeat surah wins over auto-next
        PlaybackFlow.Step s1b = PlaybackFlow.onFinished(PlaybackFlow.REPEAT_SURAH, 114, 6, true, 114);
        check("repeat on the last surah loops", "114:1", step(s1b));

        // ---- repeat ayah: the same ayah plays again ----
        PlaybackFlow.Step s2 = PlaybackFlow.onFinished(PlaybackFlow.REPEAT_AYAH, 18, 110, true, 114);
        check("repeat ayah -> same surah", 18, s2.surah);
        check("repeat ayah -> same ayah", 110, s2.ayah);
        check("repeat ayah never stops", false, s2.stop);
        PlaybackFlow.Step s2b = PlaybackFlow.onFinished(PlaybackFlow.REPEAT_AYAH, 1, 7, false, 114);
        check("repeat ayah ignores auto-next", "1:7", step(s2b));

        // ---- repeat off: the normal flow comes back ----
        PlaybackFlow.Step s3 = PlaybackFlow.onFinished(PlaybackFlow.REPEAT_OFF, 3, 200, true, 114);
        check("off -> next surah", 4, s3.surah);
        check("off -> first ayah", 1, s3.ayah);
        check("off does not stop mid-book", false, s3.stop);
        PlaybackFlow.Step s4 = PlaybackFlow.onFinished(PlaybackFlow.REPEAT_OFF, 3, 200, false, 114);
        check("off without auto-next stops", true, s4.stop);
        PlaybackFlow.Step s5 = PlaybackFlow.onFinished(PlaybackFlow.REPEAT_OFF, 114, 6, true, 114);
        check("off on the last surah stops", true, s5.stop);
        check("off on the last surah keeps the surah", 114, s5.surah);
        check("off on the last surah keeps the ayah", 6, s5.ayah);

        // turning repeat off after repeating surah must resume the normal flow
        int mode = PlaybackFlow.REPEAT_SURAH;
        mode = PlaybackFlow.cycle(mode); // -> ayah
        mode = PlaybackFlow.cycle(mode); // -> off
        check("cycle back to off", PlaybackFlow.REPEAT_OFF, mode);
        PlaybackFlow.Step s6 = PlaybackFlow.onFinished(mode, 3, 200, true, 114);
        check("after switching repeat off it advances", 4, s6.surah);

        // ---- the button cycles off -> surah -> ayah -> off ----
        check("cycle off", PlaybackFlow.REPEAT_SURAH, PlaybackFlow.cycle(PlaybackFlow.REPEAT_OFF));
        check("cycle surah", PlaybackFlow.REPEAT_AYAH, PlaybackFlow.cycle(PlaybackFlow.REPEAT_SURAH));
        check("cycle ayah", PlaybackFlow.REPEAT_OFF, PlaybackFlow.cycle(PlaybackFlow.REPEAT_AYAH));
        check("label off", "\u0627\u0644\u062a\u0643\u0631\u0627\u0631 \u0645\u062a\u0648\u0642\u0641",
                PlaybackFlow.label(PlaybackFlow.REPEAT_OFF));
        check("label surah", "\u062a\u0643\u0631\u0627\u0631 \u0627\u0644\u0633\u0648\u0631\u0629",
                PlaybackFlow.label(PlaybackFlow.REPEAT_SURAH));
        check("label ayah", "\u062a\u0643\u0631\u0627\u0631 \u0627\u0644\u0622\u064a\u0629",
                PlaybackFlow.label(PlaybackFlow.REPEAT_AYAH));

        // ---- swipe maths ----
        int w = 1000;
        check("no drag", 0, SwipeSeek.deltaMs(0, w, false));
        check("full width ltr is +2min", 120000, SwipeSeek.deltaMs(1000, w, false));
        check("full width back is -2min", -120000, SwipeSeek.deltaMs(-1000, w, false));
        check("half width", 60000, SwipeSeek.deltaMs(500, w, false));
        check("rtl mirrors", -120000, SwipeSeek.deltaMs(1000, w, true));
        check("rtl mirrors back", 120000, SwipeSeek.deltaMs(-1000, w, true));
        check("past the right edge clamps", 120000, SwipeSeek.deltaMs(4000, w, false));
        check("past the left edge clamps", -120000, SwipeSeek.deltaMs(-4000, w, false));
        check("zero width does not divide by zero", 120000, SwipeSeek.deltaMs(10, 0, false));
        check("bigger drag moves further", true,
                SwipeSeek.deltaMs(300, w, false) > SwipeSeek.deltaMs(200, w, false));

        // ---- where the jump lands ----
        check("forward inside the stream", 6000, SwipeSeek.targetMs(1000, 5000, 120000));
        check("back clamps at zero", 0, SwipeSeek.targetMs(5000, -10000, 120000));
        check("forward clamps at the end", 120000, SwipeSeek.targetMs(100000, 60000, 120000));
        check("no duration means no upper clamp", 61000, SwipeSeek.targetMs(1000, 60000, 0));
        check("zero delta stays put", 42000, SwipeSeek.targetMs(42000, 0, 120000));
        check("negative position is treated as zero", 0, SwipeSeek.targetMs(-900, 0, 120000));
        // the same drag from different positions lands where the maths says
        for (int pos = 0; pos <= 120000; pos += 20000) {
            int t = SwipeSeek.targetMs(pos, -30000, 120000);
            check("back 30s from " + pos, Math.max(0, pos - 30000), t);
            int f = SwipeSeek.targetMs(pos, 30000, 120000);
            check("forward 30s from " + pos, Math.min(120000, pos + 30000), f);
        }

        System.out.println("passed: " + passed + "  failed: " + failed);
        System.out.println(failed == 0 ? "ALL PASS" : "TESTS FAILED");
        if (failed != 0) System.exit(1);
    }
}
