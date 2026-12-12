package com.noor.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class AdhkarScreen extends Screen {

    public AdhkarScreen(MainActivity a) {
        super(a);
    }

    @Override public int tab() { return 3; }

    @Override
    protected View onCreate() {
        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView sv = new ScrollView(c);
        sv.setBackgroundColor(Palette.bg);
        sv.setClipToPadding(false);
        sv.addView(root);

        LinearLayout header = Ui.col(c);
        header.setPadding(dp(18), dp(14), dp(18), dp(6));
        header.addView(Ui.title(c, "الأذكار", 22, Palette.text));
        header.addView(Ui.t(c, "من حصن المسلم — للصباح والمساء والنوم والصلاة", 11.5f, Palette.textMuted, Fonts.ui(c)));
        root.addView(header);

        LinearLayout content = Ui.col(c);
        content.setPadding(dp(18), dp(8), dp(18), dp(28));
        root.addView(content);

        for (AdhkarRepo.Group g : App.I.adhkar.groups) {
            TextView gt = Ui.title(c, g.title, 14, Palette.goldDeep);
            gt.setPadding(0, dp(14), 0, dp(10));
            content.addView(gt);
            for (AdhkarRepo.Category cat : g.categories) {
                content.addView(categoryCard(cat));
                content.addView(Ui.space(c, 10));
            }
        }

        TextView src = Ui.t(c, "المصدر: " + App.I.adhkar.source, 10, Palette.textFaint, Fonts.ui(c));
        src.setPadding(0, dp(18), 0, 0);
        content.addView(src);
        return sv;
    }

    private View categoryCard(final AdhkarRepo.Category cat) {
        LinearLayout card = Ui.row(c);
        card.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c), Ui.alpha(Palette.gold, 0.1f)));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));

        FrameLayout circle = new FrameLayout(c);
        circle.setBackground(Ui.bg(Palette.goldSoft, 14, c));
        android.widget.ImageView iv = Ui.icon(c, R.drawable.ic_adhkar, Palette.goldDeep, 20);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(20), dp(20));
        ip.gravity = Gravity.CENTER;
        circle.addView(iv, ip);
        card.addView(circle, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(12), 0, 0, 0);
        texts.addView(Ui.title(c, cat.title, 14.5f, Palette.text));
        int[] done = prefs.adhkarCounts(cat.id, cat.items.size());
        int n = 0;
        for (int i = 0; i < done.length; i++) if (done[i] >= cat.items.get(i).repeat) n++;
        String sub = n > 0 ? ("أكملت " + n + " من " + cat.items.size() + " — النهارده")
                : (cat.items.size() + " ذكرًا");
        texts.addView(Ui.t(c, sub, 11, Palette.textMuted, Fonts.ui(c)));
        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(Ui.icon(c, R.drawable.ic_chevron_left, Palette.textFaint, 16));

        Ui.tapTarget(card);

        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new AdhkarDetailScreen(act, cat.id)); }
        });
        Ui.pressScale(card);
        return card;
    }
}
