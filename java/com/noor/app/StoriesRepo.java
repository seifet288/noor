package com.noor.app;

import android.content.Context;
import android.util.JsonReader;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class StoriesRepo {

    public static class Story {
        public int id;
        public String title, subtitle;
        public String[] parts;
    }

    public final List<Story> stories = new ArrayList<>();
    public String source = "";

    public StoriesRepo(Context c) {
        JsonReader r = null;
        try {
            r = new JsonReader(new InputStreamReader(c.getAssets().open("stories.json"), "UTF-8"));
            r.beginObject();
            while (r.hasNext()) {
                String k = r.nextName();
                if ("source".equals(k)) source = r.nextString();
                else if ("stories".equals(k)) {
                    r.beginArray();
                    while (r.hasNext()) {
                        Story s = new Story();
                        List<String> parts = new ArrayList<>();
                        r.beginObject();
                        while (r.hasNext()) {
                            String f = r.nextName();
                            if ("id".equals(f)) s.id = r.nextInt();
                            else if ("title".equals(f)) s.title = r.nextString();
                            else if ("subtitle".equals(f)) s.subtitle = r.nextString();
                            else if ("parts".equals(f)) {
                                r.beginArray();
                                while (r.hasNext()) parts.add(r.nextString());
                                r.endArray();
                            } else r.skipValue();
                        }
                        r.endObject();
                        s.parts = parts.toArray(new String[0]);
                        stories.add(s);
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

    public Story get(int id) {
        for (Story s : stories) if (s.id == id) return s;
        return null;
    }
}
