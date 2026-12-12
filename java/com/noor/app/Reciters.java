package com.noor.app;

/**
 * The reciters the app can play, each with the two things playback needs: where the audio comes
 * from and whether the ayah boundaries are known.
 *
 * Two modes:
 *  - timed:   Quran.com has this reciter as a chapter recitation, so the whole surah streams as
 *             one file and its ayah segments drive the highlight.
 *  - ayah:    no chapter recitation exists, so the surah is played one ayah file at a time from
 *             everyayah.com. The highlight is exact by construction, because every file is one
 *             ayah.
 *
 * Pure data so the tests can prove that changing the reciter really changes the URL and the name.
 */
public final class Reciters {

    public static final class R {
        public final String name;
        /** Quran.com chapter recitation id, 0 when this reciter has no chapter recording. */
        public final int chapterId;
        /** QuranicAudio folder for the chapter stream, empty when chapterId is 0. */
        public final String qdcDir;
        /** everyayah.com folder for the per-ayah files. */
        public final String ayahDir;
        /** mp3quran.net folder for a whole-surah stream that has no published timings. */
        public final String mqDir;

        R(String name, int chapterId, String qdcDir, String ayahDir, String mqDir) {
            this.name = name;
            this.chapterId = chapterId;
            this.qdcDir = qdcDir;
            this.ayahDir = ayahDir;
            this.mqDir = mqDir;
        }
    }

    private static final R[] ALL = {
            new R("عبد الباسط عبد الصمد (مرتل)", 2, "abdul_baset/murattal", "Abdul_Basit_Murattal_192kbps", ""),
            new R("محمود خليل الحصري", 6, "khalil_al_husary/murattal", "Husary_128kbps", ""),
            new R("مشاري راشد العفاسي", 7, "mishari_al_afasy/murattal", "Alafasy_128kbps", ""),
            new R("محمد صديق المنشاوي (مرتل)", 9, "siddiq_minshawi/murattal", "Minshawy_Murattal_128kbps", ""),
            new R("ماهر المعيقلي", 0, "", "MaherAlMuaiqly128kbps", ""),
            new R("محمد أيوب", 0, "", "Muhammad_Ayyoub_128kbps", ""),
            new R("علي الحذيفي", 0, "", "Hudhaify_128kbps", ""),
            new R("ناصر القطامي", 0, "", "Nasser_Alqatami_128kbps", ""),
            new R("ياسر سلامة", 0, "", "Yaser_Salamah_128kbps", ""),
            new R("صلاح بو خاطر", 0, "", "Salaah_AbdulRahman_Bukhatir_128kbps", ""),
            new R("علي حجاج السويسي", 0, "", "Ali_Hajjaj_AlSuesy_128kbps", ""),
            new R("أحمد بن علي العجمي", 0, "", "ahmed_ibn_ali_al_ajamy_128kbps", ""),
            // A whole-surah stream with no published verse timings: the app uses the boundaries
            // we computed from the audio where they passed the quality check, and plays the
            // surah without an ayah highlight everywhere else.
            new R("إسلام صبحي", 0, "", "", "islam-sobhi/r1")
    };

    private Reciters() { }

    public static int count() { return ALL.length; }

    public static R get(int i) { return ALL[Math.max(0, Math.min(ALL.length - 1, i))]; }

    public static String name(int i) { return get(i).name; }

    public static String[] names() {
        String[] out = new String[ALL.length];
        for (int i = 0; i < ALL.length; i++) out[i] = ALL[i].name;
        return out;
    }

    public static String[] ayahDirs() {
        String[] out = new String[ALL.length];
        for (int i = 0; i < ALL.length; i++) out[i] = ALL[i].ayahDir;
        return out;
    }

    /** True when this reciter has a chapter recording whose ayah timings we can fetch. */
    public static boolean hasTimings(int i) {
        R r = get(i);
        return r.chapterId > 0 && r.qdcDir.length() > 0;
    }

    /** Whole-surah stream for a timed reciter; empty string when there is none. */
    public static String chapterUrl(int i, int surah) {
        if (!hasTimings(i)) return "";
        return "https://download.quranicaudio.com/qdc/" + get(i).qdcDir + "/" + surah + ".mp3";
    }

    /** One ayah file, used for every reciter without a chapter recording. */
    public static String ayahUrl(int i, int surah, int ayah) {
        String dir = get(i).ayahDir;
        String s = surah < 10 ? "00" + surah : (surah < 100 ? "0" + surah : "" + surah);
        String a = ayah < 10 ? "00" + ayah : (ayah < 100 ? "0" + ayah : "" + ayah);
        return "https://everyayah.com/data/" + dir + "/" + s + a + ".mp3";
    }

    /** Whole-surah stream for a reciter that has audio but no published timings. */
    public static String mp3QuranUrl(int i, int surah) {
        String dir = get(i).mqDir;
        if (dir.length() == 0) return "";
        String s = surah < 10 ? "00" + surah : (surah < 100 ? "0" + surah : "" + surah);
        return "https://cdn.mp3quran.net/audio/" + dir + "/" + s + ".mp3";
    }

    /** True when the only way to play this reciter is one whole-surah file with no timings. */
    public static boolean audioOnly(int i) {
        return get(i).mqDir.length() > 0 && get(i).ayahDir.length() == 0 && !hasTimings(i);
    }

    /** Whatever this reciter would stream for this position, timed, per ayah, or whole surah. */
    public static String urlFor(int i, int surah, int ayah) {
        if (hasTimings(i)) return chapterUrl(i, surah);
        if (get(i).ayahDir.length() > 0) return ayahUrl(i, surah, ayah);
        return mp3QuranUrl(i, surah);
    }
}
