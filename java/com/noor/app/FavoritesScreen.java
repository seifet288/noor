package com.noor.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class FavoritesScreen extends Screen {

    private List<String> keys = new ArrayList<>();
    private BaseAdapter adapter;

    public FavoritesScreen(MainActivity a) {
        super(a);
    }

    @Override
    protected View onCreate() {
        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout bar = Ui.row(c);
        bar.setPadding(dp(14), dp(12), dp(14), dp(8));
        android.widget.ImageView back = Ui.icon(c, R.drawable.ic_back, Palette.text, 22);
        back.setPadding(dp(2), dp(2), dp(2), dp(2));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);
        TextView title = Ui.title(c, "المفضلة", 16, Palette.text);
        title.setPadding(dp(10), 0, 0, 0);
        bar.addView(title);
        root.addView(bar);

        Set<String> favs = prefs.favorites();
        keys = new ArrayList<>(favs);
        Collections.sort(keys);

        if (keys.isEmpty()) {
            LinearLayout empty = Ui.col(c);
            empty.setGravity(android.view.Gravity.CENTER);
            empty.setPadding(dp(30), dp(80), dp(30), dp(30));
            empty.addView(Ui.icon(c, R.drawable.ic_bookmark, Palette.textFaint, 44));
            TextView t = Ui.t(c, "لا يوجد شيء في المفضلة بعد.\nاضغط أيقونة الحفظ على أي آية أو ذكر أو قصة.",
                    13, Palette.textMuted, Fonts.ui(c));
            t.setGravity(android.view.Gravity.CENTER);
            t.setPadding(0, dp(14), 0, 0);
            empty.addView(t);
            root.addView(empty);
            return root;
        }

        ListView list = new ListView(c);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setBackgroundColor(Palette.bg);
        list.setPadding(dp(16), dp(8), dp(16), dp(24));
        list.setClipToPadding(false);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        adapter = new BaseAdapter() {
            @Override public int getCount() { return keys.size(); }
            @Override public Object getItem(int position) { return keys.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                return row(keys.get(position));
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int position, long id) {
                open(keys.get(position));
            }
        });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> p, View v, final int position, long id) {
                Ui.dialog(c).setTitle("إزالة من المفضلة؟")
                        .setPositiveButton("إزالة", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                prefs.toggleFav(keys.get(position));
                                act.pop();
                                act.push(new FavoritesScreen(act));
                            }
                        }).setNegativeButton("إلغاء", null).show();
                return true;
            }
        });
        return root;
    }

    private View row(String key) {
        String[] parts = key.split(":");
        String title = key, sub = "";
        int icon = R.drawable.ic_bookmark;
        if (parts[0].equals("ayah") && parts.length >= 3) {
            int s = Integer.parseInt(parts[1]);
            int a = Integer.parseInt(parts[2]);
            String[] ayahs = App.I.quran.ayahs(s);
            String text = a - 1 < ayahs.length ? ayahs[a - 1] : "";
            title = "سورة " + App.I.quran.surah(s).name + " — الآية " + a;
            sub = text;
            icon = R.drawable.ic_quran;
        } else if (parts[0].equals("surah") && parts.length >= 2) {
            int s = Integer.parseInt(parts[1]);
            QuranRepo.Surah su = App.I.quran.surah(s);
            title = "سورة " + su.name;
            sub = su.type + " · " + su.ayahCount + " آية";
            icon = R.drawable.ic_quran;
        } else if (parts[0].equals("dhikr") && parts.length >= 3) {
            AdhkarRepo.Category cat = App.I.adhkar.category(parts[1]);
            title = cat != null ? cat.title : "ذكر";
            sub = "ذكر محفوظ من الأذكار";
            icon = R.drawable.ic_adhkar;
        } else if (parts[0].equals("story") && parts.length >= 2) {
            StoriesRepo.Story st = App.I.stories.get(Integer.parseInt(parts[1]));
            title = st != null ? st.title : "قصة";
            sub = st != null ? st.subtitle : "";
            icon = R.drawable.ic_library;
        } else if (parts[0].equals("reel") && parts.length >= 2) {
            int id = Integer.parseInt(parts[1]);
            for (ReelsRepo.Reel r : App.I.reels.reels) {
                if (r.id == id) { title = r.title; sub = r.license; }
            }
            icon = R.drawable.ic_reels;
        }
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        card.setLayoutParams(lp);
        LinearLayout top = Ui.row(c);
        top.addView(Ui.icon(c, icon, Palette.goldDeep, 16));
        TextView t = Ui.title(c, title, 13.5f, Palette.text);
        t.setPadding(dp(8), 0, 0, 0);
        top.addView(t);
        card.addView(top);
        if (!sub.isEmpty()) {
            TextView s = Ui.t(c, sub, 11.5f, Palette.textMuted, Fonts.ui(c));
            s.setMaxLines(2);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            s.setPadding(0, dp(6), 0, 0);
            card.addView(s);
        }
        return card;
    }

    private void open(String key) {
        String[] parts = key.split(":");
        if (parts[0].equals("ayah") && parts.length >= 3) {
            act.push(new SurahScreen(act, Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
        } else if (parts[0].equals("surah") && parts.length >= 2) {
            act.push(new SurahScreen(act, Integer.parseInt(parts[1]), 1));
        } else if (parts[0].equals("dhikr") && parts.length >= 3) {
            act.push(new AdhkarDetailScreen(act, parts[1]));
        } else if (parts[0].equals("story") && parts.length >= 2) {
            act.push(new StoryScreen(act, Integer.parseInt(parts[1])));
        } else if (parts[0].equals("reel")) {
            act.setTab(2, true);
        } else {
            act.setTab(3, true);
        }
    }
}
