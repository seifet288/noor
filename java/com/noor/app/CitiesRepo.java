package com.noor.app;

import android.content.Context;
import android.util.JsonReader;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class CitiesRepo {

    public static class City {
        public String name, country, cc, tz, gov;
        public double lat, lon;
    }

    public final List<City> cities = new ArrayList<>();

    public CitiesRepo(Context c) {
        JsonReader r = null;
        try {
            r = new JsonReader(new InputStreamReader(c.getAssets().open("cities.json"), "UTF-8"));
            r.beginObject();
            while (r.hasNext()) {
                String k = r.nextName();
                if ("cities".equals(k)) {
                    r.beginArray();
                    while (r.hasNext()) {
                        City city = new City();
                        r.beginObject();
                        while (r.hasNext()) {
                            String f = r.nextName();
                            if ("name".equals(f)) city.name = r.nextString();
                            else if ("country".equals(f)) city.country = r.nextString();
                            else if ("cc".equals(f)) city.cc = r.nextString();
                            else if ("gov".equals(f)) city.gov = r.nextString();
                            else if ("tz".equals(f)) city.tz = r.nextString();
                            else if ("lat".equals(f)) city.lat = r.nextDouble();
                            else if ("lon".equals(f)) city.lon = r.nextDouble();
                            else r.skipValue();
                        }
                        r.endObject();
                        cities.add(city);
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
