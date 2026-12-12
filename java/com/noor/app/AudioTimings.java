package com.noor.app;

/**
 * Ayah boundaries that we computed ourselves from a reciter's audio (see the timings pipeline),
 * shipped as an asset. Only surahs that passed the quality check are in the file; anything else
 * returns null and the player falls back to playing the surah without an ayah highlight rather
 * than faking one.
 */
public final class AudioTimings {

    public static final String ASSET = "sobhi_timings.json";

    private static String raw;
    private static boolean loaded;

    private AudioTimings() { }

    /** Parses one surah out of the asset text: {"1": [[from,to],...], ...}. */
    public static int[][] parse(String json, int surah) {
        if (json == null) return null;
        String key = "\"" + surah + "\"";
        int k = json.indexOf(key);
        if (k < 0) return null;
        int open = json.indexOf('[', k);
        if (open < 0) return null;
        // the outer array ends at the matching bracket of the value
        int depth = 0, end = -1;
        for (int i = open; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (ch == '[') depth++;
            else if (ch == ']') { depth--; if (depth == 0) { end = i; break; } }
        }
        if (end < 0) return null;
        String body = json.substring(open + 1, end);
        java.util.ArrayList<int[]> pairs = new java.util.ArrayList<>();
        int i = 0;
        while (i < body.length()) {
            int a = body.indexOf('[', i);
            if (a < 0) break;
            int b = body.indexOf(']', a);
            if (b < 0) break;
            String[] parts = body.substring(a + 1, b).split(",");
            if (parts.length == 2) {
                try {
                    pairs.add(new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())});
                } catch (NumberFormatException ignored) { }
            }
            i = b + 1;
        }
        if (pairs.isEmpty()) return null;
        return pairs.toArray(new int[pairs.size()][]);
    }

}
