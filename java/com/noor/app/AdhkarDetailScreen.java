package com.noor.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

public class AdhkarDetailScreen extends Screen {

    private final String catId;
    private AdhkarRepo.Category cat;
    private int[] counts;
    private BaseAdapter adapter;
    private TextView progressLabel;

    public AdhkarDetailScreen(MainActivity a, String catId) {
        super(a);
        this.catId = catId;
    }

    @Override
    protected View onCreate() {
        cat = App.I.adhkar.category(catId);
        if (cat == null) cat = new AdhkarRepo.Category();
        counts = prefs.adhkarCounts(catId, cat.items.size());

        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout bar = Ui.row(c);
        bar.setBackgroundColor(Palette.bg);
        bar.setPadding(dp(14), dp(12), dp(14), dp(10));
        android.widget.ImageView back = Ui.icon(c, R.drawable.ic_back, Palette.text, 22);
        back.setPadding(dp(2), dp(2), dp(2), dp(2));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);
        LinearLayout tc = Ui.col(c);
        tc.setPadding(dp(10), 0, 0, 0);
        tc.addView(Ui.title(c, cat.title, 15, Palette.text));
        progressLabel = Ui.t(c, "", 10.5f, Palette.textMuted, Fonts.ui(c));
        tc.addView(progressLabel);
        bar.addView(tc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar);
        root.addView(Ui.divider(c));

        ListView list = new ListView(c);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setBackgroundColor(Palette.bg);
        list.setPadding(dp(14), dp(10), dp(14), dp(28));
        list.setClipToPadding(false);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        adapter = new BaseAdapter() {
            @Override public int getCount() { return cat.items.size(); }
            @Override public Object getItem(int position) { return cat.items.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                return itemView(position);
            }
        };
        list.setAdapter(adapter);
        updateProgress();
        return root;
    }

    private View itemView(final int position) {
        final AdhkarRepo.Item item = cat.items.get(position);
        boolean done = counts[position] >= item.repeat;
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.bgStroke(done ? Palette.goldSoft : Palette.surface, 18, Palette.stroke, 1, c));
        card.setPadding(dp(16), dp(16), dp(16), dp(14));

        LinearLayout headRow = Ui.row(c);
        TextView text = Ui.quran(c, item.text, 17, Palette.text);
        headRow.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final String favKey = "dhikr:" + catId + ":" + position;
        final android.widget.ImageView favIcon = Ui.icon(c,
                prefs.isFav(favKey) ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark,
                prefs.isFav(favKey) ? Palette.gold : Palette.textFaint, 18);
        favIcon.setPadding(dp(6), dp(2), dp(2), dp(6));
        favIcon.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.toggleFav(favKey);
                boolean on = prefs.isFav(favKey);
                favIcon.setImageResource(on ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark);
                favIcon.setColorFilter(on ? Palette.gold : Palette.textFaint);
                Ui.bounce(favIcon);
                Ui.toast(c, on ? "أُضيف إلى المفضلة" : "أُزيل من المفضلة");
            }
        });
        headRow.addView(favIcon);
        card.addView(headRow);

        LinearLayout row = Ui.row(c);
        row.setPadding(0, dp(12), 0, 0);
        TextView badge = Ui.t(c, "× " + Ui.arabicNum(item.repeat), 11.5f, Palette.goldDeep, Fonts.uiBold(c));
        badge.setBackground(Ui.bg(Palette.goldSoft, 10, c));
        badge.setPadding(dp(9), dp(4), dp(9), dp(4));
        row.addView(badge);
        row.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));

        final TextView action = Ui.t(c, done ? "تم ✓" : "عدد " + Ui.arabicNum(counts[position]) + " / " + Ui.arabicNum(item.repeat),
                12, done ? Palette.goldDeep : Palette.textMuted, Fonts.ui(c));
        action.setPadding(dp(10), dp(4), dp(10), dp(4));
        row.addView(action);

        TextView tap = Ui.title(c, done ? "✓ تم" : "عدّ", 12, done ? Palette.goldDeep : 0xFFFFFFFF);
        tap.setBackground(Ui.rippleDrawable(c,
                done ? Ui.bgStroke(Palette.goldSoft, 12, Palette.gold, 1, c) : Ui.bg(Palette.primary, 12, c),
                Ui.alpha(Palette.gold, 0.2f)));
        tap.setPadding(dp(18), dp(7), dp(18), dp(7));
        tap.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (counts[position] < item.repeat) counts[position]++;
                if (counts[position] >= item.repeat) counts[position] = item.repeat;
                prefs.setAdhkarCounts(catId, counts);
                if (prefs.vibration()) v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                Ui.bounce(v);
                adapter.notifyDataSetChanged();
                updateProgress();
                if (counts[position] >= item.repeat) {
                    Ui.toast(c, "تم بحمد الله");
                }
            }
        });
        row.addView(tap);
        card.addView(row);
        return card;
    }

    private void updateProgress() {
        int done = 0;
        for (int i = 0; i < counts.length; i++) if (counts[i] >= cat.items.get(i).repeat) done++;
        if (progressLabel != null) {
            progressLabel.setText("أكملت " + done + " من " + cat.items.size() + " — بيتصفّر بعد منتصف الليل");
        }
        prefs.setAdhkarProgress(catId, done + "/" + cat.items.size());
    }
}
