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
import android.widget.RemoteViews;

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

    /** What the last posted notification showed, so an icon change can be faded in. */
    private Boolean lastPlayingShown;

    /** One tick a second while it plays, so the elapsed time and the bar keep moving. */
    private final android.os.Handler tick = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() { refresh(); }
    };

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
        String meta = "الآية " + ay + " من " + count;

        int durMs = a.duration();
        int posMs = a.position();
        int total = a.totalMs();
        int elapsed = a.elapsedMs();
        // The whole surah is only shown once every ayah's length is known; until then the
        // numbers stay --:-- and the bar follows the ayah that is actually playing.
        boolean wholeSurah = total > 0 && elapsed >= 0;
        String elapsedTxt = wholeSurah ? QuranAudio.clock(elapsed) : "--:--";
        String totalTxt = wholeSurah ? QuranAudio.clock(total) : "--:--";
        int barMax = wholeSurah ? total : Math.max(1, durMs);
        int barProgress = wholeSurah ? Math.min(elapsed, total) : Math.min(posMs, barMax);

        session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, surahName)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, reciter)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, meta)
                .putLong(MediaMetadata.METADATA_KEY_TRACK_NUMBER, ay)
                .putLong(MediaMetadata.METADATA_KEY_NUM_TRACKS, count)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, durMs)
                .build());

        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                        | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT
                        | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_STOP)
                .setState(a.isPlaying() ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                        posMs, a.isPlaying() ? 1f : 0f, android.os.SystemClock.elapsedRealtime())
                .build());

        // The system draws this card in its own process, so a keyframe animation is not possible
        // inside it; a play/pause change is faded in with a second post 110ms later instead.
        boolean iconChanged = lastPlayingShown != null && lastPlayingShown != a.isPlaying();
        lastPlayingShown = a.isPlaying();

        Notification n = buildNotification(surahName, reciter, meta, elapsedTxt, totalTxt,
                barMax, barProgress, a.isPlaying(), iconChanged ? 0f : 1f);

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

        tick.removeCallbacks(ticker);
        if (a.isPlaying()) tick.postDelayed(ticker, 1000L);
        if (iconChanged) tick.postDelayed(new Runnable() {
            @Override public void run() { refresh(); }
        }, 110L);
    }

    /**
     * The player card: cover, surah, reciter, ayah, the elapsed/total pair beside the progress
     * bar, and three round controls. Custom views because the system's media layout has no
     * place for the two time labels.
     */
    private Notification buildNotification(String title, String sub, String meta,
                                           String elapsedTxt, String totalTxt,
                                           int barMax, int barProgress, boolean playing,
                                           float iconAlpha) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_crescent_logo)
                .setContentTitle(title)
                .setContentText(sub)
                .setSubText(meta)
                .setContentIntent(openIntent())
                .setDeleteIntent(action(ACTION_HIDE))
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true)
                .setOngoing(playing)
                .setShowWhen(false)
                .setColor(0xFFC9A227);

        RemoteViews big = new RemoteViews(getPackageName(), R.layout.notif_player);
        big.setTextViewText(R.id.p_title, title);
        big.setTextViewText(R.id.p_sub, sub);
        big.setTextViewText(R.id.p_meta, meta);
        big.setTextViewText(R.id.p_elapsed, elapsedTxt);
        big.setTextViewText(R.id.p_total, totalTxt);
        big.setProgressBar(R.id.p_bar, Math.max(1, barMax), Math.max(0, Math.min(barProgress, barMax)), false);
        big.setImageViewResource(R.id.p_toggle_icon, playing ? R.drawable.ic_np_pause : R.drawable.ic_np_play);
        big.setFloat(R.id.p_toggle_icon, "setAlpha", iconAlpha);
        big.setOnClickPendingIntent(R.id.p_prev, action(ACTION_PREV));
        big.setOnClickPendingIntent(R.id.p_toggle, action(ACTION_TOGGLE));
        big.setOnClickPendingIntent(R.id.p_next, action(ACTION_NEXT));

        RemoteViews small = new RemoteViews(getPackageName(), R.layout.notif_player_compact);
        small.setTextViewText(R.id.c_title, title);
        small.setTextViewText(R.id.c_sub, elapsedTxt + " / " + totalTxt + " · " + meta);
        small.setImageViewResource(R.id.c_toggle_icon, playing ? R.drawable.ic_np_pause : R.drawable.ic_np_play);
        small.setFloat(R.id.c_toggle_icon, "setAlpha", iconAlpha);
        small.setOnClickPendingIntent(R.id.c_toggle, action(ACTION_TOGGLE));

        b.setCustomContentView(small);
        b.setCustomBigContentView(big);
        return b.build();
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
        tick.removeCallbacks(ticker);
        try { stopForeground(true); } catch (Exception ignored) { }
        foreground = false;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(NOTIF_ID);
        stopSelf();
    }

    @Override public void onDestroy() {
        tick.removeCallbacks(ticker);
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
