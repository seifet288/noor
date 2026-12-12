package com.noor.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

public class FastingScreen extends Screen {

    private final TimeZone tz = TimeZone.getTimeZone(App.I.prefs.cityTz());

    public FastingScreen(MainActivity a) {
        super(a);
    }

    @Override public int tab() { return 5; }

    @Override
    protected View onCreate() {
        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView sv = new ScrollView(c);
        sv.setBackgroundColor(Palette.bg);
        sv.setClipToPadding(false);
        sv.addView(root);

        LinearLayout header = Ui.row(c);
        header.setPadding(dp(18), dp(14), dp(18), dp(10));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        header.addView(back);
        LinearLayout titles = Ui.col(c);
        titles.setPadding(dp(10), 0, 0, 0);
        titles.addView(Ui.title(c, "الصيام", 22, Palette.text));
        titles.addView(Ui.t(c, "أيام الصيام في السنة الهجرية", 11.5f, Palette.textMuted, Fonts.ui(c)));
        header.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(header);

        LinearLayout content = Ui.col(c);
        content.setPadding(dp(18), 0, dp(18), dp(28));
        root.addView(content);

        content.addView(reminderCard());

        // today's hijri date
        int[] h = FastingRepo.hijriOf(System.currentTimeMillis(), tz);
        TextView todayCard = Ui.t(c, "النهارده " + h[2] + " " + HijriDate.MONTHS[h[1] - 1] + " " + h[0] + " هـ",
                12f, Palette.textMuted, Fonts.ui(c));
        todayCard.setGravity(Gravity.CENTER);
        todayCard.setBackground(Ui.bg(Palette.goldSoft, 14, c));
        todayCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = dp(10);
        tp.bottomMargin = dp(14);
        todayCard.setLayoutParams(tp);
        content.addView(todayCard);

        content.addView(sectionTitle("الجاي"));
        List<FastingRepo.Day> next = FastingRepo.upcoming(tz, 8);
        if (next.isEmpty()) {
            content.addView(Ui.t(c, "مفيش أيام صيام قريبة", 12, Palette.textMuted, Fonts.ui(c)));
        }
        for (FastingRepo.Day d : next) {
            content.addView(dayRow(d, true));
        }

        content.addView(sectionTitle("الاثنين والخميس"));
        LinearLayout mt = Ui.col(c);
        mt.setBackground(Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c));
        mt.setPadding(dp(12), dp(6), dp(12), dp(6));
        for (FastingRepo.Day d : FastingRepo.monThu(tz, 6)) {
            mt.addView(dayRow(d, false));
        }
        content.addView(mt);

        content.addView(sectionTitle("السنة الهجرية"));
        int hy = FastingRepo.hijriYearNow(tz);
        List<FastingRepo.Day> year = FastingRepo.yearDays(hy, tz);
        int month = -1;
        LinearLayout box = null;
        for (FastingRepo.Day d : year) {
            if (d.hm != month) {
                month = d.hm;
                content.addView(monthHeader(HijriDate.MONTHS[month - 1] + " " + hy));
                box = Ui.col(c);
                box.setBackground(Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c));
                box.setPadding(dp(12), dp(6), dp(12), dp(6));
                content.addView(box);
            }
            if (box != null) box.addView(dayRow(d, false));
        }

        TextView note = Ui.t(c, "التواريخ حسب تقويم أم القرى (اللي بتستخدمه السعودية). الصيام الفعلي بيثبت برؤية الهلال، فممكن يختلف يوم في بلدك. ويوم عرفة بيتبع وقفة الحج، وممكن يختلف عن تقويمك بيوم. الست من شوال مش لازم يكونوا ورا بعض، تقدر تصومهم أي ٦ أيام في الشهر.",
                10.5f, Palette.textFaint, Fonts.ui(c));
        note.setPadding(0, dp(16), 0, 0);
        content.addView(note);
        return sv;
    }

    private View reminderCard() {
        LinearLayout card = Ui.row(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout texts = Ui.col(c);
        texts.addView(Ui.title(c, "تذكير قبل اليوم بيوم", 13, Palette.text));
        texts.addView(Ui.t(c, "إشعار الساعة 8 بالليل لو بكره صيام", 10.5f, Palette.textMuted, Fonts.ui(c)));
        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final Switch sw = new Switch(c);
        sw.setChecked(prefs.fastingNotif());
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                prefs.setFastingNotif(on);
                Notifications.scheduleFasting(c);
                Ui.toast(c, on ? "التذكير شغال" : "التذكير اتوقف");
            }
        });
        card.addView(sw);
        return card;
    }

    private View sectionTitle(String s) {
        TextView t = Ui.title(c, s, 14, Palette.gold);
        t.setPadding(dp(2), dp(18), dp(2), dp(8));
        return t;
    }

    private View monthHeader(String s) {
        TextView t = Ui.title(c, s, 12.5f, Palette.text);
        t.setPadding(dp(4), dp(14), dp(4), dp(6));
        return t;
    }

    private View dayRow(FastingRepo.Day d, boolean card) {
        LinearLayout row = Ui.row(c);
        row.setPadding(dp(4), dp(9), dp(4), dp(9));
        if (card) {
            row.setBackground(Ui.bgStroke(Palette.surface, 14, Palette.stroke, 1, c));
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            row.setLayoutParams(lp);
        }
        LinearLayout texts = Ui.col(c);
        texts.addView(Ui.title(c, d.title, 13, Palette.text));
        texts.addView(Ui.t(c, d.hd + " " + HijriDate.MONTHS[d.hm - 1] + " — " + FastingRepo.weekdayLabel(d.millis, tz),
                10.5f, Palette.textMuted, Fonts.ui(c)));
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView g = Ui.t(c, FastingRepo.gregorianLabel(d.millis, tz), 10.5f, Palette.goldDeep, Fonts.ui(c));
        g.setGravity(Gravity.END);
        row.addView(g);
        return row;
    }
}
