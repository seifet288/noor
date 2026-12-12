package com.noor.app;

/**
 * JVM tests for the reader's next/previous buttons. They drive the same ReaderPresenter the
 * surah screen uses (see SurahScreen.step), with the real ayah counts taken from the app's
 * own quran.json, so a broken step shows up here without a device.
 *
 * Run:  javac -d out Nav.java ReaderPresenter.java ReaderPresenterTest.java
 *       java -cp out com.noor.app.ReaderPresenterTest
 */
public final class ReaderPresenterTest {

    /** Real ayah count of every surah, in order (6236 ayahs in all). */
    private static final int[] AYAHS = {
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111,
        43, 52, 99, 128, 111, 110, 98, 135, 112, 78, 118, 64,
        77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83,
        182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29,
        18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
        14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28,
        20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25,
        22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19,
        5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3,
        6, 3, 5, 4, 5, 6,
    };

    private static final ReaderPresenter.Counts REAL = new ReaderPresenter.Counts() {
        @Override public int ayahs(int surah) { return AYAHS[surah - 1]; }
        @Override public int surahs() { return 114; }
    };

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

    public static void main(String[] args) {
        System.out.println("total ayahs in the test table: " + sum());

        // 1. The exact sequence that broke on the device: next x3, prev x1, next x1.
        ReaderPresenter p = new ReaderPresenter(REAL, 1, 1);
        p.step(+1); p.step(+1);
        check("next x2 ayah", 3, p.ayah());
        check("next x2 label", "\u0627\u0644\u0622\u064a\u0629 \u0663 \u0645\u0646 \u0667", p.posText());
        p.step(+1);
        check("next x3 ayah", 4, p.ayah());
        check("next x3 label", "\u0627\u0644\u0622\u064a\u0629 \u0664 \u0645\u0646 \u0667", p.posText());
        p.step(-1);
        check("then prev ayah", 3, p.ayah());
        check("then prev label", "\u0627\u0644\u0622\u064a\u0629 \u0663 \u0645\u0646 \u0667", p.posText());
        p.step(+1);
        check("then next ayah", 4, p.ayah());
        check("then next label", "\u0627\u0644\u0622\u064a\u0629 \u0664 \u0645\u0646 \u0667", p.posText());

        // 1b. One press = exactly one ayah, up and then down, with the label checked every step.
        ReaderPresenter one = new ReaderPresenter(REAL, 1, 1);
        check("ladder start label", "\u0627\u0644\u0622\u064a\u0629 \u0661 \u0645\u0646 \u0667", one.posText());
        one.step(+1); check("1 -> 2", 2, one.ayah());
        check("1 -> 2 label", "\u0627\u0644\u0622\u064a\u0629 \u0662 \u0645\u0646 \u0667", one.posText());
        one.step(+1); check("2 -> 3", 3, one.ayah());
        check("2 -> 3 label", "\u0627\u0644\u0622\u064a\u0629 \u0663 \u0645\u0646 \u0667", one.posText());
        one.step(+1); check("3 -> 4", 4, one.ayah());
        check("3 -> 4 label", "\u0627\u0644\u0622\u064a\u0629 \u0664 \u0645\u0646 \u0667", one.posText());
        one.step(-1); check("4 -> 3", 3, one.ayah());
        check("4 -> 3 label", "\u0627\u0644\u0622\u064a\u0629 \u0663 \u0645\u0646 \u0667", one.posText());
        one.step(-1); check("3 -> 2", 2, one.ayah());
        check("3 -> 2 label", "\u0627\u0644\u0622\u064a\u0629 \u0662 \u0645\u0646 \u0667", one.posText());
        one.step(-1); check("2 -> 1", 1, one.ayah());
        check("2 -> 1 label", "\u0627\u0644\u0622\u064a\u0629 \u0661 \u0645\u0646 \u0667", one.posText());
        check("never left the surah", 1, one.surah());

        // 1c. A longer surah, 30 single presses, each one ayah.
        ReaderPresenter many = new ReaderPresenter(REAL, 2, 1);
        for (int i = 2; i <= 31; i++) {
            many.step(+1);
            check("Baqara press " + (i - 1), i, many.ayah());
        }
        for (int i = 30; i >= 1; i--) {
            many.step(-1);
            check("Baqara back " + i, i, many.ayah());
        }

        // 2. The same sequence five times over must not drift.
        ReaderPresenter q = new ReaderPresenter(REAL, 2, 10);
        int expect = 10;
        for (int round = 0; round < 5; round++) {
            q.step(+1); q.step(+1); q.step(+1); expect += 3;
            check("round " + round + " after 3 next", expect, q.ayah());
            q.step(-1); expect -= 1;
            check("round " + round + " after prev", expect, q.ayah());
            q.step(+1); expect += 1;
            check("round " + round + " after next", expect, q.ayah());
        }
        check("label after the whole run", "\u0627\u0644\u0622\u064a\u0629 \u0662\u0665 \u0645\u0646 \u0662\u0668\u0666", q.posText());

        // 3. Last ayah of a surah rolls forward into the first ayah of the next one.
        ReaderPresenter last = new ReaderPresenter(REAL, 1, 7);
        last.step(+1);
        check("last ayah of 1 -> surah", 2, last.surah());
        check("last ayah of 1 -> ayah", 1, last.ayah());

        // 4. First ayah rolls back into the last ayah of the previous surah.
        ReaderPresenter first = new ReaderPresenter(REAL, 2, 1);
        first.step(-1);
        check("first ayah of 2 -> surah", 1, first.surah());
        check("first ayah of 2 -> ayah", 7, first.ayah());

        // 5. A long surah in the middle: 176 ayahs, both edges.
        ReaderPresenter nisa = new ReaderPresenter(REAL, 4, 176);
        nisa.step(+1);
        check("Nisa 176 -> surah", 5, nisa.surah());
        check("Nisa 176 -> ayah", 1, nisa.ayah());
        nisa.step(-1);
        check("back into Nisa surah", 4, nisa.surah());
        check("back into Nisa ayah", 176, nisa.ayah());
        check("back into Nisa label", "\u0627\u0644\u0622\u064a\u0629 \u0661\u0667\u0666 \u0645\u0646 \u0661\u0667\u0666", nisa.posText());

        // 6. The two absolute ends: nowhere to go, and the position must not move.
        ReaderPresenter top = new ReaderPresenter(REAL, 1, 1);
        check("before the first ayah is null", null, top.step(-1));
        check("stays on 1:1 surah", 1, top.surah());
        check("stays on 1:1 ayah", 1, top.ayah());
        ReaderPresenter end = new ReaderPresenter(REAL, 114, 6);
        check("past the last ayah is null", null, end.step(+1));
        check("stays on 114:6 surah", 114, end.surah());
        check("stays on 114:6 ayah", 6, end.ayah());

        // 7. Following the reader (tap / scroll / playback) then stepping.
        ReaderPresenter follow = new ReaderPresenter(REAL, 18, 1);
        follow.goTo(110);
        check("goTo last ayah", 110, follow.ayah());
        follow.step(+1);
        check("from the end of Kahf -> surah", 19, follow.surah());
        follow.goTo(999);
        check("goTo clamps high", AYAHS[18], follow.ayah());
        follow.goTo(-5);
        check("goTo clamps low", 1, follow.ayah());

        // 8. 500 random steps against a plain reference model.
        java.util.Random rnd = new java.util.Random(20261212L);
        ReaderPresenter walk = new ReaderPresenter(REAL, 1, 1);
        int ms = 1, ma = 1;
        for (int i = 0; i < 500; i++) {
            int d = rnd.nextBoolean() ? +1 : -1;
            ReaderPresenter.Pos pos = walk.step(d);
            int na = ma + d;
            if (na < 1) {
                if (ms == 1) { na = 1; }
                else { ms -= 1; na = AYAHS[ms - 1]; }
            } else if (na > AYAHS[ms - 1]) {
                if (ms == 114) { na = AYAHS[ms - 1]; }
                else { ms += 1; na = 1; }
            }
            ma = na;
            if (pos != null) {
                check("walk " + i + " surah", ms, walk.surah());
                check("walk " + i + " ayah", ma, walk.ayah());
            }
        }

        System.out.println("passed: " + passed + "  failed: " + failed);
        System.out.println(failed == 0 ? "ALL PASS" : "TESTS FAILED");
        if (failed != 0) System.exit(1);
    }

    private static int sum() {
        int t = 0;
        for (int c : AYAHS) t += c;
        return t;
    }
}
