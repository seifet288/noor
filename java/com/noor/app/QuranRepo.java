package com.noor.app;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.JsonReader;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class QuranRepo {

    public static class Surah {
        public int n;
        public String name;
        public String type;
        public int ayahCount;
        public Surah(int n, String name, String type, int count) {
            this.n = n; this.name = name; this.type = type; this.ayahCount = count;
        }
    }

    private final Context c;
    public final List<Surah> surahs = new ArrayList<>();
    public String basmala = "";

    private final Map<Integer, String[]> cache = new LinkedHashMap<Integer, String[]>(6, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, String[]> eldest) {
            return size() > 4;
        }
    };

    private Map<String, String[]> tafsir;

    public QuranRepo(Context c) {
        this.c = c;
        loadMeta();
    }

    private InputStream open(String name) throws Exception {
        AssetManager am = c.getAssets();
        return am.open(name);
    }

    private void loadMeta() {
        JsonReader r = null;
        try {
            r = new JsonReader(new InputStreamReader(open("quran.json"), "UTF-8"));
            r.beginObject();
            while (r.hasNext()) {
                String k = r.nextName();
                if ("basmala".equals(k)) {
                    basmala = r.nextString();
                } else if ("surahs".equals(k)) {
                    r.beginArray();
                    while (r.hasNext()) {
                        int n = 0, count = 0;
                        String name = "", type = "";
                        r.beginObject();
                        while (r.hasNext()) {
                            String f = r.nextName();
                            if ("n".equals(f)) n = r.nextInt();
                            else if ("name".equals(f)) name = r.nextString();
                            else if ("type".equals(f)) type = r.nextString();
                            else if ("ayahs".equals(f)) {
                                r.beginArray();
                                while (r.hasNext()) { r.skipValue(); count++; }
                                r.endArray();
                            } else r.skipValue();
                        }
                        r.endObject();
                        surahs.add(new Surah(n, name, type, count));
                    }
                    r.endArray();
                } else r.skipValue();
            }
            r.endObject();
        } catch (Exception e) {
            // keep whatever was read
        } finally {
            close(r);
        }
    }

    private void close(JsonReader r) {
        if (r != null) try { r.close(); } catch (Exception ignored) { }
    }

    public String[] ayahs(int surah) {
        String[] cached = cache.get(surah);
        if (cached != null) return cached;
        String[] out = new String[0];
        JsonReader r = null;
        try {
            r = new JsonReader(new InputStreamReader(open("quran.json"), "UTF-8"));
            r.beginObject();
            while (r.hasNext()) {
                String k = r.nextName();
                if ("surahs".equals(k)) {
                    r.beginArray();
                    while (r.hasNext()) {
                        int n = 0;
                        List<String> list = new ArrayList<>();
                        r.beginObject();
                        while (r.hasNext()) {
                            String f = r.nextName();
                            if ("n".equals(f)) n = r.nextInt();
                            else if ("ayahs".equals(f)) {
                                r.beginArray();
                                while (r.hasNext()) list.add(r.nextString());
                                r.endArray();
                            } else r.skipValue();
                        }
                        r.endObject();
                        if (n == surah) {
                            out = list.toArray(new String[0]);
                            break;
                        }
                    }
                    r.endArray();
                } else r.skipValue();
            }
            r.endObject();
        } catch (Exception ignored) {
        } finally {
            close(r);
        }
        cache.put(surah, out);
        return out;
    }

    public Surah surah(int n) {
        for (Surah s : surahs) if (s.n == n) return s;
        return surahs.isEmpty() ? new Surah(1, "الفاتحة", "مكية", 7) : surahs.get(0);
    }

    public String tafsir(int surah, int ayah) {
        if (tafsir == null) {
            Map<String, String[]> m = new HashMap<>();
            JsonReader r = null;
            try {
                r = new JsonReader(new InputStreamReader(open("tafsir.json"), "UTF-8"));
                r.beginObject();
                while (r.hasNext()) {
                    String k = r.nextName();
                    if ("tafsir".equals(k)) {
                        r.beginObject();
                        while (r.hasNext()) {
                            String key = r.nextName();
                            List<String> list = new ArrayList<>();
                            r.beginArray();
                            while (r.hasNext()) list.add(r.nextString());
                            r.endArray();
                            m.put(key, list.toArray(new String[0]));
                        }
                        r.endObject();
                    } else r.skipValue();
                }
                r.endObject();
            } catch (Exception ignored) {
            } finally {
                close(r);
            }
            tafsir = m;
        }
        String[] arr = tafsir.get(String.valueOf(surah));
        if (arr == null || ayah - 1 >= arr.length || ayah < 1) return "التفسير غير متاح لهذه الآية.";
        return arr[ayah - 1];
    }

    public static String normalize(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x0610 && ch <= 0x061A) continue;
            if (ch >= 0x064B && ch <= 0x065F) continue;
            if (ch == 0x0670 || ch == 0x0640) continue;
            if (ch >= 0x06D6 && ch <= 0x06ED) continue;
            if (ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == 'ٱ') ch = 'ا';
            else if (ch == 'ى') ch = 'ي';
            else if (ch == 'ة') ch = 'ه';
            else if (ch == 'ؤ') ch = 'و';
            else if (ch == 'ئ') ch = 'ي';
            b.append(ch);
        }
        return b.toString();
    }

    /** returns list of {surah, ayah} */
    public List<int[]> search(String query, int limit) {
        List<int[]> out = new ArrayList<>();
        String q = normalize(query).trim();
        if (q.length() < 2) return out;
        JsonReader r = null;
        try {
            r = new JsonReader(new InputStreamReader(open("quran.json"), "UTF-8"));
            r.beginObject();
            while (r.hasNext() && out.size() < limit) {
                String k = r.nextName();
                if ("surahs".equals(k)) {
                    r.beginArray();
                    while (r.hasNext() && out.size() < limit) {
                        int n = 0, idx = 0;
                        r.beginObject();
                        while (r.hasNext()) {
                            String f = r.nextName();
                            if ("n".equals(f)) n = r.nextInt();
                            else if ("ayahs".equals(f)) {
                                r.beginArray();
                                while (r.hasNext() && out.size() < limit) {
                                    String txt = r.nextString();
                                    idx++;
                                    if (normalize(txt).contains(q)) out.add(new int[]{n, idx});
                                }
                                if (r.hasNext()) { r.skipValue(); while (r.hasNext()) { r.skipValue(); idx++; } }
                                r.endArray();
                            } else r.skipValue();
                        }
                        r.endObject();
                    }
                    r.endArray();
                } else r.skipValue();
            }
            r.endObject();
        } catch (Exception ignored) {
        } finally {
            close(r);
        }
        return out;
    }

    public List<Surah> searchSurahs(String query) {
        List<Surah> out = new ArrayList<>();
        String q = normalize(query).trim();
        for (Surah s : surahs) {
            if (q.isEmpty() || normalize(s.name).contains(q)) out.add(s);
        }
        return out;
    }
}
