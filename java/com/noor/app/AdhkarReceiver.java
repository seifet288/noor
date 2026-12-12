package com.noor.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Morning and evening adhkar reminders: show one, then book the next. */
public class AdhkarReceiver extends BroadcastReceiver {

    public static final String EXTRA_EVENING = "evening";

    @Override public void onReceive(Context context, Intent intent) {
        Prefs prefs = new Prefs(context);
        boolean evening = intent != null && intent.getBooleanExtra(EXTRA_EVENING, false);
        if (prefs.adhkarNotif()) Notifications.showAdhkar(context, evening);
        Notifications.scheduleAdhkar(context);
    }
}
