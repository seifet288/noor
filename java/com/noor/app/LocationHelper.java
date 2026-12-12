package com.noor.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/**
 * "Use my location": asks for the permission when it is missing, tells the caller when the
 * lookup starts and when it fails, and always answers with a city from the app's own list so
 * the name shown and the times calculated match the manual picker exactly.
 */
public class LocationHelper {

    public static final int REQ = 4201;

    /** How long we wait for a first fix before telling the user to try elsewhere. */
    private static final long TIMEOUT_MS = 20000L;
    /** A cached fix younger than this is good enough to use straight away. */
    private static final long FRESH_MS = 5L * 60L * 1000L;

    public static final String SETTINGS_APP = "app";
    public static final String SETTINGS_LOCATION = "location";

    public interface Callback {
        /** The lookup started: show "بندور على موقعك…" until one of the two below arrives. */
        void onStart();

        /** nearest is never null when the app's city list loaded. */
        void onLocation(double lat, double lon, CitiesRepo.City nearest);

        /** settingsAction is SETTINGS_APP, SETTINGS_LOCATION, or null when settings cannot help. */
        void onError(String message, String settingsAction);
    }

    private static Callback pending;
    private static LocationManager lm;
    private static LocationListener listener;
    private static final Handler handler = new Handler(Looper.getMainLooper());

    private static final Runnable timeout = new Runnable() {
        @Override public void run() {
            fail("مش لاقي موقعك دلوقتي. جرّب في مكان مفتوح، أو اختار المدينة يدويًا.", null);
        }
    };

    private static Prefs prefs() {
        return App.I != null ? App.I.prefs : null;
    }

    public static boolean hasPermission(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /** Entry point for the "use my location" row. */
    public static void requestGps(Activity a, Callback cb) {
        cancel();
        pending = cb;
        if (!hasPermission(a)) {
            boolean asked = prefs() != null && prefs().gpsAsked();
            boolean canAsk = a.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                    || a.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (asked && !canAsk) {
                // Refused for good: the dialog never shows again, only the system settings can undo it.
                fail("إذن الموقع مرفوض. فعّله من إعدادات التطبيق عشان نحدد مدينتك تلقائيًا.", SETTINGS_APP);
                return;
            }
            if (prefs() != null) prefs().setGpsAsked(true);
            if (cb != null) cb.onStart();
            a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, REQ);
            return;
        }
        fetch(a);
    }

    /** Called from the activity once the permission dialog closes. */
    public static void onPermissionResult(Activity a, boolean granted) {
        if (granted) {
            if (a != null) fetch(a);
            return;
        }
        boolean canAsk = a != null && (a.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                || a.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION));
        if (canAsk) {
            fail("من غير إذن الموقع مش هنقدر نحدد مدينتك. اختار المدينة يدويًا من القائمة.", null);
        } else {
            fail("إذن الموقع مرفوض. فعّله من إعدادات التطبيق عشان نحدد مدينتك تلقائيًا.", SETTINGS_APP);
        }
    }

    private static void fetch(Activity a) {
        lm = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            fail("خدمة الموقع غير متاحة على هذا الجهاز. اختار المدينة يدويًا.", null);
            return;
        }
        boolean gpsOn = false, netOn = false;
        try {
            gpsOn = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
            netOn = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Exception ignored) { }
        if (!gpsOn && !netOn) {
            fail("خدمة الموقع مقفولة في الهاتف. افتحها من إعدادات الموقع أو اختار المدينة يدويًا.", SETTINGS_LOCATION);
            return;
        }
        if (pending != null) pending.onStart();

        Location best = null;
        try {
            for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                if (!lm.isProviderEnabled(p)) continue;
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
        } catch (SecurityException ignored) { }
        if (best != null && System.currentTimeMillis() - best.getTime() < FRESH_MS) {
            deliver(best);
            return;
        }
        try {
            listener = new LocationListener() {
                @Override public void onLocationChanged(Location location) { deliver(location); }
                @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
                @Override public void onProviderEnabled(String provider) { }
                @Override public void onProviderDisabled(String provider) { }
            };
            if (gpsOn) lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper());
            if (netOn) lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper());
            handler.postDelayed(timeout, TIMEOUT_MS);
        } catch (SecurityException e) {
            fail("لم يتم منح إذن الموقع.", SETTINGS_APP);
        } catch (Throwable t) {
            fail("تعذّر تشغيل خدمة الموقع. اختار المدينة يدويًا.", null);
        }
    }

    private static void deliver(Location l) {
        if (l == null) { fail("تعذّر تحديد موقعك. اختار المدينة يدويًا.", null); return; }
        handler.removeCallbacks(timeout);
        removeUpdates();
        CitiesRepo.City nearest = nearestCity(l.getLatitude(), l.getLongitude());
        if (pending != null) pending.onLocation(l.getLatitude(), l.getLongitude(), nearest);
        pending = null;
    }

    private static void fail(String message, String settingsAction) {
        handler.removeCallbacks(timeout);
        removeUpdates();
        if (pending != null) pending.onError(message, settingsAction);
        pending = null;
    }

    private static void removeUpdates() {
        try { if (lm != null && listener != null) lm.removeUpdates(listener); } catch (Exception ignored) { }
        listener = null;
    }

    /** Drops a pending lookup (the screen went away, or the user tapped again). */
    public static void cancel() {
        handler.removeCallbacks(timeout);
        removeUpdates();
        pending = null;
    }

    /** Nearest city in the app's own list, so its name and time zone are the ones the picker uses. */
    public static CitiesRepo.City nearestCity(double lat, double lon) {
        CitiesRepo.City best = null;
        double bestKm = Double.MAX_VALUE;
        if (App.I != null && App.I.cities != null) {
            for (CitiesRepo.City city : App.I.cities.cities) {
                double km = distanceKm(lat, lon, city.lat, city.lon);
                if (km < bestKm) { bestKm = km; best = city; }
            }
        }
        return best;
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
