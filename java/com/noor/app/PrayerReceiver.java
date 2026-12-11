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
        Notifications.showPrayer(context, name, time);
        Notifications.scheduleAll(context);
    }
}
