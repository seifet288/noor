package com.noor.app;

import android.content.Context;
import android.util.JsonReader;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class AdhkarRepo {

    public static class Item {
        public String text;
        public int repeat;
    }

    public static class Category {
        public String id, title, sourceTitle;
        public final List<Item> items = new ArrayList<>();
    }

    public static class Group {
        public String title;
        public final List<Category> categories = new ArrayList<>();
    }

    public final List<Group> groups = new ArrayList<>();
    public String source = "";

    public AdhkarRepo(Context c) {
        JsonReader r = null;
        try {
            r = new JsonReader(new InputStreamReader(c.getAssets().open("adhkar.json"), "UTF-8"));
            r.beginObject();
            while (r.hasNext()) {
                String k = r.nextName();
                if ("source".equals(k)) source = r.nextString();
                else if ("groups".equals(k)) {
                    r.beginArray();
                    while (r.hasNext()) {
                        Group g = new Group();
                        r.beginObject();
                        while (r.hasNext()) {
                            String f = r.nextName();
                            if ("title".equals(f)) g.title = r.nextString();
                            else if ("items".equals(f)) {
                                r.beginArray();
                                while (r.hasNext()) {
                                    Category cat = new Category();
                                    r.beginObject();
                                    while (r.hasNext()) {
                                        String cf = r.nextName();
                                        if ("id".equals(cf)) cat.id = r.nextString();
                                        else if ("title".equals(cf)) cat.title = r.nextString();
                                        else if ("source_title".equals(cf)) cat.sourceTitle = r.nextString();
                                        else if ("items".equals(cf)) {
                                            r.beginArray();
                                            while (r.hasNext()) {
                                                Item it = new Item();
                                                r.beginObject();
                                                while (r.hasNext()) {
                                                    String f2 = r.nextName();
                                                    if ("text".equals(f2)) it.text = r.nextString();
                                                    else if ("repeat".equals(f2)) it.repeat = r.nextInt();
                                                    else r.skipValue();
                                                }
                                                r.endObject();
                                                cat.items.add(it);
                                            }
                                            r.endArray();
                                        } else r.skipValue();
                                    }
                                    r.endObject();
                                    g.categories.add(cat);
                                }
                                r.endArray();
                            } else r.skipValue();
                        }
                        r.endObject();
                        groups.add(g);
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

    public Category category(String id) {
        for (Group g : groups) for (Category cat : g.categories) if (cat.id.equals(id)) return cat;
        return null;
    }
}
