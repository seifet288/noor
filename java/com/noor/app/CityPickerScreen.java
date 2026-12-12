package com.noor.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Governorate-first place picker: all 27 Egyptian governorates, then the cities inside each one.
 * Every place keeps its own coordinates, so prayer times are computed for that city, not Cairo.
 */
public class CityPickerScreen extends Screen {

    /** Governorate name when listing its cities, or null for the governorate list. */
    private final String gov;
    /** True when opened from the prayer times screen, so it can refresh itself after a pick. */
    private final boolean fromPrayerTimes;

    public CityPickerScreen(MainActivity a, String gov, boolean fromPrayerTimes) {
        super(a);
        this.gov = gov;
        this.fromPrayerTimes = fromPrayerTimes;
    }

    private static final String[] GOV_ORDER = {
            "القاهرة", "الجيزة", "الإسكندرية", "القليوبية", "الشرقية", "الدقهلية", "البحيرة", "المنوفية",
            "الغربية", "كفر الشيخ", "دمياط", "بورسعيد", "الإسماعيلية", "السويس", "شمال سيناء", "جنوب سيناء",
            "بني سويف", "الفيوم", "المنيا", "أسيوط", "سوهاج", "قنا", "الأقصر", "أسوان", "البحر الأحمر",
            "الوادي الجديد", "مطروح"
    };

    private final List<CitiesRepo.City> shown = new ArrayList<>();
    private final List<String> govs = new ArrayList<>();

    @Override
    protected View onCreate() {
        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout bar = Ui.row(c);
        bar.setPadding(dp(14), dp(12), dp(14), dp(6));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);
        LinearLayout tc = Ui.col(c);
        tc.setPadding(dp(10), 0, 0, 0);
        tc.addView(Ui.title(c, gov == null ? "اختر محافظتك" : gov, 16, Palette.text));
        tc.addView(Ui.t(c, gov == null ? "٢٧ محافظة بمواعيدها هي" : "مدن المحافظة", 10.5f, Palette.textMuted, Fonts.ui(c)));
        bar.addView(tc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar);

        ListView list = new ListView(c);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setBackgroundColor(Palette.bg);
        list.setPadding(dp(16), dp(6), dp(16), dp(24));
        list.setClipToPadding(false);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        buildRows();
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return shown.size(); }
            @Override public Object getItem(int position) { return shown.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                return rowView(position);
            }
        });
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int position, long id) {
                CitiesRepo.City city = shown.get(position);
                if (gov == null && city.gov != null && !city.gov.isEmpty() && cityCount(city.gov) > 1) {
                    // More than one city in this governorate: let the user pick the right one.
                    act.push(new CityPickerScreen(act, city.gov, fromPrayerTimes));
                } else {
                    pick(city);
                }
            }
        });
        return root;
    }

    private void buildRows() {
        shown.clear();
        govs.clear();
        if (gov == null) {
            LinkedHashMap<String, CitiesRepo.City> capitals = new LinkedHashMap<>();
            for (String g : GOV_ORDER) capitals.put(g, null);
            for (CitiesRepo.City city : App.I.cities.cities) {
                if (!"EG".equals(city.cc) || city.gov == null) continue;
                CitiesRepo.City cur = capitals.get(city.gov);
                if (cur == null) capitals.put(city.gov, city);
            }
            for (String g : GOV_ORDER) {
                CitiesRepo.City cap = capitals.get(g);
                if (cap != null) {
                    govs.add(g);
                    shown.add(cap);
                }
            }
            // Non-Egyptian cities stay reachable at the end of the list.
            for (CitiesRepo.City city : App.I.cities.cities) {
                if ("EG".equals(city.cc)) continue;
                govs.add(null);
                shown.add(city);
            }
        } else {
            for (CitiesRepo.City city : App.I.cities.cities) {
                if (gov.equals(city.gov)) {
                    govs.add(gov);
                    shown.add(city);
                }
            }
        }
    }

    private int cityCount(String g) {
        int n = 0;
        for (CitiesRepo.City city : App.I.cities.cities) if (g.equals(city.gov)) n++;
        return n;
    }

    private View rowView(int position) {
        CitiesRepo.City city = shown.get(position);
        String g = govs.get(position);
        boolean isGovRow = g != null;

        LinearLayout card = Ui.row(c);
        boolean selected = city.name.equals(prefs.cityName()) && !prefs.useGps();
        card.setBackground(Ui.rippleDrawable(c,
                Ui.bgStroke(selected ? Palette.goldSoft : Palette.surface, 18,
                        selected ? Palette.gold : Palette.stroke, 1, c),
                Ui.alpha(Palette.gold, 0.1f)));
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        card.setLayoutParams(lp);

        FrameLayout circle = new FrameLayout(c);
        circle.setBackground(Ui.bg(Palette.goldSoft, 13, c));
        android.widget.ImageView iv = Ui.icon(c, R.drawable.ic_location, Palette.goldDeep, 18);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(18), dp(18));
        ip.gravity = Gravity.CENTER;
        circle.addView(iv, ip);
        card.addView(circle, new LinearLayout.LayoutParams(dp(38), dp(38)));

        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(12), 0, 0, 0);
        String title = isGovRow ? g : city.name;
        String sub;
        if (isGovRow) {
            int n = cityCount(g);
            sub = city.name + (n > 1 ? " · " + n + " مدن" : "");
        } else {
            sub = (city.country == null || city.country.isEmpty()) ? "" : city.country;
        }
        texts.addView(Ui.title(c, title, 14.5f, Palette.text));
        if (!sub.isEmpty()) texts.addView(Ui.t(c, sub, 10.5f, Palette.textMuted, Fonts.ui(c)));
        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (selected) {
            TextView now = Ui.t(c, "الحالية", 10.5f, Palette.goldDeep, Fonts.uiBold(c));
            now.setBackground(Ui.bg(Palette.goldSoft, 10, c));
            now.setPadding(dp(8), dp(3), dp(8), dp(3));
            card.addView(now);
        } else {
            card.addView(Ui.icon(c, R.drawable.ic_chevron_left, Palette.textFaint, 15));
        }
        Ui.pressScale(card);
        return card;
    }

    private void pick(CitiesRepo.City city) {
        prefs.setCity(city.name, city.lat, city.lon, city.tz);
        prefs.setCityChosen(true);
        Notifications.scheduleAll(c);
        Ui.toast(c, "المدينة: " + city.name);
        if (fromPrayerTimes) act.replace(new PrayerTimesScreen(act));
        else act.pop();
    }
}
