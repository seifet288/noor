package com.noor.app;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class QuranScreen extends Screen {

    private BaseAdapter adapter;
    private List<Object> rows = new ArrayList<>();
    private String query = "";

    public QuranScreen(MainActivity a) {
        super(a);
    }

    @Override public int tab() { return 1; }

    @Override
    protected View onCreate() {
        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = Ui.col(c);
        header.setPadding(dp(18), dp(14), dp(18), dp(8));
        header.addView(Ui.title(c, "القرآن الكريم", 22, Palette.text));
        TextView sub = Ui.t(c, "١١٤ سورة · ٦٢٣٦ آية · الرسم العثماني", 11.5f, Palette.textMuted, Fonts.ui(c));
        sub.setPadding(0, dp(3), 0, dp(12));
        header.addView(sub);

        LinearLayout searchBox = Ui.row(c);
        searchBox.setBackground(Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c));
        searchBox.setPadding(dp(12), dp(2), dp(12), dp(2));
        searchBox.addView(Ui.icon(c, R.drawable.ic_search, Palette.textFaint, 17));
        final EditText input = new EditText(c);
        input.setHint("ابحث عن سورة أو آية");
        input.setHintTextColor(Palette.textFaint);
        input.setTextColor(Palette.text);
        input.setTextSize(13);
        input.setTypeface(Fonts.ui(c));
        input.setBackground(null);
        input.setSingleLine(true);
        input.setPadding(dp(8), dp(10), 0, dp(10));
        searchBox.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(searchBox);
        root.addView(header);

        if (prefs.lastReadAt() > 0) {
            root.addView(continueCard(), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        final ListView list = new ListView(c);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setBackgroundColor(Palette.bg);
        list.setPadding(dp(10), dp(6), dp(10), dp(24));
        list.setClipToPadding(false);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        buildRows("");
        adapter = new BaseAdapter() {
            @Override public int getCount() { return rows.size(); }
            @Override public Object getItem(int position) { return rows.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                Object o = rows.get(position);
                if (o instanceof QuranRepo.Surah) return surahRow((QuranRepo.Surah) o);
                return ayahResultRow((int[]) o);
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int position, long id) {
                Object o = rows.get(position);
                if (o instanceof QuranRepo.Surah) {
                    QuranRepo.Surah s = (QuranRepo.Surah) o;
                    act.push(new SurahScreen(act, s.n, 1));
                } else {
                    int[] r = (int[]) o;
                    act.push(new SurahScreen(act, r[0], r[1]));
                }
            }
        });

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) {}
            @Override public void afterTextChanged(Editable s) {
                query = s.toString();
                buildRows(query);
                adapter.notifyDataSetChanged();
            }
        });
        return root;
    }

    private View continueCard() {
        LinearLayout card = Ui.row(c);
        card.setBackground(Ui.rippleDrawable(c, Ui.gradient3(Palette.primary, Palette.primaryDeep, Palette.primary, 18, c),
                Ui.alpha(0xFFFFFFFF, 0.12f)));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(18);
        lp.rightMargin = dp(18);
        lp.topMargin = dp(6);
        lp.bottomMargin = dp(6);
        card.setLayoutParams(lp);

        LinearLayout texts = Ui.col(c);
        texts.addView(Ui.t(c, "متابعة القراءة", 11, Ui.alpha(0xFFFFFFFF, 0.7f), Fonts.ui(c)));
        texts.addView(Ui.title(c, "سورة " + App.I.quran.surah(prefs.lastSurah()).name + " — الآية " + prefs.lastAyah(),
                14, 0xFFFBF7EC));
        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(Ui.icon(c, R.drawable.ic_chevron_left, Palette.gold, 18));
        Ui.tapTarget(card);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new SurahScreen(act, prefs.lastSurah(), prefs.lastAyah())); }
        });
        Ui.pressScale(card);
        return card;
    }

    private void buildRows(String q) {
        rows = new ArrayList<>();
        if (q == null || q.trim().isEmpty()) {
            rows.addAll(App.I.quran.surahs);
            return;
        }
        List<QuranRepo.Surah> surahs = App.I.quran.searchSurahs(q);
        rows.addAll(surahs);
        List<int[]> found = App.I.quran.search(q, 60);
        rows.addAll(found);
    }

    private View surahRow(QuranRepo.Surah s) {
        LinearLayout row = Ui.row(c);
        row.setBackground(Ui.rippleDrawable(c, Ui.bg(Palette.bg, 14, c), Ui.alpha(Palette.gold, 0.1f)));
        row.setPadding(dp(12), dp(11), dp(12), dp(11));

        FrameLayout badge = new FrameLayout(c);
        badge.setBackground(Ui.bgStroke(Ui.alpha(Palette.gold, 0.12f), 10, Ui.alpha(Palette.gold, 0.35f), 1, c));
        TextView num = Ui.t(c, Ui.arabicNum(s.n), 12, Palette.goldDeep, Fonts.uiBold(c));
        num.setGravity(Gravity.CENTER);
        badge.addView(num, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        row.addView(badge, new LinearLayout.LayoutParams(dp(36), dp(36)));

        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(12), 0, 0, 0);
        texts.addView(Ui.t(c, s.name, 16.5f, Palette.text, Fonts.quranBold(c)));
        texts.addView(Ui.t(c, s.type + " · " + Ui.arabicNum(s.ayahCount) + " آية", 10.5f, Palette.textMuted, Fonts.ui(c)));
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.icon(c, R.drawable.ic_chevron_left, Palette.textFaint, 15));
        return row;
    }

    private View ayahResultRow(int[] r) {
        String[] ayahs = App.I.quran.ayahs(r[0]);
        String text = r[1] - 1 < ayahs.length ? ayahs[r[1] - 1] : "";
        LinearLayout row = Ui.col(c);
        row.setPadding(dp(12), dp(12), dp(12), dp(12));
        row.setBackground(Ui.rippleDrawable(c, Ui.bg(Palette.bg, 14, c), Ui.alpha(Palette.gold, 0.1f)));
        row.addView(Ui.t(c, "سورة " + App.I.quran.surah(r[0]).name + " — الآية " + r[1], 11, Palette.goldDeep, Fonts.uiBold(c)));
        TextView t = Ui.quran(c, text, 16, Palette.text);
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(0, dp(4), 0, 0);
        row.addView(t);
        return row;
    }
}
