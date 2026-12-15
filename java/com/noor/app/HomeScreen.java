package com.noor.app;

import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;

import java.util.Calendar;
import java.util.TimeZone;

public class HomeScreen extends Screen {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView countdownText;
    private android.text.TextPaint countPaint;
    private RingView ring;
    private TextView nextName, nextTime;
    private double[] times;
    private int nextIdx = 0;
    private long nextMillis = 0;
    /** -1 = follow the next prayer automatically; otherwise the prayer the user tapped. */
    private int selectedIdx = -1;
    private int targetIdx = 0;
    private long targetMillis = 0;
    private boolean targetTomorrow = false;
    private Calendar targetBase;
    private LinearLayout[] cells;
    private TextView[] cellNames;
    private TextView[] cellTimes;
    private boolean nextTomorrow = false;
    private String nextTimeStr = "";
    private boolean running;
    private String cityKey;
    /** The day these times were worked out for; when it stops matching, the screen is rebuilt. */
    private String shownDay;
    private long prevMillis;
    private TextView ayahBody, ayahSrc;
    private android.widget.ImageView ayahFav;
    private int ayahS = 1, ayahN = 1;
    private String ayahKey = "";
    private String ayahDayShown = "";
    /** The slot the update card lives in; filled or emptied whenever the check result changes. */
    private LinearLayout updateSlot;
    private final Runnable updateListener = new Runnable() {
        @Override public void run() { refreshUpdateSlot(); }
    };

    public HomeScreen(MainActivity a) {
        super(a);
    }

    @Override public int tab() { return 0; }

    private Calendar nowCal() {
        return Calendar.getInstance(TimeZone.getTimeZone(prefs.cityTz()));
    }

    private double nowHours(Calendar cal) {
        return cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0;
    }

    private static final int[] PRAYER_IDX = {0, 2, 3, 4, 5};

    @Override
    protected View onCreate() {
        Calendar cal = nowCal();
        times = PrayerCalculator.computeFor(cal, prefs.cityLat(), prefs.cityLon(), prefs.cityTz(), prefs.method());
        shownDay = DayChange.now(prefs.cityTz());
        cityKey = citySignature();

        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView sv = new ScrollView(c);
        sv.setBackgroundColor(Palette.bg);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        sv.addView(root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(buildHero(cal));

        LinearLayout content = Ui.col(c);
        content.setClipChildren(false);
        content.setClipToPadding(false);
        content.setPadding(dp(18), 0, dp(18), dp(28));
        root.setClipChildren(false);
        sv.setClipChildren(false);
        root.addView(content);

        content.addView(buildNextPrayerCard());
        content.addView(Ui.space(c, 14));
        content.addView(buildPrayerStrip());
        updateSlot = Ui.col(c);
        content.addView(updateSlot);
        refreshUpdateSlot();
        content.addView(Ui.space(c, 22));
        content.addView(sectionTitle("أقسام سريعة"));
        content.addView(Ui.space(c, 12));
        content.addView(buildQiblaCard());
        content.addView(Ui.space(c, 10));
        content.addView(buildShortcuts());
        content.addView(Ui.space(c, 22));
        content.addView(buildAyahCard());
        content.addView(Ui.space(c, 16));
        content.addView(buildSalawatCard());
        content.addView(Ui.space(c, 16));
        content.addView(buildAdhkarCard());
        content.addView(Ui.space(c, 22));
        content.addView(buildFooter());

        startTicker();
        return sv;
    }

    private View buildHero(Calendar cal) {
        FrameLayout hero = new FrameLayout(c);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(238));
        hero.setLayoutParams(hp);
        View bg = new View(c);
        bg.setBackgroundResource(R.drawable.hero_bg);
        hero.addView(bg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout inner = Ui.col(c);
        inner.setPadding(dp(22), dp(22), dp(22), dp(58));
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hero.addView(inner, ip);

        LinearLayout logoRow = Ui.row(c);
        logoRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout mark = new FrameLayout(c);
        mark.setBackground(Ui.bg(Ui.alpha(0xFFFFFFFF, 0.10f), 14, c));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(40), dp(40));
        mark.setLayoutParams(mp);
        android.widget.ImageView crest = Ui.icon(c, R.drawable.ic_crescent_logo, Palette.gold, 22);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(22), dp(22));
        cp.gravity = Gravity.CENTER;
        mark.addView(crest, cp);
        logoRow.addView(mark);

        LinearLayout nameCol = Ui.col(c);
        nameCol.setPadding(dp(10), 0, 0, 0);
        TextView name = Ui.title(c, "نور", 21, 0xFFFBF7EC);
        TextView latin = Ui.t(c, "N O O R", 9.5f, Palette.gold, Fonts.ui(c));
        latin.setLetterSpacing(0.18f);
        nameCol.addView(name);
        nameCol.addView(latin);
        logoRow.addView(nameCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView hijriBadge = Ui.t(c, HijriDate.fromGregorian(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)).format(), 11.5f, 0xFFF0E4C4, Fonts.ui(c));
        hijriBadge.setBackground(Ui.bg(Ui.alpha(0xFFC9A227, 0.18f), 12, c));
        hijriBadge.setPadding(dp(10), dp(5), dp(10), dp(5));
        logoRow.addView(hijriBadge);

        // Two quick switches in one small cluster: tap sound and light/dark. Both write the
        // same settings the Settings screen reads, so the two can never disagree.
        LinearLayout quick = new LinearLayout(c);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        quick.setGravity(Gravity.CENTER_VERTICAL);
        quick.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        quick.addView(soundToggle(), new LinearLayout.LayoutParams(dp(48), dp(48)));
        Space gap = new Space(c);
        quick.addView(gap, new LinearLayout.LayoutParams(dp(18), dp(1)));
        quick.addView(themeToggle(), new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        qLp.setMarginStart(dp(16));
        logoRow.addView(quick, qLp);

        inner.addView(logoRow);

        inner.addView(Ui.space(c, 22));

        int hour = cal.get(Calendar.HOUR_OF_DAY);
        String greeting = hour < 12 ? "صباح النور" : (hour < 17 ? "طاب نهارك" : "مساء النور");
        TextView greet = Ui.t(c, greeting, 13, Ui.alpha(0xFFFFFFFF, 0.72f), Fonts.ui(c));
        inner.addView(greet);
        TextView salaam = Ui.title(c, "السلام عليكم ورحمة الله", 19, 0xFFFBF7EC);
        salaam.setPadding(0, dp(2), 0, 0);
        inner.addView(salaam);
        TextView greg = Ui.t(c, HijriDate.weekday(cal) + " " + HijriDate.gregorian(cal) + " · " + prefs.cityName(),
                12, Ui.alpha(0xFFFFFFFF, 0.62f), Fonts.ui(c));
        greg.setPadding(0, dp(6), 0, 0);
        inner.addView(greg);
        return hero;
    }

    /** Speaker icon: gold when the tap sound is on, struck through when it is off. */
    private android.widget.ImageView soundToggle() {
        final android.widget.ImageView btn = Ui.icon(c,
                prefs.touchSound() ? R.drawable.ic_volume : R.drawable.ic_volume_off,
                prefs.touchSound() ? Palette.gold : Ui.alpha(0xFFFFFFFF, 0.55f), 24);
        // A circle drawn once, with a 1dp edge so the two switches never read as one blob,
        // and the ripple clipped to that same circle.
        btn.setBackground(Ui.rippleDrawable(c,
                Ui.bgStroke(Ui.alpha(0xFFFFFFFF, 0.10f), 24, Ui.alpha(0xFFFFFFFF, 0.22f), 1, c),
                Ui.alpha(0xFFC9A227, 0.22f)));
        btn.setPadding(dp(13), dp(13), dp(13), dp(13));
        Ui.tapTarget(btn);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean on = !prefs.touchSound();
                prefs.setTouchSound(on);
                btn.setImageResource(on ? R.drawable.ic_volume : R.drawable.ic_volume_off);
                btn.setColorFilter(on ? Palette.gold : Ui.alpha(0xFFFFFFFF, 0.55f));
                Ui.bounce(btn);
                Ui.toast(c, on ? "صوت النقر اتفتح" : "صوت النقر اتقفل");
            }
        });
        return btn;
    }

    /** Sun when the theme is dark (tap goes light), moon when it is light. */
    private android.widget.ImageView themeToggle() {
        final boolean dark = prefs.isDarkMode(c);
        final android.widget.ImageView btn = Ui.icon(c,
                dark ? R.drawable.ic_sun : R.drawable.ic_moon,
                dark ? Palette.gold : Palette.goldDeep, 24);
        // Same circle, same 1dp edge, so the pair stays visually separate.
        btn.setBackground(Ui.rippleDrawable(c,
                Ui.bgStroke(Ui.alpha(0xFFFFFFFF, 0.10f), 24, Ui.alpha(0xFFFFFFFF, 0.22f), 1, c),
                Ui.alpha(0xFFC9A227, 0.22f)));
        btn.setPadding(dp(13), dp(13), dp(13), dp(13));
        Ui.tapTarget(btn);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean goLight = prefs.isDarkMode(c);
                prefs.setThemeMode(goLight ? 1 : 2);
                Ui.toast(c, goLight ? "الوضع الفاتح" : "الوضع الغامق");
                act.refreshTheme();
            }
        });
        return btn;
    }

    private long epochFor(Calendar day, double hours) {
        Calendar d = (Calendar) day.clone();
        d.set(Calendar.HOUR_OF_DAY, 0);
        d.set(Calendar.MINUTE, 0);
        d.set(Calendar.SECOND, 0);
        d.set(Calendar.MILLISECOND, 0);
        return d.getTimeInMillis() + Math.round(hours * 3600000.0);
    }

    /**
     * Picks the next prayer and keeps name, time and countdown in one object so
     * they can never disagree. After Isha the next prayer is tomorrow's Fajr.
     */
    private void computeNext() {
        Calendar cal = nowCal();
        double now = nowHours(cal);
        int idx = -1;
        double best = Double.MAX_VALUE;
        for (int i : PRAYER_IDX) {
            if (times[i] > now && times[i] - now < best) {
                best = times[i] - now;
                idx = i;
            }
        }
        if (idx >= 0) {
            nextIdx = idx;
            nextTomorrow = false;
            nextMillis = epochFor(cal, times[idx]);
            nextTimeStr = PrayerCalculator.format(times[idx]);
        } else {
            Calendar tm = (Calendar) cal.clone();
            tm.add(Calendar.DAY_OF_YEAR, 1);
            double[] t = PrayerCalculator.computeFor(tm, prefs.cityLat(), prefs.cityLon(), prefs.cityTz(), prefs.method());
            nextIdx = 0;
            nextTomorrow = true;
            nextMillis = epochFor(tm, t[0]);
            nextTimeStr = PrayerCalculator.format(t[0]) + " · غدًا";
        }
        if (nextName != null) nextName.setText(PrayerCalculator.NAMES[nextIdx]);
        if (nextTime != null) nextTime.setText(nextTimeStr);
    }

    /** The prayer the card shows: the user's pick, or the next one when nothing is picked. */
    private void computeTarget() {
        Calendar cal = nowCal();
        Calendar tm = (Calendar) cal.clone();
        tm.add(Calendar.DAY_OF_YEAR, 1);
        double[] tt = PrayerCalculator.computeFor(tm, prefs.cityLat(), prefs.cityLon(), prefs.cityTz(), prefs.method());
        Calendar yd = (Calendar) cal.clone();
        yd.add(Calendar.DAY_OF_YEAR, -1);
        double[] yt = PrayerCalculator.computeFor(yd, prefs.cityLat(), prefs.cityLon(), prefs.cityTz(), prefs.method());
        PrayerSelect.Target t = PrayerSelect.target(selectedIdx, times, tt, yt, cal);
        targetIdx = t.idx;
        targetMillis = t.millis;
        targetTomorrow = t.tomorrow;
        prevMillis = t.previousMillis;
        targetBase = (Calendar) cal.clone();
        if (t.tomorrow) targetBase.add(Calendar.DAY_OF_YEAR, 1);
        nextIdx = t.idx;
        nextTomorrow = t.tomorrow;
        nextMillis = t.millis;
        nextTimeStr = t.timeLabel;
        if (nextName != null) nextName.setText(PrayerCalculator.NAMES[targetIdx]);
        if (nextTime != null) nextTime.setText(nextTimeStr);
    }

    /** Previous prayer before the target, used for the ring's elapsed fraction. */
    private long previousMillis() {
        return prevMillis;
    }

    private void selectPrayer(int idx) {
        selectedIdx = idx;
        computeTarget();
        styleStrip();
        updateCountdown();
    }

    private View buildNextPrayerCard() {
        computeNext();
        computeTarget();
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 24, Palette.stroke, 1, c));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setElevation(Ui.dpf(c, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(-42);
        card.setLayoutParams(lp);

        LinearLayout row = Ui.row(c);
        LinearLayout col = Ui.col(c);
        TextView label = Ui.t(c, "الصلاة القادمة", 11.5f, Palette.textMuted, Fonts.ui(c));
        nextName = Ui.title(c, PrayerCalculator.NAMES[nextIdx], 21, Palette.text);
        nextTime = Ui.t(c, nextTimeStr, 15, Palette.gold, Fonts.uiBold(c));
        nextTime.setSingleLine(true);
        col.addView(label);
        col.addView(nextName);
        col.addView(nextTime);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout ringBox = new FrameLayout(c);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(dp(104), dp(104));
        rp.leftMargin = dp(10);
        // The time is drawn inside the ring, so nothing in this box may clip it.
        ringBox.setClipChildren(false);
        ringBox.setClipToPadding(false);
        ring = new RingView(c);
        ringBox.addView(ring, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // "متبقي" rides above the exact centre; the time itself sits dead centre in the ring.
        TextView remain = Ui.t(c, "متبقي", 8.5f, Palette.textMuted, Fonts.ui(c));
        remain.setGravity(Gravity.CENTER);
        remain.setIncludeFontPadding(false);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.gravity = Gravity.CENTER;
        ringBox.addView(remain, rlp);
        remain.setTranslationY(-dp(17));

        countdownText = Ui.title(c, "00:00:00", 11f, Palette.text);
        countdownText.setGravity(Gravity.CENTER);
        countdownText.setIncludeFontPadding(false);
        countdownText.setSingleLine(true);
        countdownText.setEllipsize(null);
        countdownText.setMaxLines(1);
        countdownText.setHorizontallyScrolling(true);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.CENTER;
        ringBox.addView(countdownText, tlp);
        countdownText.setTranslationY(dp(4));
        row.addView(ringBox, rp);
        card.addView(row);

        Ui.tapTarget(card);

        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new PrayerTimesScreen(act)); }
        });
        Ui.pressScale(card);
        updateCountdown();
        return card;
    }

    private View buildPrayerStrip() {
        LinearLayout strip = Ui.row(c);
        strip.setBackground(Ui.bgStroke(Palette.surface, 20, Palette.stroke, 1, c));
        strip.setPadding(dp(6), dp(12), dp(6), dp(12));
        int n = PrayerCalculator.NAMES.length;
        cells = new LinearLayout[n];
        cellNames = new TextView[n];
        cellTimes = new TextView[n];
        for (int i = 0; i < n; i++) {
            LinearLayout cell = Ui.col(c);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(0, dp(6), 0, dp(6));
            TextView nm = Ui.t(c, PrayerCalculator.NAMES[i], 10.5f, Palette.textMuted, Fonts.ui(c));
            nm.setGravity(Gravity.CENTER);
            TextView tm = Ui.t(c, PrayerCalculator.format24(times[i]), 12, Palette.text, Fonts.uiBold(c));
            tm.setGravity(Gravity.CENTER);
            cell.addView(nm);
            cell.addView(tm);
            cells[i] = cell;
            cellNames[i] = nm;
            cellTimes[i] = tm;
            final int idx = i;
            Ui.tapTarget(cell);
            cell.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Ui.bounce(v);
                    selectPrayer(idx);
                }
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            strip.addView(cell, cp);
        }
        styleStrip();
        return strip;
    }

    /** Highlights the selected prayer, or the next one when nothing is selected. */
    private void styleStrip() {
        if (cells == null) return;
        int active = selectedIdx >= 0 ? selectedIdx : targetIdx;
        for (int i = 0; i < cells.length; i++) {
            boolean on = i == active;
            cells[i].setBackground(on ? Ui.bg(Palette.goldSoft, 14, c) : null);
            if (cellNames[i] != null) cellNames[i].setTextColor(on ? Palette.goldDeep : Palette.textMuted);
            if (cellTimes[i] != null) cellTimes[i].setTextColor(on ? Palette.text : Palette.textMuted);
        }
    }

    private View sectionTitle(String s) {
        LinearLayout row = Ui.row(c);
        View bar = new View(c);
        bar.setBackground(Ui.bg(Palette.gold, 2, c));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(3), dp(16));
        bp.leftMargin = 0;
        row.addView(bar, bp);
        TextView t = Ui.title(c, s, 15, Palette.text);
        t.setPadding(dp(8), 0, 0, 0);
        row.addView(t);
        return row;
    }

    private View shortcut(int icon, String title, String sub, final Runnable action) {
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c), Ui.alpha(Palette.gold, 0.12f)));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout top = Ui.row(c);
        FrameLayout circle = new FrameLayout(c);
        circle.setBackground(Ui.bg(Palette.goldSoft, 12, c));
        android.widget.ImageView iv = Ui.icon(c, icon, Palette.goldDeep, 18);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(18), dp(18));
        ip.gravity = Gravity.CENTER;
        circle.addView(iv, ip);
        top.addView(circle, new LinearLayout.LayoutParams(dp(34), dp(34)));
        card.addView(top);
        TextView t = Ui.title(c, title, 13.5f, Palette.text);
        t.setPadding(0, dp(10), 0, 0);
        card.addView(t);
        TextView s = Ui.t(c, sub, 11, Palette.textMuted, Fonts.ui(c));
        s.setPadding(0, dp(2), 0, 0);
        card.addView(s);
        Ui.tapTarget(card);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        Ui.pressScale(card);
        return card;
    }

    /** The qibla card: a small compass arrow, the bearing in degrees, and a tap to the page. */
    private View buildQiblaCard() {
        double bearing = Qibla.bearing(prefs.cityLat(), prefs.cityLon());
        LinearLayout card = Ui.row(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setGravity(Gravity.CENTER_VERTICAL);

        QiblaMini mini = new QiblaMini(c);
        mini.setBearing(bearing - 40);
        mini.animateTo(bearing);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(46), dp(46));
        mp.leftMargin = dp(4);
        card.addView(mini, mp);

        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(14), 0, 0, 0);
        texts.addView(Ui.title(c, "القبلة", 14, Palette.text));
        texts.addView(Ui.t(c, Math.round(bearing) + "° · " + prefs.cityName(), 10.5f, Palette.textMuted, Fonts.ui(c)));
        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        android.widget.ImageView chev = Ui.icon(c, R.drawable.ic_chevron_left, Palette.gold, 18);
        card.addView(chev, new LinearLayout.LayoutParams(dp(24), dp(24)));

        Ui.tapTarget(card);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new QiblaScreen(act)); }
        });
        Ui.pressScale(card);
        return card;
    }

    private View buildShortcuts() {
        LinearLayout grid = Ui.col(c);
        LinearLayout r1 = Ui.row(c);
        LinearLayout c1 = (LinearLayout) shortcut(R.drawable.ic_quran, "القرآن الكريم", "١١٤ سورة كاملة", new Runnable() {
            @Override public void run() { act.setTab(1, true); }
        });
        LinearLayout c2 = (LinearLayout) shortcut(R.drawable.ic_clock, "مواقيت الصلاة", prefs.cityName(), new Runnable() {
            @Override public void run() { act.push(new PrayerTimesScreen(act)); }
        });
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        p1.leftMargin = dp(5);
        p1.rightMargin = dp(5);
        r1.addView(c1, p1);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        p2.leftMargin = dp(5);
        p2.rightMargin = dp(5);
        r1.addView(c2, p2);
        grid.addView(r1);

        LinearLayout r2 = Ui.row(c);
        LinearLayout c3 = (LinearLayout) shortcut(R.drawable.ic_beads, "السبحة", "سبّح وعُدّ", new Runnable() {
            @Override public void run() { act.push(new TasbihScreen(act)); }
        });
        LinearLayout c4 = (LinearLayout) shortcut(R.drawable.ic_adhkar, "الأذكار", "أذكار اليوم", new Runnable() {
            @Override public void run() { act.setTab(3, true); }
        });
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        p3.leftMargin = dp(5);
        p3.rightMargin = dp(5);
        p3.topMargin = dp(10);
        r2.addView(c3, p3);
        LinearLayout.LayoutParams p4 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        p4.leftMargin = dp(5);
        p4.rightMargin = dp(5);
        p4.topMargin = dp(10);
        r2.addView(c4, p4);
        grid.addView(r2);
        return grid;
    }

    private String todayKey() {
        Calendar cal = nowCal();
        return cal.get(Calendar.YEAR) + "-" + (cal.get(Calendar.MONTH) + 1) + "-" + cal.get(Calendar.DAY_OF_MONTH);
    }

    private int[] ayahOfDay() {
        String today = todayKey();
        int storedS = prefs.ayahSura(), storedA = prefs.ayahNum();
        // Same ayah for the whole local day, and it survives closing the app.
        if (today.equals(prefs.ayahDay()) && storedS > 0 && storedA > 0) {
            return new int[]{storedS, storedA};
        }
        Calendar cal = nowCal();
        int doy = cal.get(Calendar.DAY_OF_YEAR);
        int total = 6236;
        int idx = (int) (((long) doy * 173 + cal.get(Calendar.YEAR) * 7) % total);
        int acc = 0;
        int rs = 1, ra = 1;
        for (QuranRepo.Surah s : App.I.quran.surahs) {
            if (idx < acc + s.ayahCount) { rs = s.n; ra = idx - acc + 1; break; }
            acc += s.ayahCount;
        }
        prefs.setAyahOfDay(rs, ra, today);
        return new int[]{rs, ra};
    }

    /** Picks up the new ayah when the local date rolls over while the app is open. */
    private void refreshAyahCard() {
        if (ayahBody == null) return;
        String today = todayKey();
        if (today.equals(ayahDayShown)) return;
        int[] a = ayahOfDay();
        String[] ayahs = App.I.quran.ayahs(a[0]);
        String text = a[1] - 1 < ayahs.length ? ayahs[a[1] - 1] : "";
        ayahS = a[0];
        ayahN = a[1];
        ayahKey = "ayah:" + a[0] + ":" + a[1];
        ayahDayShown = today;
        ayahBody.setText(text);
        ayahSrc.setText("سورة " + App.I.quran.surah(a[0]).name + " — الآية " + a[1]);
        boolean on = prefs.isFav(ayahKey);
        ayahFav.setImageResource(on ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark);
        ayahFav.setColorFilter(on ? Palette.gold : Palette.textFaint);
    }

    private View buildAyahCard() {
        int[] a = ayahOfDay();
        ayahS = a[0];
        ayahN = a[1];
        ayahKey = "ayah:" + a[0] + ":" + a[1];
        ayahDayShown = todayKey();
        String[] ayahs = App.I.quran.ayahs(a[0]);
        String text = a[1] - 1 < ayahs.length ? ayahs[a[1] - 1] : "";
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 20, Palette.stroke, 1, c));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        LinearLayout head = Ui.row(c);
        android.widget.ImageView ic = Ui.icon(c, R.drawable.ic_star8, Palette.gold, 13);
        head.addView(ic);
        TextView label = Ui.t(c, "آية اليوم", 11.5f, Palette.goldDeep, Fonts.uiBold(c));
        label.setPadding(dp(6), 0, 0, 0);
        head.addView(label);
        head.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
        final android.widget.ImageView fav = Ui.icon(c, prefs.isFav(ayahKey) ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark,
                prefs.isFav(ayahKey) ? Palette.gold : Palette.textFaint, 18);
        ayahFav = fav;
        fav.setPadding(dp(4), dp(4), dp(4), dp(4));
        fav.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.toggleFav(ayahKey);
                boolean on = prefs.isFav(ayahKey);
                fav.setImageResource(on ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark);
                fav.setColorFilter(on ? Palette.gold : Palette.textFaint);
                Ui.bounce(fav);
                Ui.toast(c, on ? "أُضيفت إلى المفضلة" : "أُزيلت من المفضلة");
            }
        });
        head.addView(fav);
        card.addView(head);

        TextView body = Ui.quran(c, text, 19, Palette.text);
        body.setPadding(0, dp(12), 0, dp(10));
        ayahBody = body;
        card.addView(body);

        TextView src = Ui.t(c, "سورة " + App.I.quran.surah(a[0]).name + " — الآية " + a[1], 11, Palette.textMuted, Fonts.ui(c));
        ayahSrc = src;
        card.addView(src);

        Ui.tapTarget(card);

        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new SurahScreen(act, ayahS, ayahN)); }
        });
        return card;
    }

    private View buildSalawatCard() {
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.gradient3(Palette.goldSoft, Palette.surface, Palette.surface, 20, c));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        LinearLayout head = Ui.row(c);
        head.addView(Ui.icon(c, R.drawable.ic_crescent_logo, Palette.goldDeep, 14));
        TextView label = Ui.t(c, "الصلاة على النبي ﷺ", 12, Palette.goldDeep, Fonts.uiBold(c));
        label.setPadding(dp(6), 0, 0, 0);
        head.addView(label);
        card.addView(head);

        TextView body = Ui.quran(c,
                "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ",
                15.5f, Palette.text);
        body.setPadding(0, dp(10), 0, dp(12));
        card.addView(body);

        LinearLayout row = Ui.row(c);
        final TextView count = Ui.t(c, "صلّيت " + prefs.salawatCount() + " مرة", 12, Palette.textMuted, Fonts.ui(c));
        row.addView(count, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView btn = Ui.title(c, "صلِّ", 13, 0xFFFFFFFF);
        btn.setBackground(Ui.ripple(c, Palette.primary, 14, Ui.alpha(0xFFFFFFFF, 0.2f)));
        btn.setPadding(dp(22), dp(9), dp(22), dp(9));
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.setSalawatCount(prefs.salawatCount() + 1);
                count.setText("صلّيت " + prefs.salawatCount() + " مرة");
                Ui.bounce(v);
                v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            }
        });
        row.addView(btn);
        card.addView(row);
        return card;
    }

    private View buildAdhkarCard() {
        LinearLayout card = Ui.row(c);
        card.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surface, 20, Palette.stroke, 1, c), Ui.alpha(Palette.gold, 0.1f)));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        FrameLayout circle = new FrameLayout(c);
        circle.setBackground(Ui.bg(Palette.goldSoft, 14, c));
        android.widget.ImageView iv = Ui.icon(c, R.drawable.ic_adhkar, Palette.goldDeep, 20);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(20), dp(20));
        ip.gravity = Gravity.CENTER;
        circle.addView(iv, ip);
        card.addView(circle, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(12), 0, 0, 0);
        texts.addView(Ui.title(c, "أذكار الصباح والمساء", 14, Palette.text));
        texts.addView(Ui.t(c, "من حصن المسلم — تابع تقدّمك", 11, Palette.textMuted, Fonts.ui(c)));
        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(Ui.icon(c, R.drawable.ic_chevron_left, Palette.textFaint, 16));
        Ui.tapTarget(card);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new AdhkarDetailScreen(act, "cat27")); }
        });
        Ui.pressScale(card);
        return card;
    }

    /** Draws or removes the update card from the state the checker last saved. */
    private void refreshUpdateSlot() {
        if (updateSlot == null) return;
        updateSlot.removeAllViews();
        if (!UpdateLogic.bannerVisible(prefs.updateCode(), Ui.versionCode(c))) return;
        updateSlot.addView(Ui.space(c, 16));
        View card = buildUpdateCard();
        card.setAlpha(0f);
        card.setTranslationY(dp(10));
        updateSlot.addView(card);
        card.animate().alpha(1f).translationY(0f).setDuration(240).start();
    }

    private View buildUpdateCard() {
        LinearLayout card = Ui.row(c);
        card.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surface, 18, Palette.goldSoft, 1, c), Ui.alpha(Palette.gold, 0.12f)));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout badge = Ui.col(c);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.bg(Palette.gold, 99, c));
        android.widget.ImageView arrow = Ui.icon(c, R.drawable.ic_chevron_left, Palette.onPrimary, 16);
        arrow.setRotation(90);
        badge.addView(arrow, new LinearLayout.LayoutParams(dp(18), dp(18)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(34), dp(34));
        blp.leftMargin = dp(2);
        card.addView(badge, blp);
        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(12), 0, 0, 0);
        texts.addView(Ui.title(c, "تحديث متاح · الإصدار " + prefs.updateName(), 13.5f, Palette.goldDeep));
        texts.addView(Ui.t(c, "دوس هنا — التنزيل والتثبيت جوّه التطبيق", 11, Palette.textMuted, Fonts.ui(c)));
        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(Ui.icon(c, R.drawable.ic_chevron_left, Palette.goldDeep, 18));
        Ui.tapTarget(card);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new UpdateScreen(act)); }
        });
        return card;
    }

    private View buildFooter() {
        LinearLayout box = Ui.col(c);
        box.setGravity(Gravity.CENTER);
        TextView t = Ui.t(c, "نص القرآن والتفسير: AlQuran Cloud · التلاوات: everyayah.com\nالأذكار: حصن المسلم · قصص الأنبياء: ابن كثير", 10, Palette.textFaint, Fonts.ui(c));
        t.setGravity(Gravity.CENTER);
        box.addView(t);
        TextView by = Ui.t(c, "سيف سيد", 9.5f, Ui.alpha(Palette.textFaint, 0.55f), Fonts.ui(c));
        by.setGravity(Gravity.CENTER);
        by.setPadding(0, dp(8), 0, 0);
        box.addView(by);
        return box;
    }

    private void startTicker() {
        running = true;
        handler.post(new Runnable() {
            @Override public void run() {
                if (!running) return;
                // The clock in the chosen governorate has crossed midnight: the times on this
                // screen now belong to yesterday, so they are worked out again from scratch.
                if (DayChange.changed(shownDay, prefs.cityTz())) { rebuildForNewDay(); return; }
                updateCountdown();
                handler.postDelayed(this, 1000);
            }
        });
    }

    /**
     * A new day means new prayer times: rebuild the whole screen (date, times, strip, countdown)
     * and re-arm the adhan for the new day. Rebuilding is deliberate - the hero date, the next
     * prayer and the times all have to come from the same day or they contradict each other.
     */
    private void rebuildForNewDay() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        Notifications.scheduleAll(c);
        act.setTab(0, false);
    }

    /**
     * Sizes the countdown to the room inside the ring: the widest it can be without ever being
     * clipped, whatever the length (00:05:09 up to 100:00:00).
     */
    private void fitCountdown(String txt) {
        if (countdownText == null) return;
        if (countPaint == null) countPaint = new android.text.TextPaint();
        countPaint.set(countdownText.getPaint());
        final android.text.TextPaint paint = countPaint;
        float sizePx = FitText.fit(txt, dp(78), Ui.dpf(c, 13f), Ui.dpf(c, 7f),
                new FitText.Measure() {
                    @Override public float widthPx(String t, float px) {
                        paint.setTextSize(px);
                        return paint.measureText(t);
                    }
                });
        countdownText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, sizePx);
    }

    private void updateCountdown() {
        if (countdownText == null) return;
        long nowMs = System.currentTimeMillis();

        if (targetMillis == 0 || targetMillis - nowMs <= 0) {
            if (selectedIdx >= 0) {
                // the chosen prayer just came in: go back to following the next one
                selectedIdx = -1;
                computeTarget();
                styleStrip();
            } else {
                computeNext();
                computeTarget();
            }
        }

        long diff = targetMillis - nowMs;
        if (diff < 0) diff = 0;
        long totalSec = diff / 1000;
        String txt = TimeFmt.hms(totalSec);
        if (!txt.equals(String.valueOf(countdownText.getText()))) {
            countdownText.setText(txt);
            fitCountdown(txt);
        }

        long prevMs = previousMillis();
        long span = targetMillis - prevMs;
        if (ring != null && span > 0) {
            float p = (float) ((double) (nowMs - prevMs) / (double) span);
            ring.setProgress(Math.max(0f, Math.min(1f, p)));
        }
    }

    @Override public void onShow() {
        // Coming back to the app on a later day must not show yesterday's times for even one frame.
        if (DayChange.changed(shownDay, prefs.cityTz())) { rebuildForNewDay(); return; }
        if (!running) startTicker();
        if (App.I != null) App.I.addUpdateListener(updateListener);
        refreshUpdateSlot();
        if (App.I != null) App.I.checkForUpdateOnOpen();
        refreshAyahCard();
        // The city (or the method) can change in the prayer-times screen; rebuild so the
        // name and the times on this screen are the ones the user just picked.
        if (cityKey != null && !cityKey.equals(citySignature())) {
            cityKey = citySignature();
            act.setTab(0, false);
        }
    }

    private String citySignature() {
        return prefs.cityName() + "|" + prefs.cityLat() + "|" + prefs.cityLon() + "|"
                + prefs.cityTz() + "|" + prefs.method() + "|" + prefs.useGps();
    }

    @Override public void onHide() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        if (App.I != null) App.I.removeUpdateListener(updateListener);
    }
}
