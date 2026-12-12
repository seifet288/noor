package com.noor.app;

import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

public class QuranAudio {

    public static final String[] RECITERS = {
            "عبد الباسط عبد الصمد (مرتل)",
            "محمود خليل الحصري",
            "مشاري راشد العفاسي",
            "محمد صديق المنشاوي (مرتل)",
            "ماهر المعيقلي",
            "محمد أيوب",
            "علي الحذيفي",
            "ناصر القطامي",
            "ياسر سلامة",
            "صلاح بو خاطر",
            "علي حجاج السويسي",
            "أحمد بن علي العجمي"
    };

    public static final String[] DIRS = {
            "Abdul_Basit_Murattal_192kbps",
            "Husary_128kbps",
            "Alafasy_128kbps",
            "Minshawy_Murattal_128kbps",
            "MaherAlMuaiqly128kbps",
            "Muhammad_Ayyoub_128kbps",
            "Hudhaify_128kbps",
            "Nasser_Alqatami_128kbps",
            "Yaser_Salamah_128kbps",
            "Salaah_AbdulRahman_Bukhatir_128kbps",
            "Ali_Hajjaj_AlSuesy_128kbps",
            "ahmed_ibn_ali_al_ajamy_128kbps"
    };

    public static final float[] SPEEDS = {0.75f, 1f, 1.25f, 1.5f};
    public static final String[] SPEED_LABELS = {"0.75×", "1×", "1.25×", "1.5×"};

    public interface Listener {
        void onAyahChanged(int surah, int ayah);
        void onPlayingChanged(boolean playing);
        void onAudioError(String message);
    }

    private MediaPlayer mp;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Listener listener;
    private int surah = 1, ayah = 1;
    private int reciterIdx = 2;
    private int speedIdx = 1;
    private boolean playing;

    public void setListener(Listener l) { listener = l; }
    public void setReciter(int idx) { reciterIdx = idx; }
    public int reciter() { return reciterIdx; }
    public int speedIdx() { return speedIdx; }
    public void setSpeedIdx(int idx) { speedIdx = Math.max(0, Math.min(SPEEDS.length - 1, idx)); applySpeed(); }
    public int surah() { return surah; }
    public int ayah() { return ayah; }
    public boolean isPlaying() { return playing; }

    public static String url(int surah, int ayah, int reciterIdx) {
        String dir = DIRS[Math.max(0, Math.min(DIRS.length - 1, reciterIdx))];
        String s = surah < 10 ? "00" + surah : (surah < 100 ? "0" + surah : "" + surah);
        String a = ayah < 10 ? "00" + ayah : (ayah < 100 ? "0" + ayah : "" + ayah);
        return "https://everyayah.com/data/" + dir + "/" + s + a + ".mp3";
    }

    public void play(int surah, int ayah) {
        this.surah = surah;
        this.ayah = ayah;
        start();
    }

    private void start() {
        stopInternal(false);
        try {
            mp = new MediaPlayer();
            mp.setDataSource(url(surah, ayah, reciterIdx));
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer player) {
                    applySpeed();
                    player.start();
                    playing = true;
                    if (listener != null) {
                        listener.onPlayingChanged(true);
                        listener.onAyahChanged(surah, ayah);
                    }
                    syncNotification();
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer player) {
                    int count = App.I.quran.surah(surah).ayahCount;
                    if (ayah < count) {
                        ayah++;
                        start();
                    } else {
                        playing = false;
                        if (listener != null) listener.onPlayingChanged(false);
                        try { QuranService.hide(App.I); } catch (Exception ignored) { }
                    }
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer player, int what, int extra) {
                    playing = false;
                    if (listener != null) {
                        listener.onPlayingChanged(false);
                        listener.onAudioError("تعذّر تشغيل التلاوة. تأكد من اتصال الإنترنت وحاول مرة أخرى.");
                    }
                    return true;
                }
            });
            mp.prepareAsync();
            playing = true;
            if (listener != null) listener.onPlayingChanged(true);
        } catch (Exception e) {
            playing = false;
            if (listener != null) {
                listener.onPlayingChanged(false);
                listener.onAudioError("تعذّر تشغيل التلاوة. تأكد من اتصال الإنترنت وحاول مرة أخرى.");
            }
        }
    }

    private void applySpeed() {
        if (mp == null) return;
        try {
            android.media.PlaybackParams p = mp.getPlaybackParams();
            p.setSpeed(SPEEDS[speedIdx]);
            mp.setPlaybackParams(p);
        } catch (Exception ignored) {
        }
    }

    public void pause() {
        if (mp != null && playing) {
            try { mp.pause(); } catch (Exception ignored) { }
            playing = false;
            if (listener != null) listener.onPlayingChanged(false);
            syncNotification();
        }
    }

    public void resume() {
        if (mp != null) {
            try { mp.start(); playing = true; if (listener != null) listener.onPlayingChanged(true); syncNotification(); return; } catch (Exception ignored) { }
        }
        start();
    }

    public void nextAyah() {
        int count = App.I.quran.surah(surah).ayahCount;
        if (ayah < count) { ayah++; start(); }
    }

    public void prevAyah() {
        if (ayah > 1) { ayah--; start(); } else if (surah > 1) { surah--; ayah = 1; start(); }
    }

    private void syncNotification() {
        // A paused recitation keeps its notification, like any music player: it only goes
        // away when the user closes it or the surah ends.
        try {
            if (surah > 0 && ayah > 0) QuranService.show(App.I);
            else QuranService.hide(App.I);
        } catch (Exception ignored) { }
    }

    public void toggle() {
        if (playing) pause(); else resume();
    }

    public void stop() {
        stopInternal(true);
    }

    private void stopInternal(boolean notify) {
        playing = false;
        if (mp != null) {
            try { mp.reset(); mp.release(); } catch (Exception ignored) { }
            mp = null;
        }
        if (notify && listener != null) listener.onPlayingChanged(false);
        if (notify) { try { QuranService.hide(App.I); } catch (Exception ignored) { } }
    }

    public void release() {
        stopInternal(false);
        h.removeCallbacksAndMessages(null);
        listener = null;
    }
}
