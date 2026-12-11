package com.noor.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SalawatReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Notifications.showSalawat(context);
        Notifications.scheduleSalawat(context);
    }
}
