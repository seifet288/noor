package com.noor.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

public class LocationHelper {

    public interface Callback {
        void onLocation(double lat, double lon, String label);
        void onError(String message);
    }

    private static Callback pending;

    public static void requestGps(Activity a, Callback cb) {
        pending = cb;
        if (a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 4201);
            return;
        }
        fetch(a);
    }

    public static void onPermissionResult(boolean granted) {
        if (!granted) {
            if (pending != null) pending.onError("لم يتم منح إذن الموقع. يمكنك اختيار المدينة يدويًا.");
            pending = null;
        }
    }

    private static void fetch(final Activity a) {
        final LocationManager lm = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            if (pending != null) pending.onError("خدمة الموقع غير متاحة على هذا الجهاز.");
            pending = null;
            return;
        }
        Location best = null;
        try {
            for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                if (lm.isProviderEnabled(p)) {
                    Location l = lm.getLastKnownLocation(p);
                    if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                }
            }
        } catch (SecurityException ignored) {
        }
        if (best != null && System.currentTimeMillis() - best.getTime() < 10 * 60 * 1000) {
            deliver(best.getLatitude(), best.getLongitude());
            return;
        }
        try {
            final LocationListener listener = new LocationListener() {
                @Override public void onLocationChanged(Location location) {
                    try { lm.removeUpdates(this); } catch (Exception ignored) { }
                    deliver(location.getLatitude(), location.getLongitude());
                }
                @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
                @Override public void onProviderEnabled(String provider) {}
                @Override public void onProviderDisabled(String provider) {}
            };
            boolean requested = false;
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, listener, Looper.getMainLooper());
                requested = true;
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, listener, Looper.getMainLooper());
                requested = true;
            }
            if (!requested) {
                if (pending != null) pending.onError("خدمة الموقع مقفولة في الهاتف. افتحها أو اختار المدينة يدويًا.");
                pending = null;
            }
        } catch (SecurityException e) {
            if (pending != null) pending.onError("لم يتم منح إذن الموقع.");
            pending = null;
        }
    }

    private static void deliver(double lat, double lon) {
        if (pending != null) pending.onLocation(lat, lon, "موقعي الحالي");
        pending = null;
    }
}
