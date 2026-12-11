package com.noor.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MoreScreen extends Screen {

    public MoreScreen(MainActivity a) {
        super(a);
    }

    @Override public int tab() { return 4; }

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
        header.setPadding(dp(18), dp(14), dp(18), dp(10));
        header.addView(Ui.title(c, "المزيد", 22, Palette.text));
        header.addView(Ui.t(c, "أقسام وإعدادات نور", 11.5f, Palette.textMuted, Fonts.ui(c)));
        root.addView(header);

        LinearLayout content = Ui.col(c);
        content.setPadding(dp(18), 0, dp(18), dp(28));
        root.addView(content);

        content.addView(row(R.drawable.ic_clock, "مواقيت الصلاة", "المواقيت كاملة وطريقة الحساب", new Runnable() {
            @Override public void run() { act.push(new PrayerTimesScreen(act)); }
        }));
        content.addView(row(R.drawable.ic_library, "قصص الأنبياء", App.I.stories.stories.size() + " قصة من ابن كثير", new Runnable() {
            @Override public void run() { act.push(new StoriesScreen(act)); }
        }));
        content.addView(row(R.drawable.ic_bookmark, "المفضلة", "السور والآيات والأذكار والقصص", new Runnable() {
            @Override public void run() { act.push(new FavoritesScreen(act)); }
        }));
        content.addView(row(R.drawable.ic_fasting, "الصيام", "أيام الصيام في السنة وتذكير قبلها", new Runnable() {
            @Override public void run() { act.push(new FastingScreen(act)); }
        }));
        content.addView(row(R.drawable.ic_beads, "المسبحة", "عدّاد التسبيح والإحصائيات", new Runnable() {
            @Override public void run() { act.push(new TasbihScreen(act)); }
        }));
        content.addView(row(R.drawable.ic_settings, "الإعدادات", "المظهر والحساب والإشعارات", new Runnable() {
            @Override public void run() { act.push(new SettingsScreen(act)); }
        }));
        content.addView(row(R.drawable.ic_info, "عن التطبيق", "الإصدار والمصادر", new Runnable() {
            @Override public void run() { act.push(new AboutScreen(act)); }
        }));

        TextView footer = Ui.t(c, "نور NOOR · الإصدار 1.0", 10, Palette.textFaint, Fonts.ui(c));
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(22), 0, 0);
        content.addView(footer);
        return sv;
    }

    private View row(int icon, String title, String sub, final Runnable action) {
        LinearLayout card = Ui.row(c);
        card.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c), Ui.alpha(Palette.gold, 0.1f)));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        FrameLayout circle = new FrameLayout(c);
        circle.setBackground(Ui.bg(Palette.goldSoft, 13, c));
        android.widget.ImageView iv = Ui.icon(c, icon, Palette.goldDeep, 19);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(19), dp(19));
        ip.gravity = Gravity.CENTER;
        circle.addView(iv, ip);
        card.addView(circle, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(12), 0, 0, 0);
        texts.addView(Ui.title(c, title, 14.5f, Palette.text));
        texts.addView(Ui.t(c, sub, 11, Palette.textMuted, Fonts.ui(c)));
        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(Ui.icon(c, R.drawable.ic_chevron_left, Palette.textFaint, 16));
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        Ui.pressScale(card);
        return card;
    }
}
