package com.noor.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Six-hourly background look for a new version; shows one notification per published build.
 *
 * The check is a network call, so the receiver keeps its process alive with goAsync() until the
 * answer has been stored and the notification posted. Without that the process can be torn down
 * the moment onReceive returns, and the check would only ever work while the app was open.
 */
public class UpdateCheckReceiver extends BroadcastReceiver {

    @Override public void onReceive(Context context, Intent intent) {
        final PendingResult pending = goAsync();
        try {
            if (App.I == null) { pending.finish(); return; }
            // 4s each way: a broadcast has a fixed budget, and raw.githubusercontent answers in
            // well under a second on a working connection.
            UpdateChecker.check(context, new UpdateChecker.Callback() {
                @Override public void onResult(UpdateChecker.Info info, boolean newer, String error) {
                    try {
                        if (App.I != null) App.I.saveUpdateResult(info, newer);
                    } catch (Throwable ignored) {
                    } finally {
                        try { pending.finish(); } catch (Throwable ignored) { }
                    }
                }
            }, 4000);
        } catch (Throwable t) {
            try { pending.finish(); } catch (Throwable ignored) { }
        }
    }
}
