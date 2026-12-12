package com.noor.app;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.TimeZone;

public class PrayerTimesScreen extends Screen {

    private double[] times;
    private Calendar cal;
    /** Last highlighted prayer, kept across screen builds so the bar can slide instead of jump. */
    private static int lastNextIdx = -1;

    public PrayerTimesScreen(MainActivity a) {
        super(a);
    }

    @Override
    protected View onCreate() {
        cal = Calendar.getInstance(TimeZone.getTimeZone(prefs.cityTz()));
        times = PrayerCalculator.computeFor(cal, prefs.cityLat(), prefs.cityLon(), prefs.cityTz(), prefs.method());

        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView sv = new ScrollView(c);
        sv.setBackgroundColor(Palette.bg);
        sv.setClipToPadding(false);
        sv.addView(root);

        LinearLayout bar = Ui.row(c);
        bar.setPadding(dp(14), dp(12), dp(14), dp(8));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);
        TextView title = Ui.title(c, "مواقيت الصلاة", 16, Palette.text);
        title.setPadding(dp(10), 0, 0, 0);
        bar.addView(title);
        root.addView(bar);

        LinearLayout content = Ui.col(c);
        content.setPadding(dp(18), dp(6), dp(18), dp(28));
        root.addView(content);

        // header card
        LinearLayout head = Ui.col(c);
        head.setBackground(Ui.gradient3(Palette.primary, Palette.primaryDeep, Palette.primary, 22, c));
        head.setPadding(dp(18), dp(18), dp(18), dp(18));
        head.addView(Ui.t(c, HijriDate.weekday(cal) + " · " + HijriDate.gregorian(cal), 11.5f, Ui.alpha(0xFFFFFFFF, 0.7f), Fonts.ui(c)));
        head.addView(Ui.title(c, HijriDate.fromGregorian(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)).format(), 17, 0xFFFBF7EC));
        LinearLayout locRow = Ui.row(c);
        locRow.setPadding(0, dp(10), 0, 0);
        locRow.addView(Ui.icon(c, R.drawable.ic_location, Palette.gold, 15));
        TextView loc = Ui.t(c, prefs.cityName() + " · " + PrayerCalculator.METHODS[prefs.method()], 11.5f, Ui.alpha(0xFFFFFFFF, 0.8f), Fonts.ui(c));
        loc.setPadding(dp(6), 0, 0, 0);
        locRow.addView(loc);
        head.addView(locRow);
        content.addView(head);
        content.addView(Ui.space(c, 14));

        int nextIdx = -1;
        double nowH = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0;
        for (int i = 0; i < times.length; i++) {
            if (times[i] > nowH) { nextIdx = i; break; }
        }

        final java.util.List<View> cells = new java.util.ArrayList<>();
        final java.util.List<View> his = new java.util.ArrayList<>();
        for (int i = 0; i < PrayerCalculator.NAMES.length; i++) {
            boolean next = i == nextIdx;
            // The gold "next prayer" bar is its own layer so it can fade and slide into place.
            FrameLayout cell = new FrameLayout(c);
            View base = new View(c);
            base.setBackground(Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c));
            cell.addView(base, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            View hi = new View(c);
            hi.setBackground(Ui.bg(Palette.goldSoft, 16, c));
            hi.setAlpha(0f);
            cell.addView(hi, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            LinearLayout row = Ui.row(c);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            cell.setLayoutParams(lp);

            row.addView(Ui.icon(c, i == 1 ? R.drawable.ic_sun : R.drawable.ic_moon, next ? Palette.goldDeep : Palette.textMuted, 18));
            TextView name = Ui.title(c, PrayerCalculator.NAMES[i], 14, Palette.text);
            name.setPadding(dp(10), 0, 0, 0);
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (next) {
                TextView badge = Ui.t(c, "القادمة", 9.5f, Palette.goldDeep, Fonts.uiBold(c));
                badge.setBackground(Ui.bg(Ui.alpha(Palette.gold, 0.18f), 8, c));
                badge.setPadding(dp(8), dp(3), dp(8), dp(3));
                row.addView(badge);
            }
            TextView time = Ui.t(c, PrayerCalculator.format(times[i]), 14.5f, next ? Palette.goldDeep : Palette.text, Fonts.uiBold(c));
            time.setPadding(dp(10), 0, 0, 0);
            row.addView(time);
            cell.addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            content.addView(cell);
            cells.add(cell);
            his.add(hi);
        }
        animateRows(cells, his, nextIdx);

        // method + city
        content.addView(Ui.space(c, 8));
        content.addView(actionRow("طريقة الحساب", PrayerCalculator.METHODS[prefs.method()], new Runnable() {
            @Override public void run() { chooseMethod(); }
        }));
        content.addView(actionRow("المدينة", prefs.cityName(), new Runnable() {
            @Override public void run() { chooseCity(); }
        }));
        content.addView(actionRow("استخدام موقعي الحالي", prefs.useGps() ? "مُفعّل" : "غير مُفعّل", new Runnable() {
            @Override public void run() { LocationHelper.requestGps(act, new LocationHelper.Callback() {
                @Override public void onLocation(double lat, double lon, String label) {
                    prefs.setGps(lat, lon, label);
                    Ui.toast(c, "تم تحديث الموقع: " + label);
                    act.pop();
                    act.push(new PrayerTimesScreen(act));
                }
                @Override public void onError(String message) { Ui.toast(c, message); }
            }); }
        }));

        TextView note = Ui.t(c, "الحساب يتم على الجهاز حسب إحداثيات المدينة وطريقة الحساب المختارة. الهيئة المصرية العامة للمساحة هي الافتراضية في مصر.",
                10.5f, Palette.textFaint, Fonts.ui(c));
        note.setPadding(0, dp(14), 0, 0);
        content.addView(note);
        return sv;
    }

    private View actionRow(String label, String value, final Runnable action) {
        LinearLayout row = Ui.row(c);
        row.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c), Ui.alpha(Palette.gold, 0.1f)));
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);
        row.addView(Ui.t(c, label, 13, Palette.textMuted, Fonts.ui(c)));
        TextView v = Ui.title(c, value, 12.5f, Palette.text);
        v.setGravity(Gravity.END);
        row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.icon(c, R.drawable.ic_chevron_left, Palette.textFaint, 15));
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        return row;
    }

    /** Rows slide in one after another (40ms apart, 380ms total), then the gold bar settles. */
    private void animateRows(final java.util.List<View> cells, final java.util.List<View> his, final int nextIdx) {
        if (cells.isEmpty()) return;
        cells.get(0).post(new Runnable() {
            @Override public void run() {
                final int step = 40, dur = 180;
                for (int i = 0; i < cells.size(); i++) {
                    View v = cells.get(i);
                    v.setAlpha(0f);
                    v.setTranslationY(dp(14));
                    v.animate().alpha(1f).translationY(0f).setStartDelay(i * step).setDuration(dur)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
                }
                if (nextIdx >= 0 && nextIdx < his.size()) {
                    final View h = his.get(nextIdx);
                    // Slide in from the side the previous highlight was on, so it reads as a move.
                    float from = (lastNextIdx >= 0 && lastNextIdx != nextIdx)
                            ? (nextIdx > lastNextIdx ? dp(10) : -dp(10)) : 0f;
                    h.setTranslationY(from);
                    h.setAlpha(0f);
                    h.animate().alpha(1f).translationY(0f)
                            .setStartDelay(nextIdx * step + 120).setDuration(280)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
                }
                lastNextIdx = nextIdx;
            }
        });
    }

    private void chooseMethod() {
        Ui.dialog(c).setTitle("طريقة حساب المواقيت")
                .setSingleChoiceItems(PrayerCalculator.METHODS, prefs.method(), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        prefs.setMethod(which);
                        d.dismiss();
                        Notifications.scheduleAll(c);
                        act.pop();
                        act.push(new PrayerTimesScreen(act));
                    }
                }).show();
    }

    private void chooseCity() {
        act.push(new CityPickerScreen(act, null, true));
    }
}
