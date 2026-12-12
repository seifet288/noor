package com.noor.app;

/**
 * JVM tests for the reciter table: every reciter must resolve to real audio, and changing the
 * reciter must change both the URL and the displayed name (the bug Saif hit on the device).
 */
public final class RecitersTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String what, Object want, Object got) {
        if (String.valueOf(want).equals(String.valueOf(got))) passed++;
        else { failed++; System.out.println("FAIL " + what + ": want " + want + " got " + got); }
    }

    public static void main(String[] args) {
        int n = Reciters.count();
        check("reciter count", 12, n);
        check("names array matches", n, Reciters.names().length);
        check("names are unique", true, unique(Reciters.names()));

        int timed = 0;
        for (int i = 0; i < n; i++) {
            Reciters.R r = Reciters.get(i);
            check("name " + i + " not empty", true, r.name != null && r.name.length() > 1);
            check("reciter " + i + " has a source", true, Reciters.hasTimings(i) || r.ayahDir.length() > 0);
            if (Reciters.hasTimings(i)) {
                timed++;
                check("timed reciter " + i + " has a chapter url", true, Reciters.chapterUrl(i, 1).startsWith("https://"));
                check("timed reciter " + i + " also has a fallback ayah url", true, Reciters.ayahUrl(i, 1, 1).contains(r.ayahDir));
            } else {
                check("untimed reciter " + i + " has no chapter url", "", Reciters.chapterUrl(i, 1));
            }
            check("reciter " + i + " ayah url shape", true, Reciters.ayahUrl(i, 2, 255).endsWith("/002255.mp3"));
        }
        check("some reciters are timed", true, timed >= 4);

        // Switching reciter must change the URL and the name: every pair differs.
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                String ui = Reciters.urlFor(i, 2, 5);
                String uj = Reciters.urlFor(j, 2, 5);
                check("url differs " + i + " vs " + j, true, !ui.equals(uj));
                check("name differs " + i + " vs " + j, true, !Reciters.name(i).equals(Reciters.name(j)));
            }
        }
        // the exact case from the bug report: Alafasy vs Maher must not point at the same file
        check("Alafasy vs Maher url", false,
                Reciters.urlFor(2, 1, 1).equals(Reciters.urlFor(4, 1, 1)));
        check("Alafasy is a chapter stream", true, Reciters.chapterUrl(2, 1).endsWith("mishari_al_afasy/murattal/1.mp3"));
        check("Maher is per ayah", true, Reciters.urlFor(4, 1, 1).endsWith("MaherAlMuaiqly128kbps/001001.mp3"));
        // surah and ayah padding in the per-ayah url
        check("three digit surah", true, Reciters.ayahUrl(4, 114, 6).endsWith("/114006.mp3"));
        // out of range indices clamp instead of crashing
        check("index clamps high", Reciters.name(n - 1), Reciters.name(n + 5));
        check("index clamps low", Reciters.name(0), Reciters.name(-3));

        System.out.println("passed: " + passed + "  failed: " + failed);
        System.out.println(failed == 0 ? "ALL PASS" : "TESTS FAILED");
        if (failed != 0) System.exit(1);
    }

    private static boolean unique(String[] a) {
        for (int i = 0; i < a.length; i++)
            for (int j = i + 1; j < a.length; j++)
                if (a[i].equals(a[j])) return false;
        return true;
    }
}
