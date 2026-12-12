package com.noor.app;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * JVM tests for the ayah boundaries we computed from Islam Sobhi's audio: the bundled asset must
 * parse, cover exactly the surahs that passed the quality check, and never claim a boundary it
 * does not have.
 */
public final class AudioTimingsTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String what, Object want, Object got) {
        if (String.valueOf(want).equals(String.valueOf(got))) passed++;
        else { failed++; System.out.println("FAIL " + what + ": want " + want + " got " + got); }
    }

    public static void main(String[] args) throws Exception {
        String json = new String(Files.readAllBytes(Paths.get("/downloads/noor/assets/sobhi_timings.json")),
                StandardCharsets.UTF_8);

        int[] accepted = {1, 103, 110, 112, 113, 114};
        // ayah counts of those surahs
        int[] EXPECTED = {7, 3, 3, 4, 5, 6};
        for (int i = 0; i < accepted.length; i++) {
            int s = accepted[i];
            int[][] t = AudioTimings.parse(json, s);
            check("surah " + s + " has timings", true, t != null);
            if (t == null) continue;
            int ayahs = EXPECTED[i];
            check("surah " + s + " boundary count", ayahs, t.length);
            boolean ordered = true, positive = true;
            for (int k = 0; k < t.length; k++) {
                if (t[k][1] <= t[k][0]) positive = false;
                if (k > 0 && t[k][0] < t[k - 1][0]) ordered = false;
            }
            check("surah " + s + " starts in order", true, ordered);
            check("surah " + s + " every ayah has length", true, positive);
        }
        // the two surahs that failed the check must not be in the table at all
        check("Yasin rejected", null, AudioTimings.parse(json, 36));
        check("Baqara rejected", null, AudioTimings.parse(json, 2));
        // an unknown surah is null, not a crash
        check("unknown surah", null, AudioTimings.parse(json, 7));
        check("garbage input", null, AudioTimings.parse("not json", 1));
        check("null input", null, AudioTimings.parse(null, 1));
        // boundaries must sit inside the recording
        int[][] f = AudioTimings.parse(json, 1);
        check("Fatiha starts at zero", 0, f[0][0]);
        check("Fatiha last ayah ends at the file end", true, f[f.length - 1][1] > 50000);

        System.out.println("passed: " + passed + "  failed: " + failed);
        System.out.println(failed == 0 ? "ALL PASS" : "TESTS FAILED");
        if (failed != 0) System.exit(1);
    }

}
