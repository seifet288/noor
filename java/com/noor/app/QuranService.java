package com.noor.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.content.Context;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;

/**
 * Foreground media service for the Quran recitation: a MediaSession plus a MediaStyle
 * notification, so playback shows up on the lock screen, in the shade and in the media
 * controls with play/pause, previous and next.
 */
public class QuranService extends Service {

    public static final String ACTION_SHOW = "com.noor.app.QURAN_SHOW";
    public static final String ACTION_HIDE = "com.noor.app.QURAN_HIDE";
    public static final String ACTION_TOGGLE = "com.noor.app.QURAN_TOGGLE";
    public static final String ACTION_NEXT = "com.noor.app.QURAN_NEXT";
    public static final String ACTION_PREV = "com.noor.app.QURAN_PREV";
    public static final String ACTION_STOP = "com.noor.app.QURAN_STOP";

    private static final String CHANNEL = "quran_playback";
    private static final int NOTIF_ID = 4203;

    private static QuranService instance;

    private MediaSession session;
    private boolean foreground;

    public static boolean alive() { return instance != null; }

    /** Shows or refreshes the media notification for the current ayah. */
    public static void show(Context c) {
        Intent i = new Intent(c, QuranService.class).setAction(ACTION_SHOW);
        try { c.startForegroundService(i); } catch (Exception ignored) { }
    }

    /** Removes the notification and stops the service. */
    public static void hide(Context c) {
        try { c.stopService(new Intent(c, QuranService.class)); } catch (Exception ignored) { }
    }

    @Override public void onCreate() {
        super.onCreate();
        instance = this;
        channel();
        session = new MediaSession(this, "NOOR-Quran");
        session.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { App.I.audio.resume(); refresh(); }
            @Override public void onPause() { App.I.audio.pause(); refresh(); }
            @Override public void onSkipToNext() { App.I.audio.nextAyah(); refresh(); }
            @Override public void onSkipToPrevious() { App.I.audio.prevAyah(); refresh(); }
            @Override public void onStop() { App.I.audio.stop(); teardown(); }
        });
        session.setActive(true);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_HIDE.equals(action) || ACTION_STOP.equals(action)) {
            if (ACTION_STOP.equals(action)) App.I.audio.stop();
            teardown();
            return START_NOT_STICKY;
        }
        if (ACTION_TOGGLE.equals(action)) {
            App.I.audio.toggle();
        } else if (ACTION_NEXT.equals(action)) {
            App.I.audio.nextAyah();
        } else if (ACTION_PREV.equals(action)) {
            App.I.audio.prevAyah();
        }
        if (!App.I.audio.isPlaying() && App.I.audio.surah() <= 0) {
            teardown();
            return START_NOT_STICKY;
        }
        refresh();
        return START_STICKY;
    }

    /** Rebuilds metadata, playback state and the notification from the player's current state. */
    public void refresh() {
        try { refreshInner(); } catch (Throwable ignored) { }
    }

    private void refreshInner() {
        if (session == null) return;
        QuranAudio a = App.I.audio;
        if (!a.isPlaying() && a.ayah() <= 0) { teardown(); return; }
        int s = a.surah(), ay = Math.max(1, a.ayah());
        int count = Math.max(1, App.I.quran.surah(s).ayahCount);
        String surahName = "سورة " + App.I.quran.surah(s).name;
        String reciter = QuranAudio.RECITERS[Math.max(0, Math.min(QuranAudio.RECITERS.length - 1, a.reciter()))];

        session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, surahName)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, reciter)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "الآية " + ay + " من " + count)
                .putLong(MediaMetadata.METADATA_KEY_TRACK_NUMBER, ay)
                .putLong(MediaMetadata.METADATA_KEY_NUM_TRACKS, count)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, count)
                .build());

        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                        | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT
                        | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_STOP)
                .setState(a.isPlaying() ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                        Math.max(0, ay - 1), a.isPlaying() ? 1f : 0f)
                .build());

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_crescent_logo)
                .setContentTitle(surahName)
                .setContentText(reciter)
                .setSubText("الآية " + ay + " من " + count)
                .setContentIntent(openIntent())
                .setDeleteIntent(action(ACTION_HIDE))
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true)
                .setOngoing(a.isPlaying())
                .setColor(0xFFC9A227)
                .setColorized(false)
                .setLargeIcon(art())
                .setProgress(count, Math.max(0, ay - 1), false)
                .addAction(R.drawable.ic_med_prev, "السابقة", action(ACTION_PREV))
                .addAction(a.isPlaying() ? R.drawable.ic_med_pause : R.drawable.ic_med_play,
                        a.isPlaying() ? "إيقاف مؤقت" : "تشغيل", action(ACTION_TOGGLE))
                .addAction(R.drawable.ic_med_next, "التالية", action(ACTION_NEXT))
                .setStyle(new Notification.MediaStyle()
                        .setMediaSession(session.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2));

        Notification n = b.build();
        if (a.isPlaying()) {
            startForeground(NOTIF_ID, n);
            foreground = true;
        } else if (foreground) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTIF_ID, n);
        } else {
            startForeground(NOTIF_ID, n);
            foreground = true;
        }
    }

    private Bitmap artCache;

    /** 256dp+ artwork for the media notification, decoded once. */
    private Bitmap art() {
        if (artCache == null) {
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inScaled = false;
                artCache = BitmapFactory.decodeResource(getResources(), R.drawable.notif_art, o);
            } catch (Throwable ignored) { }
        }
        return artCache;
    }

    private void teardown() {
        try { stopForeground(true); } catch (Exception ignored) { }
        foreground = false;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(NOTIF_ID);
        stopSelf();
    }

    @Override public void onDestroy() {
        try { stopForeground(true); } catch (Exception ignored) { }
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIF_ID);
        } catch (Exception ignored) { }
        if (session != null) {
            session.setActive(false);
            session.release();
            session = null;
        }
        instance = null;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    private void channel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "مشغل التلاوة", NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("تشغيل التلاوة وأزرارها");
        ch.setShowBadge(false);
        ch.setSound(null, null);
        nm.createNotificationChannel(ch);
    }

    private PendingIntent openIntent() {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra("tab", 1);
        i.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(this, 1, i, flags);
    }

    private PendingIntent action(String a) {
        Intent i = new Intent(this, QuranService.class).setAction(a);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getService(this, a.hashCode(), i, flags);
    }
}
