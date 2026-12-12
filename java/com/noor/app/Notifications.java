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
import android.view.View;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

public class Notifications {

    /** Legacy channel ids kept for reference; live ids are built from the user's sound choice. */
    public static final String CH_PRAYER = "prayer_times";
    public static final String CH_SALAWAT = "salawat_reminders";
    public static final String CH_FASTING = "fasting_reminders";

    public static final String[] ADHAN_MODES = {"أذان كامل", "تنبيه قصير", "صامت"};

    /** Muezzin recordings bundled in res/raw. One entry per recording. */
    private static final int[] ADHAN_FULL = {R.raw.adhan_full};
    public static final String[] MUEZZINS = {"أذان — تسجيل مرخّص (CC0)"};

    /** Hours window for the dhikr reminder when "quiet hours" is on. */
    private static final int QUIET_START = 8;
    private static final int QUIET_END = 22;

    private static Prefs prefsOf(Context c) {
        return App.I != null ? App.I.prefs : new Prefs(c);
    }

    public static String prayerChannelId(Prefs p) {
        int mode = p.adhanMode();
        if (mode == 2) return "prayer_v3_silent";
        return "prayer_v3_" + mode + "_" + p.adhanReciter();
    }

    /** Silent channel the foreground adhan service posts its notification on. */
    public static String adhanServiceChannelId(Prefs p) {
        return "adhan_play_v1_" + p.adhanReciter();
    }

    public static String salawatChannelId(Prefs p) {
        return "salawat_v3_" + (p.salawatVoice() ? "voice" : "tone");
    }

    private static Uri rawUri(Context c, int res) {
        return Uri.parse("android.resource://" + c.getPackageName() + "/" + res);
    }

    /** Sound for the prayer channel: null means silent. */
    public static Uri prayerSound(Context c, Prefs p) {
        int mode = p.adhanMode();
        if (mode == 2) return null;
        if (mode == 1) return rawUri(c, R.raw.adhan_short);
        int r = p.adhanReciter();
        if (r < 0 || r >= ADHAN_FULL.length) r = 0;
        return rawUri(c, ADHAN_FULL[r]);
    }

    public static Uri salawatSound(Context c, Prefs p) {
        if (p.salawatVoice()) return rawUri(c, R.raw.salawat_voice);
        Uri fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        return fallback;
    }

    private static AudioAttributes alarmAttrs() {
        return new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    }

    private static AudioAttributes notifAttrs() {
        return new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    }

    /**
     * Creates the channels the current settings need and drops the stale ones.
     * A channel's sound cannot be changed after creation, so the channel id carries the
     * chosen sound; switching the sound creates a fresh channel with the new sound.
     */
    /** One notification per published version; tapping it opens the update screen. */
    public static void showUpdate(Context c, String versionName, int versionCode) {
        try {
            ensureChannels(c);
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Intent i = new Intent(c, MainActivity.class);
            i.putExtra("screen", "update");
            i.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(c, 4301, i, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(c, "noor_updates") : new Notification.Builder(c);
            b.setSmallIcon(R.drawable.ic_crescent_logo)
                    .setContentTitle("فيه تحديث جديد لنور")
                    .setContentText("الإصدار " + versionName + " متاح — دوس للتنزيل")
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true);
            nm.notify(4301, b.build());
        } catch (Throwable ignored) { }
    }

    public static void ensureChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Prefs p = prefsOf(c);

        boolean dnd = false;
        try { dnd = nm.isNotificationPolicyAccessGranted(); } catch (Throwable ignored) { }

        String pid = prayerChannelId(p);
        Uri ps = prayerSound(c, p);
        NotificationChannel prayer = new NotificationChannel(pid, "أوقات الصلاة", NotificationManager.IMPORTANCE_HIGH);
        prayer.setDescription("إشعار عند دخول وقت كل صلاة مع صوت الأذان");
        if (ps == null) {
            prayer.setSound(null, null);
        } else {
            prayer.setSound(ps, alarmAttrs());
        }
        prayer.enableVibration(true);
        try { prayer.setBypassDnd(dnd); } catch (Throwable ignored) { }
        nm.createNotificationChannel(prayer);

        NotificationChannel play = new NotificationChannel(adhanServiceChannelId(p), "الأذان (تشغيل)", NotificationManager.IMPORTANCE_DEFAULT);
        play.setDescription("إشعار الأذان أثناء تشغيله");
        play.setSound(null, null);
        play.enableVibration(false);
        nm.createNotificationChannel(play);

        String sid = salawatChannelId(p);
        NotificationChannel salawat = new NotificationChannel(sid, "تذكير الصلاة على النبي", NotificationManager.IMPORTANCE_DEFAULT);
        salawat.setDescription("تذكير بالصلاة على النبي وذكر الله خلال اليوم");
        salawat.setSound(salawatSound(c, p), notifAttrs());
        nm.createNotificationChannel(salawat);

        NotificationChannel upd = new NotificationChannel("noor_updates", "تحديثات التطبيق", NotificationManager.IMPORTANCE_DEFAULT);
        upd.setDescription("إشعار لما ينزل إصدار جديد من نور");
        nm.createNotificationChannel(upd);
        NotificationChannel fasting = new NotificationChannel(CH_FASTING, "تذكير الصيام", NotificationManager.IMPORTANCE_DEFAULT);
        fasting.setDescription("إشعار بالليل لو بكره يوم صيام");
        fasting.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), notifAttrs());
        nm.createNotificationChannel(fasting);

        List<NotificationChannel> all = nm.getNotificationChannels();
        for (NotificationChannel ch : all) {
            String id = ch.getId();
            boolean stale = (id.startsWith("prayer") && !id.equals(pid))
                    || (id.startsWith("salawat") && !id.equals(sid))
                    || (id.startsWith("adhan_play") && !id.equals(adhanServiceChannelId(p)));
            if (stale) {
                try { nm.deleteNotificationChannel(id); } catch (Exception ignored) { }
            }
        }
    }

    private static PendingIntent contentIntent(Context c) {
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, 9001, i, flags);
    }

    /** Opens the app on the prayer times screen (used by the adhan notification). */
    private static PendingIntent prayerTimesIntent(Context c) {
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra("screen", "prayer_times");
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, 9002, i, flags);
    }

    public static void showPrayer(Context c, String name, String time, String city) {
        ensureChannels(c);
        Prefs p = prefsOf(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, prayerChannelId(p))
                : new Notification.Builder(c);
        String title = "موعد أذان " + name;
        String sub = line(time, city);
        b.setSmallIcon(R.drawable.ic_stat_noor)
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentTitle(title)
                .setContentText(sub)
                .setContentIntent(prayerTimesIntent(c))
                .setAutoCancel(true)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setColor(0xFFC9A227);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_HIGH);
            Uri s = prayerSound(c, p);
            if (s != null) b.setSound(s);
            b.setDefaults(Notification.DEFAULT_VIBRATE);
        }
        // Silent mode has nothing to stop, so the card keeps the same look without the button.
        if (Build.VERSION.SDK_INT >= 24) {
            b.setStyle(new Notification.DecoratedCustomViewStyle())
                    .setCustomContentView(adhanViews(c, R.layout.notif_adhan_compact, title, sub, null))
                    .setCustomBigContentView(adhanViews(c, R.layout.notif_adhan, title, sub, null));
        }
        nm.notify(name.hashCode(), b.build());
    }

    /** "٤:٥٦ م · الجيزة" — the time this alarm was computed for and the city it belongs to. */
    private static String line(String time, String city) {
        String place = city == null ? "" : city;
        if (time == null || time.length() == 0) return place;
        return time + " · " + place;
    }

    /** One of the two adhan card layouts; a null stop intent hides the button. */
    private static RemoteViews adhanViews(Context c, int layout, String title, String sub, PendingIntent stop) {
        RemoteViews v = new RemoteViews(c.getPackageName(), layout);
        v.setTextViewText(R.id.n_title, title);
        v.setTextViewText(R.id.n_sub, sub);
        if (stop != null) {
            v.setTextViewText(R.id.n_stop, "إيقاف الأذان");
            v.setOnClickPendingIntent(R.id.n_stop, stop);
        } else {
            v.setViewVisibility(R.id.n_stop, View.GONE);
        }
        return v;
    }

    /** Notification shown while the adhan plays (silent channel: the sound comes from the service). */
    public static Notification buildAdhanNotification(Context c, String name, String time, String city) {
        ensureChannels(c);
        Prefs p = prefsOf(c);
        String title = "موعد أذان " + name;
        String sub = line(time, city);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, adhanServiceChannelId(p))
                : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat_noor)
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentTitle(title)
                .setContentText(sub)
                .setContentIntent(prayerTimesIntent(c))
                .setOngoing(true)
                .setShowWhen(false)
                .setColor(0xFFC9A227)
                .setVisibility(Notification.VISIBILITY_PUBLIC);

        Intent stop = new Intent(c, AdhanService.class);
        stop.setAction(AdhanService.ACTION_STOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent stopPi = PendingIntent.getService(c, 8802, stop, flags);

        if (Build.VERSION.SDK_INT >= 24) {
            b.setStyle(new Notification.DecoratedCustomViewStyle())
                    .setCustomContentView(adhanViews(c, R.layout.notif_adhan_compact, title, sub, stopPi))
                    .setCustomBigContentView(adhanViews(c, R.layout.notif_adhan, title, sub, stopPi));
        } else {
            b.addAction(new Notification.Action.Builder(null, "إيقاف الأذان", stopPi).build());
        }
        return b.build();
    }

    public static void showSalawat(Context c) {
        ensureChannels(c);
        Prefs p = prefsOf(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, salawatChannelId(p))
                : new Notification.Builder(c);
        String text = p.salawatText();
        b.setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle("تذكير")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(contentIntent(c))
                .setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_DEFAULT);
            b.setSound(salawatSound(c, p));
        }
        nm.notify(7711, b.build());
    }

    public static void showFasting(Context c, String text) {
        ensureChannels(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CH_FASTING)
                : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle("تذكير صيام")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(contentIntent(c))
                .setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_DEFAULT);
            b.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
        }
        nm.notify(7722, b.build());
    }

    /**
     * A prayer alarm carries the city, the method and the moment it was computed for, so the
     * receiver can tell a still-valid schedule from one made before the user changed either.
     */
    private static PendingIntent prayerAlarmIntent(Context c, int code, String action, int idx,
                                                   Prefs prefs, long at) {
        Intent i = new Intent(c, PrayerReceiver.class);
        i.setAction(action);
        i.putExtra("name", PrayerCalculator.NAMES[idx]);
        i.putExtra("idx", idx);
        i.putExtra("city", prefs.cityName());
        i.putExtra("method", prefs.method());
        i.putExtra("at", at);
        i.putExtra("lat", prefs.cityLat());
        i.putExtra("lon", prefs.cityLon());
        i.putExtra("tz", prefs.cityTz());
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, code, i, flags);
    }

    private static PendingIntent alarmIntent(Context c, Class<?> receiver, int code, String action, String name) {
        Intent i = new Intent(c, receiver);
        i.setAction(action);
        if (name != null) i.putExtra("name", name);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, code, i, flags);
    }

    /**
     * Schedules an alarm that survives Doze and app kill.
     * Prayer times use setAlarmClock (most reliable, shows the next alarm in the status bar);
     * everything else falls back to exact-and-allow-while-idle.
     */
    private static void setAlarm(Context c, long triggerAt, PendingIntent pi, boolean alarmClock) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        if (alarmClock) {
            try {
                Intent show = new Intent(c, MainActivity.class);
                show.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
                PendingIntent showPi = PendingIntent.getActivity(c, 9100, show, flags);
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(triggerAt, showPi), pi);
                return;
            } catch (Exception ignored) { }
        }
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

    private static void setAlarm(Context c, long triggerAt, PendingIntent pi) {
        setAlarm(c, triggerAt, pi, false);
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
        PendingIntent fast = alarmIntent(c, FastingReceiver.class, 6600, "noor.FASTING", null);
        am.cancel(fast);
    }

    /** Schedules today's and tomorrow's prayer notifications for enabled prayers. */
    public static void scheduleAll(Context c) {
        Prefs prefs = prefsOf(c);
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
                PendingIntent pi = prayerAlarmIntent(c, 100 * day + i,
                        "noor.PRAYER." + i + "." + day, i, prefs, trigger);
                setAlarm(c, trigger, pi, true);
            }
        }
        scheduleSalawat(c);
        scheduleFasting(c);
    }

    /** One alarm a day at 20:00 that checks whether tomorrow is a fasting day. */
    public static void scheduleFasting(Context c) {
        Prefs prefs = prefsOf(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = alarmIntent(c, FastingReceiver.class, 6600, "noor.FASTING", null);
        am.cancel(pi);
        if (!prefs.fastingNotif()) return;
        TimeZone tz = TimeZone.getTimeZone(prefs.cityTz());
        Calendar next = Calendar.getInstance(tz);
        next.set(Calendar.HOUR_OF_DAY, 20);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis() + 60000L) next.add(Calendar.DAY_OF_YEAR, 1);
        setAlarm(c, next.getTimeInMillis(), pi);
    }

    /** Repeats the dhikr reminder every N hours, skipping quiet hours unless the user wants all day. */
    public static void scheduleSalawat(Context c) {
        Prefs prefs = prefsOf(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = alarmIntent(c, SalawatReceiver.class, 5500, "noor.SALAWAT", null);
        am.cancel(pi);
        if (!prefs.salawatNotif()) return;

        int every = prefs.salawatEvery();
        if (every < 1) every = 1;
        if (every > 12) every = 12;
        TimeZone tz = TimeZone.getTimeZone(prefs.cityTz());
        Calendar next = Calendar.getInstance(tz);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        next.add(Calendar.HOUR_OF_DAY, every);
        if (!prefs.salawatAllDay()) {
            int h = next.get(Calendar.HOUR_OF_DAY);
            if (h < QUIET_START) {
                next.set(Calendar.HOUR_OF_DAY, QUIET_START);
                next.set(Calendar.MINUTE, 0);
            } else if (h >= QUIET_END) {
                next.add(Calendar.DAY_OF_YEAR, 1);
                next.set(Calendar.HOUR_OF_DAY, QUIET_START);
                next.set(Calendar.MINUTE, 0);
            }
        }
        long trigger = next.getTimeInMillis();
        if (trigger <= System.currentTimeMillis() + 60000L) {
            trigger = System.currentTimeMillis() + (long) every * 3600000L;
        }
        setAlarm(c, trigger, pi);
    }
}
