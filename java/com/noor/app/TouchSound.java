package com.noor.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

/** Short soft click played on taps across the app. Muted while recitation or reels audio plays. */
public class TouchSound {

    private static SoundPool pool;
    private static int soundId = 0;
    private static boolean loaded = false;
    public static boolean reelsPlaying = false;

    public static void init(Context c) {
        if (pool != null) return;
        try {
            SoundPool.Builder b = new SoundPool.Builder();
            b.setMaxStreams(4);
            b.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            pool = b.build();
            pool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
                @Override public void onLoadComplete(SoundPool sp, int id, int status) {
                    loaded = status == 0;
                }
            });
            soundId = pool.load(c, R.raw.touch_click, 1);
        } catch (Throwable ignored) {
            pool = null;
        }
    }

    public static void play() {
        try {
            if (pool == null || !loaded || soundId == 0) return;
            if (reelsPlaying) return;
            if (App.I == null || App.I.prefs == null || !App.I.prefs.touchSound()) return;
            // recitation has its own sound, so the tap click stays quiet while it plays
            if (App.I.audio != null && App.I.audio.isPlaying()) return;
            pool.play(soundId, 0.4f, 0.4f, 1, 0, 1f);
        } catch (Throwable ignored) {
        }
    }
}
