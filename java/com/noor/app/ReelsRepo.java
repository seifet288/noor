package com.noor.app;

import android.content.Context;
import android.util.JsonReader;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class ReelsRepo {

    public static class Reel {
        public int id;
        public String title, url, page, license, licenseUrl, artist, desc;
        public String file;      // bundled clip under assets/ (reels/001.mp4)
        public String ayahs;     // which ayahs the clip covers
        public String reciter;
        public int surah;
        public double duration;
    }

    public final List<Reel> reels = new ArrayList<>();
    public String source = "";

    public ReelsRepo(Context c) {
        JsonReader r = null;
        try {
            r = new JsonReader(new InputStreamReader(c.getAssets().open("reels.json"), "UTF-8"));
            r.beginObject();
            while (r.hasNext()) {
                String k = r.nextName();
                if ("source".equals(k)) source = r.nextString();
                else if ("reels".equals(k)) {
                    r.beginArray();
                    while (r.hasNext()) {
                        Reel reel = new Reel();
                        r.beginObject();
                        while (r.hasNext()) {
                            String f = r.nextName();
                            if ("id".equals(f)) reel.id = r.nextInt();
                            else if ("title".equals(f)) reel.title = r.nextString();
                            else if ("url".equals(f)) reel.url = r.nextString();
                            else if ("page".equals(f)) reel.page = r.nextString();
                            else if ("license".equals(f)) reel.license = r.nextString();
                            else if ("license_url".equals(f)) reel.licenseUrl = r.nextString();
                            else if ("artist".equals(f)) reel.artist = r.nextString();
                            else if ("desc".equals(f)) reel.desc = r.nextString();
                            else if ("file".equals(f)) reel.file = r.nextString();
                            else if ("ayahs".equals(f)) reel.ayahs = r.nextString();
                            else if ("reciter".equals(f)) reel.reciter = r.nextString();
                            else if ("surah".equals(f)) reel.surah = r.nextInt();
                            else if ("duration".equals(f)) reel.duration = r.nextDouble();
                            else r.skipValue();
                        }
                        r.endObject();
                        reels.add(reel);
                    }
                    r.endArray();
                } else r.skipValue();
            }
            r.endObject();
        } catch (Exception ignored) {
        } finally {
            if (r != null) try { r.close(); } catch (Exception ignored) { }
        }
    }
}
