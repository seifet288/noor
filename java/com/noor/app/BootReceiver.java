package com.noor.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Notifications.ensureChannels(context);
        Notifications.scheduleAll(context);
        // Alarms do not survive a restart: the six-hour update check has to be armed again.
        UpdateScheduler.schedule(context);
    }
}
