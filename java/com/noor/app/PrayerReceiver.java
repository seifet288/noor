package com.noor.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;
import java.util.TimeZone;

public class PrayerReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String name = intent != null ? intent.getStringExtra("name") : null;
        if (name == null) name = "الصلاة";
        Prefs prefs = new Prefs(context);
        double[] times = PrayerCalculator.computeFor(Calendar.getInstance(TimeZone.getTimeZone(prefs.cityTz())),
                prefs.cityLat(), prefs.cityLon(), prefs.cityTz(), prefs.method());
        String time = "";
        for (int i = 0; i < PrayerCalculator.NAMES.length; i++) {
            if (PrayerCalculator.NAMES[i].equals(name)) time = PrayerCalculator.format(times[i]);
        }
        if (prefs.adhanMode() != 2) {
            // full adhan on the alarm stream: audible in silent mode and in Do Not Disturb
            Intent svc = new Intent(context, AdhanService.class);
            svc.putExtra("name", name);
            svc.putExtra("time", time);
            svc.putExtra("res", prefs.adhanMode() == 1 ? R.raw.adhan_short : R.raw.adhan_full);
            int idx = -1;
            for (int i = 0; i < PrayerCalculator.NAMES.length; i++) {
                if (PrayerCalculator.NAMES[i].equals(name)) idx = i;
            }
            svc.putExtra("idx", idx);
            try {
                if (android.os.Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
                else context.startService(svc);
            } catch (Throwable t) {
                Notifications.showPrayer(context, name, time);
            }
        } else {
            Notifications.showPrayer(context, name, time);
        }
        Notifications.scheduleAll(context);
    }
}
