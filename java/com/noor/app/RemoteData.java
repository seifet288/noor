package com.noor.app;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The small data file the app reads from the repo so calendar corrections (a month that turned out
 * to be 30 days, for example) can reach everyone without shipping a new APK.
 *
 * Format:
 *   { "updated": "2026-12-12",
 *     "months": { "1447-9": 30 },
 *     "times":  { "cairo-fajr": "05:09" } }
 *
 * A month entry wins over the device calendar; when there is no entry the calendar decides.
 */
public final class RemoteData {

    public static final String URL =
            "https://raw.githubusercontent.com/seifet288/noor/main/data.json";

    /** The data the app is currently using; set once at startup from the cached copy. */
    public static RemoteData current = new RemoteData("", new LinkedHashMap<String, Integer>(),
            new LinkedHashMap<String, String>());

    public final String updated;
    public final Map<String, Integer> months;
    public final Map<String, String> times;

    public RemoteData(String updated, Map<String, Integer> months, Map<String, String> times) {
        this.updated = updated == null ? "" : updated;
        this.months = months == null ? new LinkedHashMap<String, Integer>() : months;
        this.times = times == null ? new LinkedHashMap<String, String>() : times;
    }

    public static String monthKey(int hy, int hm) {
        return hy + "-" + hm;
    }

    /** Parses the published file. Never throws: bad or empty input gives empty data. */
    public static RemoteData parse(String json) {
        Map<String, Integer> months = new LinkedHashMap<>();
        Map<String, String> times = new LinkedHashMap<>();
        String updated = "";
        try {
            Object root = MiniJson.parse(json);
            if (!(root instanceof Map)) return new RemoteData("", months, times);
            Map<?, ?> o = (Map<?, ?>) root;
            Object u = o.get("updated");
            if (u instanceof String) updated = (String) u;
            Object m = o.get("months");
            if (m instanceof Map) {
                for (Map.Entry<?, ?> e : ((Map<?, ?>) m).entrySet()) {
                    Object v = e.getValue();
                    int len = v instanceof Number ? ((Number) v).intValue() : -1;
                    if (v instanceof String) {
                        try { len = Integer.parseInt(((String) v).trim()); } catch (Exception ignored) { }
                    }
                    if (len >= 29 && len <= 30) months.put(String.valueOf(e.getKey()), len);
                }
            }
            Object t = o.get("times");
            if (t instanceof Map) {
                for (Map.Entry<?, ?> e : ((Map<?, ?>) t).entrySet()) {
                    Object v = e.getValue();
                    if (v != null) times.put(String.valueOf(e.getKey()), String.valueOf(v));
                }
            }
        } catch (Throwable ignored) {
            return new RemoteData("", new LinkedHashMap<String, Integer>(), new LinkedHashMap<String, String>());
        }
        return new RemoteData(updated, months, times);
    }

    /** The published length for a month when it has one, otherwise the calendar's own length. */
    public static int monthLength(RemoteData d, int hy, int hm, int calendarLength) {
        if (d == null) return calendarLength;
        Integer published = d.months.get(monthKey(hy, hm));
        if (published != null && published >= 29 && published <= 30) return published;
        return calendarLength;
    }

    /** The length the app should show, using the data currently loaded. */
    public static int monthLength(int hy, int hm, int calendarLength) {
        return monthLength(current, hy, hm, calendarLength);
    }

    public boolean hasMonths() {
        return !months.isEmpty();
    }

    public String updatedLabel() {
        if (updated.length() == 0) return "لسه مفيش تحديث بيانات";
        return updated;
    }
}
