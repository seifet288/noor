package com.noor.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.HashSet;
import java.util.Set;

public class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getSharedPreferences("noor", Context.MODE_PRIVATE);
    }

    private int gi(String k, int d) { return sp.getInt(k, d); }
    private void si(String k, int v) { sp.edit().putInt(k, v).apply(); }
    private boolean gb(String k, boolean d) { return sp.getBoolean(k, d); }
    private void sb(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
    private String gs(String k, String d) { return sp.getString(k, d); }
    private void ss(String k, String v) { sp.edit().putString(k, v).apply(); }

    public boolean isDarkMode(android.content.Context c) {
        int m = themeMode();
        if (m == 1) return false;
        if (m == 2) return true;
        int ui = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return ui == Configuration.UI_MODE_NIGHT_YES;
    }

    public int themeMode() { return gi("theme", 0); }
    public void setThemeMode(int m) { si("theme", m); }

    public int method() { return gi("method", 2); }
    public void setMethod(int m) { si("method", m); }

    public int reciter() { return gi("reciter", 2); }
    public void setReciter(int r) { si("reciter", r); }

    /** True once the user picked a place themselves (first run or settings). */
    public boolean cityChosen() { return gb("cityChosen", false); }
    public void setCityChosen(boolean v) { sb("cityChosen", v); }

    public String cityName() { return gs("cityName", "الجيزة"); }
    public float cityLat() { return sp.getFloat("cityLat", 30.0094f); }
    public float cityLon() { return sp.getFloat("cityLon", 31.2086f); }
    public String cityTz() { return gs("cityTz", "Africa/Cairo"); }
    public boolean useGps() { return gb("useGps", false); }

    public void setCity(String name, double lat, double lon, String tz) {
        sp.edit().putString("cityName", name).putFloat("cityLat", (float) lat)
                .putFloat("cityLon", (float) lon).putString("cityTz", tz).putBoolean("useGps", false).apply();
    }

    /** A fix from the device: the nearest city supplies the name and the time zone. */
    public void setGps(double lat, double lon, String name, String tz) {
        android.content.SharedPreferences.Editor e = sp.edit().putFloat("cityLat", (float) lat)
                .putFloat("cityLon", (float) lon).putString("cityName", name).putBoolean("useGps", true);
        if (tz != null && tz.length() > 0) e.putString("cityTz", tz);
        e.apply();
    }

    /** True once the location permission dialog was shown, so a refusal can be told apart from a first ask. */
    public boolean gpsAsked() { return gb("gpsAsked", false); }
    public void setGpsAsked(boolean v) { sb("gpsAsked", v); }

    /** The page a reader stopped at in one story, kept per story and across restarts. */
    public int storyPageOf(int storyId) { return gi("storyPage_" + storyId, 0); }

    public void setStoryPageOf(int storyId, int page) {
        if (storyId <= 0 || page < 0) return;
        sp.edit().putInt("storyPage_" + storyId, page).apply();
    }

    /** The ayah the reader stopped at in one surah, kept per surah and across restarts. */
    public int lastAyahOf(int surah) { return gi("lastAyah_" + surah, 0); }

    public void setLastAyahOf(int surah, int ayah) {
        if (surah <= 0 || ayah <= 0) return;
        sp.edit().putInt("lastAyah_" + surah, ayah).apply();
    }

    public int lastSurah() { return gi("lastSurah", 1); }
    public int lastAyah() { return gi("lastAyah", 1); }
    public void setLastRead(int s, int a) {
        sp.edit().putInt("lastSurah", s).putInt("lastAyah", a)
                .putLong("lastReadAt", System.currentTimeMillis()).apply();
    }
    public long lastReadAt() { return sp.getLong("lastReadAt", 0); }

    public int tasbihCount() { return gi("tasbihCount", 0); }
    public void setTasbihCount(int v) { si("tasbihCount", v); }
    public int tasbihTotal() { return gi("tasbihTotal", 0); }
    public void setTasbihTotal(int v) { si("tasbihTotal", v); }
    public int tasbihDhikr() { return gi("tasbihDhikr", 0); }
    public void setTasbihDhikr(int v) { si("tasbihDhikr", v); }
    public String tasbihDay() { return gs("tasbihDay", ""); }
    public void setTasbihDay(String d) { ss("tasbihDay", d); }
    public int tasbihToday() { return gi("tasbihToday", 0); }
    public void setTasbihToday(int v) { si("tasbihToday", v); }

    public int salawatCount() { return gi("salawat", 0); }
    public void setSalawatCount(int v) { si("salawat", v); }

    public Set<String> favorites() {
        return new HashSet<>(sp.getStringSet("favs", new HashSet<String>()));
    }

    public boolean isFav(String key) { return favorites().contains(key); }

    public boolean inSet(String name, String key) {
        return sp.getStringSet(name, new HashSet<String>()).contains(key);
    }

    public void toggleSet(String name, String key) {
        Set<String> s = new HashSet<>(sp.getStringSet(name, new HashSet<String>()));
        if (!s.remove(key)) s.add(key);
        sp.edit().putStringSet(name, s).apply();
    }

    public void toggleFav(String key) {
        Set<String> f = favorites();
        if (!f.remove(key)) f.add(key);
        sp.edit().putStringSet("favs", f).apply();
    }

    /** Keep playing the next surah when one ends. */
    /** 0 = off, 1 = repeat the ayah, 2 = repeat the surah. */
    public int repeatMode() { return gi("repeatMode", 0); }

    public void setRepeatMode(int v) { si("repeatMode", v); }

    public boolean autoNextSurah() { return gb("autoNextSurah", true); }

    public void setAutoNextSurah(boolean v) { sb("autoNextSurah", v); }

    public boolean prayerNotif() { return gb("prayerNotif", true); }
    public void setPrayerNotif(boolean v) { sb("prayerNotif", v); }

    public boolean prayerOn(String name) { return gb("pOn_" + name, true); }
    public void setPrayerOn(String name, boolean v) { sb("pOn_" + name, v); }

    public boolean salawatNotif() { return gb("salawatNotif", true); }
    public void setSalawatNotif(boolean v) { sb("salawatNotif", v); }
    public int salawatPerDay() { return gi("salawatPerDay", 3); }
    public void setSalawatPerDay(int v) { si("salawatPerDay", v); }

    private String dayKey() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return c.get(java.util.Calendar.YEAR) + "-" + (c.get(java.util.Calendar.MONTH) + 1) + "-" + c.get(java.util.Calendar.DAY_OF_MONTH);
    }

    /** How many times each dhikr of a category was said today; zeroes once the day changes. */
    public int[] adhkarCounts(String cat, int n) {
        int[] out = new int[Math.max(0, n)];
        String raw = gs("adhkarCounts_" + cat, "");
        int bar = raw.indexOf('|');
        if (bar < 0 || !raw.substring(0, bar).equals(dayKey())) return out;
        String[] parts = raw.substring(bar + 1).split(",");
        for (int i = 0; i < out.length && i < parts.length; i++) {
            try { out[i] = Integer.parseInt(parts[i].trim()); } catch (Exception ignored) { }
        }
        return out;
    }

    public void setAdhkarCounts(String cat, int[] counts) {
        StringBuilder sb = new StringBuilder(dayKey()).append('|');
        for (int i = 0; i < counts.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(counts[i]);
        }
        ss("adhkarCounts_" + cat, sb.toString());
    }

    public String adhkarProgress(String cat) { return gs("adh_" + cat, ""); }
    public void setAdhkarProgress(String cat, String v) { ss("adh_" + cat, v); }

    /** Ayah of the day, kept for the whole local day so it does not change mid-day. */
    public String ayahDay() { return gs("ayahDay", ""); }
    public int ayahSura() { return gi("ayahSura", 0); }
    public int ayahNum() { return gi("ayahNum", 0); }
    public void setAyahOfDay(int sura, int num, String day) {
        sp.edit().putInt("ayahSura", sura).putInt("ayahNum", num).putString("ayahDay", day).apply();
    }

    /** Whether we already put the notification permission dialog in front of the user. */
    public boolean notifAsked() { return gb("notifAsked", false); }
    public void setNotifAsked(boolean v) { sb("notifAsked", v); }

    public boolean setupDone() { return gb("setupDone", false); }
    public void setSetupDone(boolean v) { sb("setupDone", v); }

    public int tasbihTarget() { return gi("tasbihTarget", 33); }
    public void setTasbihTarget(int v) { si("tasbihTarget", v); }

    /** Optional spoken lead-in file name for a prayer (index matches PrayerCalculator.KEYS). */
    public String preAdhanName(int idx) { return gs("preAdhan_" + idx, ""); }
    public void setPreAdhanName(int idx, String name) { ss("preAdhan_" + idx, name == null ? "" : name); }

    /** Morning and evening adhkar reminders. */
    public boolean adhkarNotif() { return gb("adhkarNotif", true); }

    public void setAdhkarNotif(boolean v) { sb("adhkarNotif", v); }

    public boolean fastingNotif() { return gb("fastingNotif", true); }
    public void setFastingNotif(boolean v) { sb("fastingNotif", v); }

    public boolean touchSound() { return gb("touchSound", true); }
    public void setTouchSound(boolean v) { sb("touchSound", v); }

    public boolean vibration() { return gb("vibration", true); }
    public void setVibration(boolean v) { sb("vibration", v); }

    public int speedIdx() { return gi("speedIdx", 1); }
    public void setSpeedIdx(int v) { si("speedIdx", v); }

    /** 0 = أذان كامل، 1 = تنبيه قصير، 2 = صامت */
    public int adhanMode() { return gi("adhanMode", 0); }
    public void setAdhanMode(int m) { si("adhanMode", m); }

    public int adhanReciter() { return gi("adhanReciter", 0); }
    public void setAdhanReciter(int r) { si("adhanReciter", r); }

    public boolean salawatVoice() { return gb("salawatVoice", true); }
    public void setSalawatVoice(boolean v) { sb("salawatVoice", v); }

    public int salawatEvery() { return gi("salawatEvery", 2); }
    public void setSalawatEvery(int h) { si("salawatEvery", h); }

    public boolean salawatAllDay() { return gb("salawatAllDay", false); }
    public void setSalawatAllDay(boolean v) { sb("salawatAllDay", v); }

    public long updateCheckedAt() { return sp.getLong("updateCheckedAt", 0L); }
    public void setUpdateCheckedAt(long v) { sp.edit().putLong("updateCheckedAt", v).apply(); }

    /** The version we already showed an "update available" notification for. */
    public int updateNotifiedCode() { return gi("updateNotifiedCode", 0); }
    public void setUpdateNotifiedCode(int v) { si("updateNotifiedCode", v); }

    /** When we last posted the "update available" notification. */
    public long updateNotifiedAt() { return sp.getLong("updateNotifiedAt", 0L); }
    public void setUpdateNotifiedAt(long v) { sp.edit().putLong("updateNotifiedAt", v).apply(); }

    /** The last copy of the published data file, and when we fetched it. */
    public String remoteData() { return gs("remoteData", ""); }
    public void setRemoteData(String v) { sp.edit().putString("remoteData", v).apply(); }
    public long remoteDataAt() { return sp.getLong("remoteDataAt", 0L); }
    public void setRemoteDataAt(long v) { sp.edit().putLong("remoteDataAt", v).apply(); }

    public int updateCode() { return gi("updateCode", 0); }
    public String updateName() { return gs("updateName", ""); }
    public void setUpdateInfo(int code, String name) {
        sp.edit().putInt("updateCode", code).putString("updateName", name).apply();
    }

    public String salawatText() { return gs("salawatText", "صلِّ على النبي ﷺ — اذكر الله"); }
    public void setSalawatText(String s) { ss("salawatText", s); }
}
