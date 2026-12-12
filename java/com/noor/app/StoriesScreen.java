package com.noor.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.BaseAdapter;
import android.widget.TextView;

public class StoriesScreen extends Screen {

    @Override public int tab() { return 2; }

    public StoriesScreen(MainActivity a) {
        super(a);
    }

    @Override
    protected View onCreate() {
        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout bar = Ui.row(c);
        bar.setPadding(dp(14), dp(12), dp(14), dp(6));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        back.setPadding(dp(2), dp(2), dp(2), dp(2));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);
        LinearLayout tc = Ui.col(c);
        tc.setPadding(dp(10), 0, 0, 0);
        tc.addView(Ui.title(c, "قصص الأنبياء", 16, Palette.text));
        tc.addView(Ui.t(c, App.I.stories.stories.size() + " قصة · من كتاب ابن كثير", 10.5f, Palette.textMuted, Fonts.ui(c)));
        bar.addView(tc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar);

        ListView list = new ListView(c);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setBackgroundColor(Palette.bg);
        list.setPadding(dp(16), dp(8), dp(16), dp(24));
        list.setClipToPadding(false);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return App.I.stories.stories.size(); }
            @Override public Object getItem(int position) { return App.I.stories.stories.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                return card(App.I.stories.stories.get(position), position);
            }
        });
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override public void onItemClick(android.widget.AdapterView<?> p, View v, int position, long id) {
                act.push(new StoryScreen(act, App.I.stories.stories.get(position).id));
            }
        });
        return root;
    }

    private View card(final StoriesRepo.Story s, int index) {
        int[] g1 = {0xFF0F3E30, 0xFF123B2E, 0xFF0C3529, 0xFF143F33};
        int[] g2 = {0xFF07201A, 0xFF09241C, 0xFF061B16, 0xFF0A241D};
        int i = index % g1.length;

        FrameLayout cover = new FrameLayout(c);
        cover.setBackground(Ui.gradient(g1[i], g2[i], 20, c, true));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(96));
        lp.bottomMargin = dp(10);
        cover.setLayoutParams(lp);

        android.widget.ImageView star = Ui.icon(c, R.drawable.ic_star8, Ui.alpha(0xFFC9A227, 0.16f), 96);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(dp(96), dp(96));
        sp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
        sp.leftMargin = dp(-14);
        cover.addView(star, sp);

        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(18), dp(16), dp(18), dp(16));
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.gravity = Gravity.CENTER_VERTICAL;
        cover.addView(texts, tp);

        TextView t = Ui.t(c, s.title, 17, 0xFFFFFFFF, Fonts.story(c));
        texts.addView(t);
        TextView sub = Ui.t(c, s.subtitle, 11.5f, Ui.alpha(0xFFFFFFFF, 0.72f), Fonts.ui(c));
        sub.setMaxLines(1);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(sub);

        LinearLayout meta = Ui.row(c);
        meta.setPadding(0, dp(8), 0, 0);
        TextView parts = Ui.t(c, s.parts.length + " صفحة", 10, Palette.gold, Fonts.ui(c));
        parts.setBackground(Ui.bg(Ui.alpha(0xFFC9A227, 0.18f), 8, c));
        parts.setPadding(dp(8), dp(3), dp(8), dp(3));
        meta.addView(parts);
        texts.addView(meta);

        Ui.tapTarget(cover);

        cover.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new StoryScreen(act, s.id)); }
        });
        Ui.pressScale(cover);
        return cover;
    }
}
