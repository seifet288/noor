package com.noor.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Checks the published version.json on the app's public repo and reports whether a newer
 * build is available. Runs on a background thread; the callback lands on the main thread.
 */
public class UpdateChecker {

    public static final String VERSION_URL =
            "https://raw.githubusercontent.com/seifet288/noor/main/version.json";

    public static class Info {
        public int versionCode;
        public String versionName = "";
        public String apkUrl = "";
        public String notes = "";
        public long size;
    }

    public interface Callback {
        /** info is null when the check failed (offline, bad json, ...). */
        void onResult(Info info, boolean updateAvailable, String error);
    }

    public static void check(final Context c, final Callback cb) {
        check(c, cb, 10000);
    }

    /**
     * @param timeoutMs connect and read budget. The background check runs inside a broadcast and
     *                  has to answer well inside the receiver's time limit, so it asks for less.
     */
    public static void check(final Context c, final Callback cb, final int timeoutMs) {
        final Context app = c.getApplicationContext();
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override public void run() {
                Info info = null;
                String err = null;
                try {
                    // A unique query string keeps raw.githubusercontent's CDN from serving an old
                    // copy for minutes after a release, which looks exactly like "no update".
                    String url = VERSION_URL + "?t=" + System.currentTimeMillis();
                    HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                    conn.setConnectTimeout(timeoutMs);
                    conn.setReadTimeout(timeoutMs);
                    conn.setUseCaches(false);
                    conn.setRequestProperty("Cache-Control", "no-cache, no-store");
                    conn.setRequestProperty("Pragma", "no-cache");
                    conn.connect();
                    int code = conn.getResponseCode();
                    if (code != 200) throw new Exception("HTTP " + code);
                    StringBuilder sb = new StringBuilder();
                    BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    conn.disconnect();
                    JSONObject o = new JSONObject(sb.toString());
                    info = new Info();
                    info.versionCode = o.optInt("versionCode", 0);
                    info.versionName = o.optString("versionName", "");
                    info.apkUrl = o.optString("apk", "");
                    info.notes = o.optString("notes", "");
                    info.size = o.optLong("size", 0);
                    if (info.versionCode <= 0 || info.apkUrl.length() == 0) {
                        info = null;
                        err = "بيانات التحديث غير مكتملة";
                    }
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final Info fi = info;
                final String fe = err;
                main.post(new Runnable() {
                    @Override public void run() {
                        int current = 0;
                        try {
                            current = app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionCode;
                        } catch (Exception ignored) { }
                        boolean newer = fi != null && fi.versionCode > current;
                        cb.onResult(fi, newer, fe);
                    }
                });
            }
        }).start();
    }
}
