package com.noor.app;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

/**
 * The recitation: one continuous file per surah, streamed, with the ayah boundaries coming
 * from the same file's timing table. The highlight, the notification and the seek bar all read
 * the single playhead, so they can never disagree.
 */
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
            "Muhammad_Ayoub_128kbps",
            "Hudhaify_128kbps",
            "Nasser_Alqatami_128kbps",
            "Yaser_Salamah_128kbps",
            "Salaah_AbdulRahman_Bukhatir_128kbps",
            "Ali_Hajjaj_AlSuesy_128kbps",
            "ahmed_ibn_ali_al_ajamy_128kbps"
    };

    /** Quran.com chapter-recitation id per reciter; 7 is Mishari al-Afasy, our default. */
    private static final int[] CHAPTER_IDS = {2, 6, 7, 9, 7, 7, 7, 7, 7, 7, 7, 7};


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
    /** PlaybackFlow.REPEAT_OFF / REPEAT_AYAH / REPEAT_SURAH. */
    private int repeatMode = 0;
    private boolean playing;
    /** True while the timing table (and the stream address) is being fetched. */
    private boolean preparing;
    private SurahTimings timings;
    private boolean triedFallback;

    /** Follows the playhead so the ayah changes exactly when the reciter moves on. */
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!playing || mp == null) return;
            if (timings != null && timings.count() > 0) {
                int a = timings.ayahAt(position());
                if (a > 0 && a != ayah) {
                    ayah = a;
                    if (listener != null) listener.onAyahChanged(surah, ayah);
                    syncNotification();
                }
            }
            h.postDelayed(this, 250);
        }
    };

    public void setListener(Listener l) { listener = l; }

    public void setReciter(int idx) { reciterIdx = idx; }

    public int repeatMode() { return repeatMode; }

    public void setRepeatMode(int mode) { repeatMode = mode; }

    public int reciter() { return reciterIdx; }

    public int surah() { return surah; }

    public int ayah() { return ayah; }

    public boolean isPlaying() { return playing; }

    public boolean isPreparing() { return preparing; }

    public int chapterId() {
        int i = Math.max(0, Math.min(CHAPTER_IDS.length - 1, reciterIdx));
        return CHAPTER_IDS[i];
    }

    /** Playhead inside the surah, for the notification and the highlight. */
    public int position() {
        try { return mp != null ? Math.max(0, mp.getCurrentPosition()) : 0; } catch (Exception e) { return 0; }
    }

    /** Length of the whole surah; 0 until the stream knows it. */
    public int duration() {
        try { return mp != null ? Math.max(0, mp.getDuration()) : 0; } catch (Exception e) { return 0; }
    }

    public int totalMs() { return duration() > 0 ? duration() : -1; }

    public int elapsedMs() { return playing || mp != null ? position() : -1; }

    /** Single-ayah address, used only when the surah stream cannot be prepared at all. */
    public static String ayahUrl(int surah, int ayah, int reciterIdx) {
        String dir = DIRS[Math.max(0, Math.min(DIRS.length - 1, reciterIdx))];
        String s = surah < 10 ? "00" + surah : (surah < 100 ? "0" + surah : "" + surah);
        String a = ayah < 10 ? "00" + ayah : (ayah < 100 ? "0" + ayah : "" + ayah);
        return "https://everyayah.com/data/" + dir + "/" + s + a + ".mp3";
    }

    /** Kept for older call sites. */
    public static String url(int surah, int ayah, int reciterIdx) { return ayahUrl(surah, ayah, reciterIdx); }

    // ---- playback ----------------------------------------------------------------------

    public void play(int s, int a) {
        if (s == surah && mp != null && !preparing) { seekToAyah(a); return; }
        surah = s;
        ayah = Math.max(1, a);
        triedFallback = false;
        open();
    }

    private void open() {
        stopInternal(false);
        preparing = true;
        if (listener != null) listener.onPlayingChanged(true);
        final int chapter = chapterId();
        SurahTimings cached = SurahTimings.cached(App.I, chapter, surah);
        if (cached != null && cached.url != null && cached.url.length() > 0) {
            timings = cached;
            startStream(cached.url, ayah);
            return;
        }
        SurahTimings.fetch(App.I, chapter, surah, new SurahTimings.Callback() {
            @Override public void onTimings(SurahTimings t) {
                if (t == null || t.url == null || t.url.length() == 0) { fallback(); return; }
                timings = t;
                if (preparing) startStream(t.url, ayah);
            }
        });
        // No answer at all: keep the app usable instead of hanging on a spinner.
        h.postDelayed(new Runnable() {
            @Override public void run() { if (preparing) fallback(); }
        }, 12000L);
    }

    /** Last resort: the single ayah from the old per-ayah source. */
    private void fallback() {
        if (!preparing && mp != null) return;
        if (triedFallback) {
            preparing = false;
            playing = false;
            if (listener != null) {
                listener.onPlayingChanged(false);
                listener.onAudioError("مش قادر أوصل للتلاوة دلوقتي. جرّب تاني لما النت يرجع.");
            }
            return;
        }
        triedFallback = true;
        timings = null;
        startStream(ayahUrl(surah, ayah, reciterIdx), 0);
    }

    private void startStream(String address, final int startAyah) {
        stopInternal(false);
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            mp.setDataSource(address);
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer player) {
                    preparing = false;
                    if (timings != null && startAyah > 1) {
                        try { player.seekTo(timings.startOf(startAyah)); } catch (Throwable ignored) { }
                    }
                    try { player.start(); } catch (Throwable ignored) { }
                    playing = true;
                    if (listener != null) {
                        listener.onPlayingChanged(true);
                        listener.onAyahChanged(surah, ayah);
                    }
                    syncNotification();
                    h.removeCallbacks(tick);
                    h.post(tick);
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer player) {
                    playing = false;
                    h.removeCallbacks(tick);
                    if (listener != null) listener.onPlayingChanged(false);
                    // Repeat, move on, or stop: the rule lives in PlaybackFlow so the tests can
                    // drive every branch.
                    boolean autoNext = true;
                    try { autoNext = App.I.prefs.autoNextSurah(); } catch (Throwable ignored) { }
                    PlaybackFlow.Step step = PlaybackFlow.onFinished(repeatMode, surah, ayah, autoNext, 114);
                    if (!step.stop) {
                        play(step.surah, step.ayah);
                        return;
                    }
                    try { QuranService.hide(App.I); } catch (Exception ignored) { }
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer player, int what, int extra) {
                    // A stream that breaks midway is resumed from the ayah we were on once;
                    // after that the app says so instead of sitting on a dead player.
                    preparing = false;
                    if (!triedFallback) { fallback(); return true; }
                    playing = false;
                    h.removeCallbacks(tick);
                    if (listener != null) {
                        listener.onPlayingChanged(false);
                        listener.onAudioError("التلاوة وقفت بسبب الشبكة. جرّب تشغيلها تاني.");
                    }
                    return true;
                }
            });
            mp.prepareAsync();
            playing = true;
            if (listener != null) listener.onPlayingChanged(true);
        } catch (Throwable t) {
            preparing = false;
            playing = false;
            if (listener != null) {
                listener.onPlayingChanged(false);
                listener.onAudioError("تعذّر تشغيل التلاوة. تأكد من اتصال الإنترنت وحاول مرة أخرى.");
            }
        }
    }

    public void pause() {
        if (mp != null && playing) {
            try { mp.pause(); } catch (Exception ignored) { }
            playing = false;
            h.removeCallbacks(tick);
            if (listener != null) listener.onPlayingChanged(false);
            syncNotification();
        }
    }

    public void resume() {
        if (mp != null && !preparing) {
            try {
                mp.start();
                playing = true;
                if (listener != null) listener.onPlayingChanged(true);
                syncNotification();
                h.removeCallbacks(tick);
                h.post(tick);
                return;
            } catch (Exception ignored) { }
        }
        open();
    }

    public void toggle() { if (playing) pause(); else resume(); }

    /** Moves to one ayah inside the same surah, without stopping the stream. */
    public void seekToAyah(int a) {
        int count = App.I.quran.surah(surah).ayahCount;
        ayah = Math.max(1, Math.min(a, count));
        if (mp != null && timings != null) {
            try { mp.seekTo(timings.startOf(ayah)); } catch (Throwable ignored) { }
        }
        if (listener != null) listener.onAyahChanged(surah, ayah);
        syncNotification();
    }

    /** The player moves surah by surah: next/previous start the neighbouring surah. */
    /** Jumps to an absolute position inside the surah (from the seek bar). */
    public void seekTo(int ms) {
        if (mp == null) return;
        int max = Math.max(0, duration());
        int target = Math.max(0, Math.min(ms, max > 0 ? max : ms));
        try { mp.seekTo(target); } catch (Throwable ignored) { }
        if (timings != null && timings.count() > 0) {
            int a = timings.ayahAt(target);
            if (a > 0 && a != ayah) {
                ayah = a;
                if (listener != null) listener.onAyahChanged(surah, ayah);
            }
        }
        syncNotification();
    }

    /** ±10 seconds without leaving the surah. */
    public void skip(int deltaMs) { seekTo(position() + deltaMs); }

    public void nextSurah() {
        if (surah < 114) play(surah + 1, 1);
    }

    public void prevSurah() {
        if (surah > 1) play(surah - 1, 1);
    }

    public void nextAyah() {
        int count = App.I.quran.surah(surah).ayahCount;
        if (ayah < count) seekToAyah(ayah + 1);
    }

    public void prevAyah() {
        if (ayah > 1) seekToAyah(ayah - 1);
    }

    private void syncNotification() {
        try {
            if (surah > 0 && ayah > 0) QuranService.show(App.I);
            else QuranService.hide(App.I);
        } catch (Exception ignored) { }
    }

    public void stop() { stopInternal(true); }

    private void stopInternal(boolean notify) {
        playing = false;
        preparing = false;
        h.removeCallbacks(tick);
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

    /** 0:48 / 1:12:05, or --:-- when the length is not known yet. */
    public static String clock(int ms) {
        if (ms < 0) return "--:--";
        int t = ms / 1000;
        int hh = t / 3600, m = (t % 3600) / 60, sec = t % 60;
        if (hh > 0) return hh + ":" + (m < 10 ? "0" + m : String.valueOf(m)) + ":" + (sec < 10 ? "0" + sec : String.valueOf(sec));
        return m + ":" + (sec < 10 ? "0" + sec : String.valueOf(sec));
    }
}
