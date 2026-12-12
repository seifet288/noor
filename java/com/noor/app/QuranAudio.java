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

    /** Display names, kept as an array because the picker and the notification read it. */
    public static final String[] RECITERS = Reciters.names();

    public static final String[] DIRS = Reciters.ayahDirs();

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
    /** True while playing one ayah file at a time, for reciters with no chapter recording. */
    private boolean perAyah;
    /** The bundled table of boundaries we computed ourselves, read once. */
    private static String assetText;
    private static boolean assetLoaded;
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

    public int chapterId() { return Reciters.get(reciterIdx).chapterId; }

    public boolean perAyah() { return perAyah; }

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
        return Reciters.ayahUrl(reciterIdx, surah, ayah);
    }

    /** Kept for older call sites. */
    public static String url(int surah, int ayah, int reciterIdx) { return ayahUrl(surah, ayah, reciterIdx); }

    // ---- playback ----------------------------------------------------------------------

    public void play(int s, int a) {
        if (perAyah) {
            surah = s;
            ayah = Math.max(1, a);
            triedFallback = false;
            open();
            return;
        }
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
        if (Reciters.audioOnly(reciterIdx)) {
            // One whole-surah file with no published timings: use the boundaries we computed
            // from the audio when this surah has them, otherwise play without a highlight.
            perAyah = false;
            timings = timingsFromAsset(surah);
            startStream(Reciters.mp3QuranUrl(reciterIdx, surah), timings == null ? 0 : ayah);
            return;
        }
        if (!Reciters.hasTimings(reciterIdx)) {
            // No chapter recording for this reciter: stream it ayah by ayah, which needs no
            // timing table and still highlights exactly.
            perAyah = true;
            timings = null;
            startStream(Reciters.ayahUrl(reciterIdx, surah, ayah), 0);
            return;
        }
        perAyah = false;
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

    /** Our own boundaries for a reciter with no published timings, or null when none passed. */
    private SurahTimings timingsFromAsset(int surah) {
        try {
            if (!assetLoaded) { assetLoaded = true; assetText = TimingsAsset.read(App.I); }
            int[][] pairs = AudioTimings.parse(assetText, surah);
            if (pairs == null || pairs.length == 0) return null;
            SurahTimings t = SurahTimings.of(surah, Reciters.get(reciterIdx).chapterId, pairs);
            return t;
        } catch (Throwable t) {
            return null;
        }
    }

    /** True when the current reciter can highlight ayat for this surah. */
    public boolean canHighlight(int surah) {
        if (Reciters.hasTimings(reciterIdx)) return true;
        if (Reciters.audioOnly(reciterIdx)) return timingsFromAsset(surah) != null;
        return true;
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
        perAyah = true;
        startStream(Reciters.ayahUrl(reciterIdx, surah, ayah), 0);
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
                    if (perAyah) { finishedAyah(); return; }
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
        int target = Math.max(1, Math.min(a, count));
        if (perAyah) {
            // One file per ayah: a different ayah means a different file.
            if (target != ayah) { play(surah, target); return; }
            seekTo(0);
            if (listener != null) listener.onAyahChanged(surah, ayah);
            syncNotification();
            return;
        }
        ayah = target;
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

    /** The end of one ayah file: repeat it, play the next ayah, or finish the surah. */
    private void finishedAyah() {
        boolean autoNext = true;
        try { autoNext = App.I.prefs.autoNextSurah(); } catch (Throwable ignored) { }
        if (repeatMode == PlaybackFlow.REPEAT_AYAH) { play(surah, ayah); return; }
        int count = 1;
        try { count = Math.max(1, App.I.quran.surah(surah).ayahCount); } catch (Throwable ignored) { }
        if (ayah < count) { play(surah, ayah + 1); return; }
        if (repeatMode == PlaybackFlow.REPEAT_SURAH) { play(surah, 1); return; }
        if (autoNext && surah < 114) { play(surah + 1, 1); return; }
        try { QuranService.hide(App.I); } catch (Exception ignored) { }
    }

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
