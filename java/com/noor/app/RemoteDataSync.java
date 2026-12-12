package com.noor.app;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Downloads the small data file (calendar corrections) and keeps the last good copy in prefs, so a
 * correction reaches every device without a new APK.
 */
public final class RemoteDataSync {

    private RemoteDataSync() { }

    public static void refresh(final Context context) {
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(RemoteData.URL).openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    conn.setRequestProperty("Cache-Control", "no-cache");
                    conn.connect();
                    if (conn.getResponseCode() != 200) { conn.disconnect(); return; }
                    StringBuilder sb = new StringBuilder();
                    BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    conn.disconnect();
                    String raw = sb.toString();
                    RemoteData parsed = RemoteData.parse(raw);
                    Prefs p = App.I != null ? App.I.prefs : new Prefs(app);
                    p.setRemoteData(raw);
                    p.setRemoteDataAt(System.currentTimeMillis());
                    RemoteData.current = parsed;
                } catch (Throwable ignored) {
                    // offline or a bad file: keep whatever we already have
                }
            }
        }).start();
    }
}
