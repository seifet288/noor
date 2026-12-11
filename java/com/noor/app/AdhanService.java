package com.noor.app;

import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;

/**
 * Plays the adhan on the ALARM stream, so it sounds in silent mode and in Do Not Disturb
 * the way a real alarm does, and it plays the whole recording instead of a notification beep.
 */
public class AdhanService extends Service {

    public static final String ACTION_STOP = "noor.ADHAN_STOP";
    private static final int NOTIF_ID = 8801;

    private MediaPlayer mp;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String name = intent != null ? intent.getStringExtra("name") : null;
        String time = intent != null ? intent.getStringExtra("time") : "";
        int res = intent != null ? intent.getIntExtra("res", R.raw.adhan_full) : R.raw.adhan_full;
        if (name == null) name = "الصلاة";

        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, Notifications.buildAdhanNotification(this, name, time),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(NOTIF_ID, Notifications.buildAdhanNotification(this, name, time));
            }
        } catch (Throwable t) {
            // no foreground start: fall back to the notification sound so the prayer is never silent
            Notifications.showPrayer(this, name, time);
            stopSelf();
            return START_NOT_STICKY;
        }
        play(res);
        return START_NOT_STICKY;
    }

    private void play(int res) {
        stopPlayer();
        AssetFileDescriptor afd = null;
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            afd = getResources().openRawResourceFd(res);
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer p) {
                    try { p.start(); } catch (Throwable ignored) { }
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer p) { stopSelf(); }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer p, int what, int extra) {
                    stopSelf();
                    return true;
                }
            });
            mp.prepareAsync();
        } catch (Throwable t) {
            Notifications.showPrayer(this, "الصلاة", "");
            stopSelf();
        } finally {
            if (afd != null) try { afd.close(); } catch (Throwable ignored) { }
        }
    }

    private void stopPlayer() {
        if (mp != null) {
            try { mp.reset(); mp.release(); } catch (Throwable ignored) { }
            mp = null;
        }
    }

    @Override public void onDestroy() {
        stopPlayer();
        try { stopForeground(true); } catch (Throwable ignored) { }
        super.onDestroy();
    }
}
