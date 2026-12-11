package com.noor.app;

import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;

public class TasbihScreen extends Screen {

    private static final String[] DHIKR = {
            "سُبْحَانَ اللَّهِ",
            "الْحَمْدُ لِلَّهِ",
            "اللَّهُ أَكْبَرُ",
            "لَا إِلَهَ إِلَّا اللَّهُ",
            "أَسْتَغْفِرُ اللَّهَ",
            "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"
    };

    private TextView countView, todayView, totalView, dhikrLabel;
    private LinearLayout chipsRow;
    private int count;

    public TasbihScreen(MainActivity a) {
        super(a);
    }

    private String todayKey() {
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-" + c.get(Calendar.DAY_OF_MONTH);
    }

    @Override
    protected View onCreate() {
        if (!todayKey().equals(prefs.tasbihDay())) {
            prefs.setTasbihDay(todayKey());
            prefs.setTasbihToday(0);
            prefs.setTasbihCount(0);
        }
        count = prefs.tasbihCount();

        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView sv = new ScrollView(c);
        sv.setBackgroundColor(Palette.bg);
        sv.addView(root);

        LinearLayout header = Ui.col(c);
        header.setPadding(dp(18), dp(14), dp(18), dp(4));
        header.addView(Ui.title(c, "المسبحة", 22, Palette.text));
        header.addView(Ui.t(c, "سبّح وعُدّ — يُحفظ العدد تلقائيًا", 11.5f, Palette.textMuted, Fonts.ui(c)));
        root.addView(header);

        // dhikr chips
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        final LinearLayout chips = Ui.row(c);
        chipsRow = chips;
        chips.setPadding(dp(18), dp(14), dp(18), dp(6));
        for (int i = 0; i < DHIKR.length; i++) {
            final int idx = i;
            boolean on = i == prefs.tasbihDhikr();
            TextView chip = Ui.t(c, DHIKR[i], 12.5f, Palette.text, Fonts.ui(c));
            Ui.chipStyle(chip, on);
            chip.setPadding(dp(16), dp(9), dp(16), dp(9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(6);
            lp.rightMargin = dp(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.setTasbihDhikr(idx);
                    if (dhikrLabel != null) dhikrLabel.setText(DHIKR[idx]);
                    styleChips();
                    v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                }
            });
            chips.addView(chip);
        }
        hs.addView(chips);
        root.addView(hs);

        // counter circle
        LinearLayout center = Ui.col(c);
        center.setGravity(Gravity.CENTER);
        center.setPadding(0, dp(18), 0, dp(10));
        FrameLayout circle = new FrameLayout(c);
        circle.setBackground(Ui.gradient3(Palette.primary, Palette.primaryDeep, Palette.primary, 130, c));
        circle.setElevation(Ui.dpf(c, 6));

        LinearLayout inner = Ui.col(c);
        inner.setGravity(Gravity.CENTER);
        countView = Ui.t(c, String.valueOf(count), 52, 0xFFFBF7EC, Fonts.quranBold(c));
        countView.setGravity(Gravity.CENTER);
        TextView label = Ui.t(c, DHIKR[prefs.tasbihDhikr()], 13, Ui.alpha(0xFFFFFFFF, 0.8f), Fonts.ui(c));
        label.setGravity(Gravity.CENTER);
        dhikrLabel = label;
        TextView hint = Ui.t(c, "اضغط للتسبيح", 10.5f, Ui.alpha(0xFFFFFFFF, 0.45f), Fonts.ui(c));
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(6), 0, 0);
        inner.addView(countView);
        inner.addView(label);
        inner.addView(hint);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ip.gravity = Gravity.CENTER;
        circle.addView(inner, ip);

        circle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                count++;
                prefs.setTasbihCount(count);
                prefs.setTasbihTotal(prefs.tasbihTotal() + 1);
                prefs.setTasbihToday(prefs.tasbihToday() + 1);
                update();
                if (prefs.vibration()) v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                // every tap: the bead circle presses in and springs back, the number pops
                v.animate().cancel();
                v.setScaleX(0.94f);
                v.setScaleY(0.94f);
                v.animate().scaleX(1.02f).scaleY(1.02f).setDuration(110).start();
                v.animate().scaleX(1f).scaleY(1f).setStartDelay(110).setDuration(130).start();
                if (countView != null) {
                    countView.animate().cancel();
                    countView.setScaleX(1.16f);
                    countView.setScaleY(1.16f);
                    countView.setTextColor(Palette.gold);
                    countView.animate().scaleX(1f).scaleY(1f).setDuration(190).start();
                    countView.postDelayed(new Runnable() {
                        @Override public void run() { if (countView != null) countView.setTextColor(0xFFFBF7EC); }
                    }, 260);
                }
                if (count % 33 == 0) Ui.toast(c, "بلغت " + count + " تسبيحة");
            }
        });
        center.addView(circle, new LinearLayout.LayoutParams(dp(224), dp(224)));
        root.addView(center);

        // stats
        LinearLayout stats = Ui.row(c);
        stats.setPadding(dp(18), dp(8), dp(18), dp(4));
        stats.addView(statBox("اليوم", String.valueOf(prefs.tasbihToday()), true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sp.rightMargin = dp(10);
        stats.addView(statBox("الإجمالي", String.valueOf(prefs.tasbihTotal()), false), sp);
        root.addView(stats);

        TextView reset = Ui.title(c, "تصفير العداد", 13, Palette.text);
        reset.setGravity(Gravity.CENTER);
        reset.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c), Ui.alpha(Palette.gold, 0.15f)));
        reset.setPadding(0, dp(14), 0, dp(14));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.leftMargin = dp(18);
        rp.rightMargin = dp(18);
        rp.topMargin = dp(12);
        rp.bottomMargin = dp(28);
        reset.setLayoutParams(rp);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.dialog(c).setTitle("تصفير العداد؟")
                        .setMessage("هيبدأ العدد من صفر، لكن إحصائيات اليوم والإجمالي تفضل زي ما هي.")
                        .setPositiveButton("صفّر", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                count = 0;
                                prefs.setTasbihCount(0);
                                update();
                            }
                        }).setNegativeButton("إلغاء", null).show();
            }
        });
        root.addView(reset);
        return sv;
    }

    private View statBox(String label, String value, boolean first) {
        LinearLayout box = Ui.col(c);
        box.setBackground(Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c));
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setGravity(Gravity.CENTER);
        box.addView(Ui.title(c, value, 18, Palette.goldDeep));
        box.addView(Ui.t(c, label, 10.5f, Palette.textMuted, Fonts.ui(c)));
        return box;
    }

    private void styleChips() {
        if (chipsRow == null) return;
        for (int i = 0; i < chipsRow.getChildCount(); i++) {
            TextView chip = (TextView) chipsRow.getChildAt(i);
            boolean on = i == prefs.tasbihDhikr();
            Ui.chipStyle(chip, on);
        }
    }

    private void update() {
        if (countView != null) countView.setText(String.valueOf(count));
    }
}
