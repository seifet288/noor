package com.noor.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Fires at a prayer time. The city, the method and the time are read again from the app's own
 * settings and calculator at this moment, so the notification always shows the city the user
 * has now and the exact time the prayer times screen shows. A schedule made for another city
 * or method is stale: it is rebuilt instead of announcing a prayer at the wrong moment.
 */
public class PrayerReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs prefs = new Prefs(context);
        int idx = intent != null ? intent.getIntExtra("idx", -1) : -1;
        String schedCity = intent != null ? intent.getStringExtra("city") : null;
        int schedMethod = intent != null ? intent.getIntExtra("method", prefs.method()) : prefs.method();
        long schedAt = intent != null ? intent.getLongExtra("at", 0L) : 0L;

        TimeZone tz = TimeZone.getTimeZone(prefs.cityTz());
        Calendar now = Calendar.getInstance(tz);
        String city = prefs.cityName();

        boolean samePlace = schedCity == null || (schedCity.equals(city) && schedMethod == prefs.method());
        boolean sameDay = schedAt <= 0 || Math.abs(System.currentTimeMillis() - schedAt) < 6L * 3600L * 1000L;
        if (idx < 0 || idx >= PrayerCalculator.NAMES.length || !samePlace || !sameDay) {
            Notifications.scheduleAll(context);
            return;
        }

        double[] times = PrayerCalculator.computeFor(now, prefs.cityLat(), prefs.cityLon(),
                prefs.cityTz(), prefs.method());
        String name = PrayerCalculator.NAMES[idx];
        String time = PrayerCalculator.format(times[idx]);

        if (prefs.adhanMode() != 2) {
            // full adhan on the alarm stream: audible in silent mode and in Do Not Disturb
            Intent svc = new Intent(context, AdhanService.class);
            svc.putExtra("name", name);
            svc.putExtra("time", time);
            svc.putExtra("city", city);
            svc.putExtra("res", prefs.adhanMode() == 1 ? R.raw.adhan_short : R.raw.adhan_full);
            svc.putExtra("idx", idx);
            try {
                if (android.os.Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
                else context.startService(svc);
            } catch (Throwable t) {
                Notifications.showPrayer(context, name, time, city);
            }
        } else {
            Notifications.showPrayer(context, name, time, city);
        }
        Notifications.scheduleAll(context);
    }
}
