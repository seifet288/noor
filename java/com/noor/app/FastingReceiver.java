package com.noor.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.TimeZone;

public class FastingReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs prefs = new Prefs(context);
        if (prefs.fastingNotif()) {
            String text = FastingRepo.tomorrowReminder(TimeZone.getTimeZone(prefs.cityTz()));
            if (text != null) Notifications.showFasting(context, text);
        }
        Notifications.scheduleFasting(context);
    }
}
