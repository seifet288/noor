package com.noor.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Fires just after midnight in the chosen governorate and re-arms everything for the new day.
 *
 * Prayer alarms are set for today and tomorrow; without this the app relied on being opened (or on
 * a prayer alarm firing) to roll the schedule forward, so a phone left alone for a couple of days
 * silently lost its adhan. Now every night at 00:10 the whole schedule is rebuilt from the new
 * day's times, and it re-arms itself for the following night.
 */
public class DayRolloverReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Notifications.ensureChannels(context);
            Notifications.scheduleAll(context);
        } catch (Throwable ignored) { }
    }
}
