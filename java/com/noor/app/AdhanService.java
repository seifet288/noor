package com.noor.app;

import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Plays the adhan on the ALARM stream, so it sounds in silent mode and in Do Not Disturb
 * the way a real alarm does, and it plays the whole recording instead of a notification beep.
 */
public class AdhanService extends Service {

    public static final String ACTION_STOP = "noor.ADHAN_STOP";
    private static final int NOTIF_ID = 8801;

    /** One second of quiet between the "it is time for..." voice and the adhan itself. */
    private static final long GAP_MS = 1000L;

    private MediaPlayer mp;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int pendingAdhanRes = 0;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        // The adhan takes priority over a running recitation.
        try { if (App.I != null && App.I.audio != null && App.I.audio.isPlaying()) App.I.audio.pause(); } catch (Exception ignored) { }

        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String name = intent != null ? intent.getStringExtra("name") : null;
        String time = intent != null ? intent.getStringExtra("time") : "";
        String city = intent != null ? intent.getStringExtra("city") : null;
        if (city == null || city.length() == 0) city = new Prefs(this).cityName();
        int res = intent != null ? intent.getIntExtra("res", R.raw.adhan_full) : R.raw.adhan_full;
        if (name == null) name = "الصلاة";

        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, Notifications.buildAdhanNotification(this, name, time, city),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(NOTIF_ID, Notifications.buildAdhanNotification(this, name, time, city));
            }
        } catch (Throwable t) {
            // no foreground start: fall back to the notification sound so the prayer is never silent
            Notifications.showPrayer(this, name, time, city);
            stopSelf();
            return START_NOT_STICKY;
        }
        int idx = intent != null ? intent.getIntExtra("idx", -1) : -1;
        playSequence(idx, res);
        return START_NOT_STICKY;
    }

    /**
     * Optional spoken lead-in ("موعد أذان الفجر") followed by the adhan.
     * The clip is looked up per prayer: the file name saved in the settings first, then
     * assets/pre_adhan/pre_adhan_&lt;key&gt;.mp3. No clip means the adhan starts straight away.
     */
    private void playSequence(int idx, int adhanRes) {
        File clip = preAdhanClip(idx);
        if (clip == null) {
            playRes(adhanRes);
            return;
        }
        pendingAdhanRes = adhanRes;
        playFile(clip, true);
    }

    private File preAdhanClip(int idx) {
        if (idx < 0 || idx >= PrayerCalculator.KEYS.length) return null;
        String key = PrayerCalculator.KEYS[idx];
        String configured = App.I != null ? App.I.prefs.preAdhanName(idx) : "";
        String[] candidates;
        if (configured != null && configured.length() > 0) {
            candidates = new String[]{configured, "pre_adhan_" + key + ".mp3"};
        } else {
            candidates = new String[]{"pre_adhan_" + key + ".mp3"};
        }
        for (String name : candidates) {
            File f = copyAsset("pre_adhan/" + name);
            if (f != null) return f;
        }
        return null;
    }

    /** MediaPlayer needs a real file for compressed assets, so the clip is copied to the cache once. */
    private File copyAsset(String path) {
        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = getAssets().open(path);
            File dir = new File(getCacheDir(), "pre_adhan");
            if (!dir.exists() && !dir.mkdirs()) return null;
            File f = new File(dir, path.substring(path.lastIndexOf('/') + 1));
            out = new FileOutputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            out = null;
            in.close();
            in = null;
            return f;
        } catch (Throwable t) {
            return null;
        } finally {
            if (out != null) try { out.close(); } catch (Throwable ignored) { }
            if (in != null) try { in.close(); } catch (Throwable ignored) { }
        }
    }

    private void playFile(final File file, final boolean thenAdhan) {
        stopPlayer();
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            mp.setDataSource(file.getAbsolutePath());
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer p) {
                    try { p.start(); } catch (Throwable ignored) { }
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer p) {
                    if (thenAdhan && pendingAdhanRes != 0) {
                        handler.postDelayed(new Runnable() {
                            @Override public void run() { playRes(pendingAdhanRes); }
                        }, GAP_MS);
                    } else {
                        stopSelf();
                    }
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer p, int what, int extra) {
                    // a broken clip must never swallow the adhan
                    if (thenAdhan && pendingAdhanRes != 0) playRes(pendingAdhanRes);
                    else stopSelf();
                    return true;
                }
            });
            mp.prepareAsync();
        } catch (Throwable t) {
            if (thenAdhan && pendingAdhanRes != 0) playRes(pendingAdhanRes);
            else stopSelf();
        }
    }

    private void playRes(int res) {
        pendingAdhanRes = 0;
        playResource(res);
    }

    private void playResource(int res) {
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
            Notifications.showPrayer(this, "الصلاة", "", new Prefs(this).cityName());
            stopSelf();
        } finally {
            if (afd != null) try { afd.close(); } catch (Throwable ignored) { }
        }
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        stopPlayer();
        try { stopForeground(true); } catch (Throwable ignored) { }
        super.onDestroy();
    }

    private void stopPlayer() {
        if (mp != null) {
            try { mp.reset(); mp.release(); } catch (Throwable ignored) { }
            mp = null;
        }
    }

}
