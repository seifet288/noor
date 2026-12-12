package com.noor.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Daily background look for a new version; shows one notification per published build. */
public class UpdateCheckReceiver extends BroadcastReceiver {

    @Override public void onReceive(Context context, Intent intent) {
        try {
            if (App.I == null) return;
            App.I.checkForUpdateNow();
        } catch (Throwable ignored) { }
    }
}
