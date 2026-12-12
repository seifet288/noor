package com.noor.app;

import android.animation.ValueAnimator;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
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
            "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"
    };

    private TextView countView, todayView, totalView, dhikrLabel;
    private LinearLayout chipsRow, targetRow;
    private RingView ring;
    private ValueAnimator arcAnim;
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
        LinearLayout topBar = Ui.row(c);
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        topBar.addView(back);
        topBar.addView(Ui.title(c, "السبحة", 22, Palette.text), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(topBar);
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
            // the Quran face draws the harakat where they belong; Tajawal shifts them
            TextView chip = Ui.t(c, DHIKR[i], 15, Palette.text, Fonts.quranBold(c));
            Ui.chipStyle(chip, on);
            chip.setPadding(dp(16), dp(8), dp(16), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(6);
            lp.rightMargin = dp(6);
            chip.setLayoutParams(lp);
            Ui.tapTarget(chip);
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

        // counter circle with the progress arc
        LinearLayout center = Ui.col(c);
        center.setGravity(Gravity.CENTER);
        center.setPadding(0, dp(16), 0, dp(6));
        FrameLayout circle = new FrameLayout(c);

        ring = new RingView(c);
        ring.setStrokeDp(9f);
        ring.setColors(Ui.alpha(Palette.gold, 0.16f), Palette.gold);
        ring.setProgress(progressOf(count));
        circle.addView(ring, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout disc = new FrameLayout(c);
        disc.setBackground(Ui.bgStroke(Palette.surface, 200, Palette.stroke, 1, c));
        FrameLayout.LayoutParams dp2 = new FrameLayout.LayoutParams(dp(210), dp(210));
        dp2.gravity = Gravity.CENTER;
        circle.addView(disc, dp2);

        LinearLayout inner = Ui.col(c);
        inner.setGravity(Gravity.CENTER);
        countView = Ui.t(c, String.valueOf(count), 58, Palette.text, Fonts.quranBold(c));
        countView.setGravity(Gravity.CENTER);
        TextView label = Ui.t(c, DHIKR[prefs.tasbihDhikr()], 17, Palette.gold, Fonts.quranBold(c));
        label.setGravity(Gravity.CENTER);
        dhikrLabel = label;
        TextView hint = Ui.t(c, "اضغط للتسبيح", 10.5f, Palette.textMuted, Fonts.ui(c));
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(8), 0, 0);
        inner.addView(countView);
        inner.addView(label);
        inner.addView(hint);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ip.gravity = Gravity.CENTER;
        circle.addView(inner, ip);

        Ui.tapTarget(circle);

        circle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                count++;
                prefs.setTasbihCount(count);
                prefs.setTasbihTotal(prefs.tasbihTotal() + 1);
                prefs.setTasbihToday(prefs.tasbihToday() + 1);
                animateNumber(count);
                animateArc();
                updateStats();
                if (prefs.vibration()) v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                v.animate().cancel();
                v.setScaleX(0.97f);
                v.setScaleY(0.97f);
                v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
                int target = prefs.tasbihTarget();
                if (target > 0 && count % target == 0) {
                    Ui.toast(c, "كمّلت " + target + " تسبيحة");
                    if (ring != null) ring.pulse();
                }
            }
        });
        center.addView(circle, new LinearLayout.LayoutParams(dp(240), dp(240)));
        root.addView(center);

        // target chips: 33 / 99 / open
        targetRow = Ui.row(c);
        targetRow.setGravity(Gravity.CENTER);
        targetRow.setPadding(dp(18), dp(2), dp(18), dp(8));
        addTargetChip(33, "33");
        addTargetChip(99, "99");
        addTargetChip(0, "مفتوح");
        root.addView(targetRow);

        // stats
        LinearLayout stats = Ui.row(c);
        stats.setPadding(dp(18), dp(8), dp(18), dp(4));
        LinearLayout todayBox = (LinearLayout) statBox("اليوم", String.valueOf(prefs.tasbihToday()), true);
        todayView = (TextView) todayBox.getChildAt(0);
        stats.addView(todayBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sp.rightMargin = dp(10);
        LinearLayout totalBox = (LinearLayout) statBox("الإجمالي", String.valueOf(prefs.tasbihTotal()), false);
        totalView = (TextView) totalBox.getChildAt(0);
        stats.addView(totalBox, sp);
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
        Ui.tapTarget(reset);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.dialog(c).setTitle("تصفير العداد؟")
                        .setMessage("هيبدأ العدد من صفر، لكن إحصائيات اليوم والإجمالي تفضل زي ما هي.")
                        .setPositiveButton("صفّر", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                prefs.setTasbihCount(0);
                                // read back what was actually stored, so the screen can never show
                                // a number the app did not save
                                count = prefs.tasbihCount();
                                refreshAll();
                            }
                        }).setNegativeButton("إلغاء", null).show();
            }
        });
        root.addView(reset);
        return sv;
    }

    private void addTargetChip(final int value, String label) {
        final TextView chip = Ui.t(c, label, 12.5f, Palette.text, Fonts.uiBold(c));
        Ui.chipStyle(chip, prefs.tasbihTarget() == value);
        chip.setPadding(dp(18), dp(8), dp(18), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(6);
        lp.rightMargin = dp(6);
        chip.setLayoutParams(lp);
        Ui.tapTarget(chip);
        chip.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.setTasbihTarget(value);
                styleTargets();
                if (ring != null) ring.setProgress(progressOf(count));
                v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            }
        });
        targetRow.addView(chip);
    }

    private void styleTargets() {
        if (targetRow == null) return;
        int[] values = {33, 99, 0};
        for (int i = 0; i < targetRow.getChildCount() && i < values.length; i++) {
            TextView chip = (TextView) targetRow.getChildAt(i);
            Ui.chipStyle(chip, prefs.tasbihTarget() == values[i]);
        }
    }

    private float progressOf(int value) {
        int target = prefs.tasbihTarget();
        if (target <= 0) return 0f;
        return (value % target) / (float) target;
    }

    /** Old number rises and fades, the new one comes up from below - 200 ms in total. */
    private void animateNumber(final int value) {
        if (countView == null) return;
        final String next = String.valueOf(value);
        countView.animate().cancel();
        countView.setAlpha(1f);
        countView.setTranslationY(0f);
        countView.setText(String.valueOf(Math.max(0, value - 1)));
        countView.animate().translationY(-dp(26)).alpha(0f).setDuration(90)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        if (countView == null) return;
                        countView.setText(next);
                        countView.setTranslationY(dp(26));
                        countView.animate().translationY(0f).alpha(1f).setDuration(110)
                                .setInterpolator(new DecelerateInterpolator()).start();
                    }
                }).start();
    }

    /** The arc fills with the same easing instead of jumping. */
    private void animateArc() {
        if (ring == null) return;
        float to = progressOf(count);
        if (arcAnim != null) arcAnim.cancel();
        final float from = ring.getProgress();
        // a completed cycle wraps back to zero: draw the refill rather than an empty jump
        arcAnim = ValueAnimator.ofFloat(from, to);
        arcAnim.setDuration(200);
        arcAnim.setInterpolator(new DecelerateInterpolator());
        arcAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                if (ring != null) ring.setProgress((Float) a.getAnimatedValue());
            }
        });
        arcAnim.start();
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

    /** Re-draws every counter on this screen from what is stored. */
    private void refreshAll() {
        if (countView != null) {
            countView.animate().cancel();
            countView.setAlpha(1f);
            countView.setTranslationY(0f);
            countView.setText(String.valueOf(count));
        }
        if (ring != null) {
            if (arcAnim != null) arcAnim.cancel();
            ring.setProgress(progressOf(count));
        }
        if (todayView != null) todayView.setText(String.valueOf(prefs.tasbihToday()));
        if (totalView != null) totalView.setText(String.valueOf(prefs.tasbihTotal()));
    }

    private void updateStats() {
        if (todayView != null) todayView.setText(String.valueOf(prefs.tasbihToday()));
        if (totalView != null) totalView.setText(String.valueOf(prefs.tasbihTotal()));
    }
}
