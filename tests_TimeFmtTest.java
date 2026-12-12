package com.noor.app;

/**
 * JVM tests for the prayer countdown text: always zero padded, always HH:MM:SS, never "3:15:3".
 * Drives the same TimeFmt the home screen's ticker calls.
 */
public final class TimeFmtTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String what, Object want, Object got) {
        if (String.valueOf(want).equals(String.valueOf(got))) passed++;
        else { failed++; System.out.println("FAIL " + what + ": want " + want + " got " + got); }
    }

    public static void main(String[] args) {
        // The exact case from the device: 3h 15m 3s must read 03:15:03.
        check("3h15m3s", "03:15:03", TimeFmt.hms(3 * 3600 + 15 * 60 + 3));
        check("zero", "00:00:00", TimeFmt.hms(0));
        check("negative clamps to zero", "00:00:00", TimeFmt.hms(-50));
        check("one second", "00:00:01", TimeFmt.hms(1));
        check("nine seconds", "00:00:09", TimeFmt.hms(9));
        check("one minute", "00:01:00", TimeFmt.hms(60));
        check("59m59s", "00:59:59", TimeFmt.hms(3599));
        check("one hour", "01:00:00", TimeFmt.hms(3600));
        check("ten hours", "10:00:00", TimeFmt.hms(36000));
        check("three digit hours", "100:00:00", TimeFmt.hms(360000));
        check("every field is two chars", true, allFieldsPadded(7 * 3600 + 8 * 60 + 9));
        // no single-digit group can ever appear
        boolean ok = true;
        for (long s = 0; s < 200000; s += 7) {
            String t = TimeFmt.hms(s);
            String[] parts = t.split(":");
            if (parts.length != 3) { ok = false; break; }
            if (parts[0].length() < 2 || parts[1].length() != 2 || parts[2].length() != 2) { ok = false; break; }
        }
        check("padded across 200k seconds", true, ok);
        System.out.println("passed: " + passed + "  failed: " + failed);
        System.out.println(failed == 0 ? "ALL PASS" : "TESTS FAILED");
        if (failed != 0) System.exit(1);
    }

    private static boolean allFieldsPadded(long secs) {
        String[] p = TimeFmt.hms(secs).split(":");
        return p[0].equals("07") && p[1].equals("08") && p[2].equals("09");
    }
}
