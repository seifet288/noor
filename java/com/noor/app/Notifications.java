package com.noor.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import java.util.Calendar;
import java.util.Random;
import java.util.TimeZone;

public class Notifications {

    public static final String CH_PRAYER = "prayer_times";
    public static final String CH_SALAWAT = "salawat_reminders";

    public static void ensureChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (sound == null) sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        NotificationChannel prayer = new NotificationChannel(CH_PRAYER, "أوقات الصلاة", NotificationManager.IMPORTANCE_HIGH);
        prayer.setDescription("إشعار عند دخول وقت كل صلاة");
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        prayer.setSound(sound, attrs);
        prayer.enableVibration(true);
        nm.createNotificationChannel(prayer);

        NotificationChannel salawat = new NotificationChannel(CH_SALAWAT, "تذكير الصلاة على النبي", NotificationManager.IMPORTANCE_DEFAULT);
        salawat.setDescription("تذكيرات عشوائية خلال اليوم للصلاة على النبي ﷺ");
        salawat.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), attrs);
        nm.createNotificationChannel(salawat);
    }

    private static PendingIntent contentIntent(Context c) {
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, 9001, i, flags);
    }

    public static void showPrayer(Context c, String name, String time) {
        ensureChannels(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CH_PRAYER)
                : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle("حان الآن وقت صلاة " + name)
                .setContentText(name + " — " + time)
                .setContentIntent(contentIntent(c))
                .setAutoCancel(true)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_HIGH);
            b.setDefaults(Notification.DEFAULT_SOUND | Notification.DEFAULT_VIBRATE);
        }
        nm.notify(name.hashCode(), b.build());
    }

    public static void showSalawat(Context c) {
        ensureChannels(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CH_SALAWAT)
                : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle("صلِّ على النبي ﷺ")
                .setContentText("اللهم صلِّ وسلم على نبينا محمد")
                .setContentIntent(contentIntent(c))
                .setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_DEFAULT);
        nm.notify(7711, b.build());
    }

    private static PendingIntent alarmIntent(Context c, Class<?> receiver, int code, String action, String name) {
        Intent i = new Intent(c, receiver);
        i.setAction(action);
        if (name != null) i.putExtra("name", name);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, code, i, flags);
    }

    private static void setAlarm(Context c, long triggerAt, PendingIntent pi) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
        } catch (SecurityException e) {
            try { am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi); } catch (Exception ignored) { }
        }
    }

    public static void cancelAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int day = 0; day < 3; day++) {
            for (int i = 0; i < PrayerCalculator.NAMES.length; i++) {
                PendingIntent pi = alarmIntent(c, PrayerReceiver.class, 100 * day + i,
                        "noor.PRAYER." + i + "." + day, PrayerCalculator.NAMES[i]);
                am.cancel(pi);
            }
        }
        PendingIntent sal = alarmIntent(c, SalawatReceiver.class, 5500, "noor.SALAWAT", null);
        am.cancel(sal);
    }

    /** Schedules today's and tomorrow's prayer notifications for enabled prayers. */
    public static void scheduleAll(Context c) {
        Prefs prefs = App.I != null ? App.I.prefs : new Prefs(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        cancelAll(c);
        if (!prefs.prayerNotif()) return;

        String tzId = prefs.cityTz();
        TimeZone tz = TimeZone.getTimeZone(tzId);
        long now = System.currentTimeMillis();
        for (int day = 0; day < 2; day++) {
            Calendar base = Calendar.getInstance(tz);
            base.add(Calendar.DAY_OF_YEAR, day);
            double[] times = PrayerCalculator.computeFor(base, prefs.cityLat(), prefs.cityLon(), tzId, prefs.method());
            for (int i = 0; i < PrayerCalculator.NAMES.length; i++) {
                if (i == 1) continue;
                if (!prefs.prayerOn(PrayerCalculator.KEYS[i])) continue;
                Calendar at = Calendar.getInstance(tz);
                at.set(base.get(Calendar.YEAR), base.get(Calendar.MONTH), base.get(Calendar.DAY_OF_MONTH), 0, 0, 0);
                at.set(Calendar.MILLISECOND, 0);
                long trigger = at.getTimeInMillis() + Math.round(times[i] * 3600000.0);
                if (trigger <= now + 3000) continue;
                PendingIntent pi = alarmIntent(c, PrayerReceiver.class, 100 * day + i,
                        "noor.PRAYER." + i + "." + day, PrayerCalculator.NAMES[i]);
                setAlarm(c, trigger, pi);
            }
        }
        scheduleSalawat(c);
    }

    public static void scheduleSalawat(Context c) {
        Prefs prefs = App.I != null ? App.I.prefs : new Prefs(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = alarmIntent(c, SalawatReceiver.class, 5500, "noor.SALAWAT", null);
        am.cancel(pi);
        if (!prefs.salawatNotif()) return;

        int perDay = Math.max(1, Math.min(12, prefs.salawatPerDay()));
        TimeZone tz = TimeZone.getTimeZone(prefs.cityTz());
        Calendar now = Calendar.getInstance(tz);
        int hour = now.get(Calendar.HOUR_OF_DAY);
        if (hour < 8) {
            now.set(Calendar.HOUR_OF_DAY, 8);
            now.set(Calendar.MINUTE, 0);
        } else if (hour >= 22) {
            now.add(Calendar.DAY_OF_YEAR, 1);
            now.set(Calendar.HOUR_OF_DAY, 8);
            now.set(Calendar.MINUTE, 0);
        }
        long span = (14L * 3600L * 1000L) / perDay;
        long offset = (long) (new Random().nextDouble() * span * 0.85) + 60000L;
        long trigger = now.getTimeInMillis() + offset;
        setAlarm(c, trigger, pi);
    }
}
