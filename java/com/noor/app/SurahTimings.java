package com.noor.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.JsonReader;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * One continuous audio file per surah, plus the moment every ayah starts inside it.
 * The file is streamed from QuranicAudio and the ayah boundaries come from the Quran.com
 * API (chapter recitations, segments). The boundaries are cached on the device (a few KB),
 * so a surah that was opened once keeps its highlight even without a network.
 */
public final class SurahTimings {

    public interface Callback { void onTimings(SurahTimings t); }

    public String url = "";
    public int[] from = new int[0];
    public int[] to = new int[0];
    public int surah;
    public int chapterId;

    private SurahTimings() { }

    // The streaming URL is not guessed here: the Quran.com response carries the exact
    // audio_url for the reciter and surah, and that is what the player opens.

    /** Builds a table from boundaries we computed ourselves (no network, no cache entry). */
    public static SurahTimings of(int surah, int chapterId, int[][] pairs) {
        SurahTimings t = new SurahTimings();
        t.surah = surah;
        t.chapterId = chapterId;
        t.url = "";
        t.from = new int[pairs.length];
        t.to = new int[pairs.length];
        for (int i = 0; i < pairs.length; i++) {
            t.from[i] = pairs[i][0];
            t.to[i] = pairs[i][1];
        }
        return t;
    }

    public int count() { return from.length; }

    public int startOf(int ayah) {
        int i = Math.max(0, Math.min(ayah - 1, from.length - 1));
        return from.length == 0 ? 0 : from[i];
    }

    /** 1-based ayah that contains this position, or -1 when the boundaries are unknown. */
    public int ayahAt(int ms) {
        if (from.length == 0) return -1;
        int lo = 0, hi = from.length - 1, best = 0;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            if (from[mid] <= ms) { best = mid; lo = mid + 1; } else { hi = mid - 1; }
        }
        return best + 1;
    }

    // ---- cache -------------------------------------------------------------------------

    private static final String STORE = "noor_surah_timings";

    private static String key(int chapterId, int surah) { return chapterId + "_" + surah; }

    public static SurahTimings cached(Context c, int chapterId, int surah) {
        try {
            SharedPreferences sp = c.getSharedPreferences(STORE, 0);
            String raw = sp.getString(key(chapterId, surah), "");
            if (raw == null || raw.length() < 8) return null;
            int bar = raw.indexOf('|');
            if (bar < 0) return null;
            String[] parts = raw.substring(bar + 1).split(";");
            SurahTimings t = new SurahTimings();
            t.url = raw.substring(0, bar);
            t.surah = surah;
            t.chapterId = chapterId;
            int n = parts.length;
            t.from = new int[n];
            t.to = new int[n];
            for (int i = 0; i < n; i++) {
                int comma = parts[i].indexOf(',');
                t.from[i] = Integer.parseInt(parts[i].substring(0, comma));
                t.to[i] = Integer.parseInt(parts[i].substring(comma + 1));
            }
            return t;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void save(Context c, SurahTimings t) {
        try {
            StringBuilder sb = new StringBuilder(t.url == null ? "" : t.url).append('|');
            for (int i = 0; i < t.from.length; i++) {
                if (i > 0) sb.append(';');
                sb.append(t.from[i]).append(',').append(t.to[i]);
            }
            c.getSharedPreferences(STORE, 0).edit().putString(key(t.chapterId, t.surah), sb.toString()).apply();
        } catch (Throwable ignored) { }
    }

    // ---- network -----------------------------------------------------------------------

    /** Reads the boundaries in the background and answers on the main thread. */
    public static void fetch(final Context c, final int chapterId, final int surah, final Callback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override public void run() {
                final SurahTimings t = download(c, chapterId, surah);
                if (t == null) return;
                save(c, t);
                main.post(new Runnable() {
                    @Override public void run() { if (cb != null) cb.onTimings(t); }
                });
            }
        }).start();
    }

    private static SurahTimings download(Context c, int chapterId, int surah) {
        HttpURLConnection con = null;
        JsonReader r = null;
        try {
            URL url = new URL("https://api.quran.com/api/v4/chapter_recitations/" + chapterId + "/" + surah + "?segments=true");
            con = (HttpURLConnection) url.openConnection();
            con.setConnectTimeout(10000);
            con.setReadTimeout(15000);
            con.setRequestProperty("Accept", "application/json");
            if (con.getResponseCode() != 200) return null;
            r = new JsonReader(new InputStreamReader(con.getInputStream(), "UTF-8"));
            SurahTimings t = new SurahTimings();
            t.surah = surah;
            t.chapterId = chapterId;
            java.util.ArrayList<Integer> froms = new java.util.ArrayList<>();
            java.util.ArrayList<Integer> tos = new java.util.ArrayList<>();
            r.beginObject();
            while (r.hasNext()) {
                if (!"audio_file".equals(r.nextName())) { r.skipValue(); continue; }
                r.beginObject();
                while (r.hasNext()) {
                    String name = r.nextName();
                    if ("audio_url".equals(name)) { t.url = r.nextString(); continue; }
                    if (!"timestamps".equals(name)) { r.skipValue(); continue; }
                    r.beginArray();
                    while (r.hasNext()) {
                        r.beginObject();
                        int from = -1, to = -1;
                        while (r.hasNext()) {
                            String f = r.nextName();
                            if ("timestamp_from".equals(f)) from = r.nextInt();
                            else if ("timestamp_to".equals(f)) to = r.nextInt();
                            else r.skipValue();
                        }
                        r.endObject();
                        if (from >= 0 && to > from) { froms.add(from); tos.add(to); }
                    }
                    r.endArray();
                }
                r.endObject();
            }
            r.endObject();
            if (froms.isEmpty()) return null;
            t.from = new int[froms.size()];
            t.to = new int[tos.size()];
            for (int i = 0; i < froms.size(); i++) { t.from[i] = froms.get(i); t.to[i] = tos.get(i); }
            return t;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (r != null) try { r.close(); } catch (Throwable ignored) { }
            if (con != null) try { con.disconnect(); } catch (Throwable ignored) { }
        }
    }
}
