package com.noor.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Wakes the app once a day to look for a new published version. */
public final class UpdateScheduler {

    private static final long DAY = 24L * 3600L * 1000L;

    private UpdateScheduler() { }

    public static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            PendingIntent pi = pending(c);
            am.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + 6L * 3600L * 1000L, DAY, pi);
        } catch (Throwable ignored) { }
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, UpdateCheckReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, 4321, i, flags);
    }
}
