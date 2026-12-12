package com.noor.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

public class SurahScreen extends Screen implements QuranAudio.Listener {

    private final int surah;
    private int startAyah;
    private String[] ayahs;
    private ListView list;
    private BaseAdapter adapter;
    private int playingAyah = -1;
    private LinearLayout audioBar;
    private TextView audioLabel;
    private android.widget.ImageView playIcon;
    private android.widget.SeekBar seekBar;
    private TextView seekElapsed, seekTotal;
    private Runnable playerTick;
    private boolean seeking;
    /** The swipe-to-jump player card and the "where you would land" hint it shows. */
    private SwipeSeekLayout swipeCard;
    private TextView dragHint;
    /** The reciter line under the surah name in the player. */
    private TextView reciterLabel;
    /** The repeat button that sits where the speed badge used to be. */
    private android.widget.ImageView repeatBtn;
    private int hiPos = -1;
    private int pendingHi = -1;
    private long lastUserScrollAt;
    /** The ayah the reading controls are on; follows playback when it plays. */
    private int currentAyah = 1;
    private TextView posLabel;
    /** True until the opening position is applied, so the first layout cannot overwrite it. */
    private boolean restoring;
    /** True while a nav tap is moving the list, so the scroll callback cannot rewrite the position. */
    private boolean programmatic;
    /** The position maths behind the next/previous buttons; the same class the JVM tests drive. */
    private ReaderPresenter nav;

    private static final ReaderPresenter.Counts COUNTS = new ReaderPresenter.Counts() {
        @Override public int ayahs(int s) { return App.I.quran.surah(s).ayahCount; }
        @Override public int surahs() { return 114; }
    };

    public SurahScreen(MainActivity a, int surah, int ayah) {
        super(a);
        this.surah = surah;
        this.startAyah = ayah;
    }

    @Override
    protected View onCreate() {
        ayahs = App.I.quran.ayahs(surah);
        QuranRepo.Surah s = App.I.quran.surah(surah);

        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout bar = Ui.row(c);
        bar.setBackgroundColor(Palette.bg);
        bar.setPadding(dp(14), dp(12), dp(14), dp(8));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        Ui.marginStart(back, dp(2));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);

        LinearLayout titleCol = Ui.col(c);
        titleCol.setPadding(dp(10), 0, 0, 0);
        titleCol.addView(Ui.t(c, "سورة " + s.name, 16, Palette.text, Fonts.quranBold(c)));
        titleCol.addView(Ui.t(c, s.type + " · " + Ui.arabicNum(s.ayahCount) + " آية", 10.5f, Palette.textMuted, Fonts.ui(c)));
        bar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        android.widget.ImageView reciterBtn = Ui.iconButton(c, R.drawable.ic_volume, Palette.textMuted);
        Ui.marginStart(reciterBtn, dp(8));
        Ui.tapTarget(reciterBtn);
        reciterBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { chooseReciter(); }
        });
        bar.addView(reciterBtn);

        final String surahKey = "surah:" + surah;
        final android.widget.ImageView surahFav = Ui.iconButton(c,
                prefs.isFav(surahKey) ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark,
                prefs.isFav(surahKey) ? Palette.gold : Palette.textMuted);
        Ui.marginStart(surahFav, dp(8));
        Ui.tapTarget(surahFav);
        surahFav.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.toggleFav(surahKey);
                boolean on = prefs.isFav(surahKey);
                surahFav.setImageResource(on ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark);
                surahFav.setColorFilter(on ? Palette.gold : Palette.textMuted);
                Ui.bounce(surahFav);
                Ui.toast(c, on ? "أُضيفت السورة إلى المفضلة" : "أُزيلت من المفضلة");
            }
        });
        bar.addView(surahFav);

        final android.widget.ImageView playBtn = Ui.iconButton(c, R.drawable.ic_play, Palette.goldDeep);
        Ui.marginStart(playBtn, dp(4));
        Ui.tapTarget(playBtn);
        playBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.pop(playBtn);
                if (App.I.audio.isPlaying()) {
                    App.I.audio.pause();
                } else if (App.I.audio.surah() == surah && audioBar.getVisibility() == View.VISIBLE) {
                    App.I.audio.resume();
                } else {
                    startPlay(startAyah > 0 ? startAyah : 1);
                }
            }
        });
        bar.addView(playBtn);
        root.addView(bar);
        root.addView(Ui.divider(c));

        list = new ListView(c);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setBackgroundColor(Palette.bg);
        list.setPadding(dp(16), dp(8), dp(16), dp(90));
        list.setClipToPadding(false);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout head = Ui.col(c);
        head.setPadding(0, dp(6), 0, dp(10));
        TextView bas = Ui.quran(c, App.I.quran.basmala, 22, Palette.goldDeep);
        bas.setGravity(Gravity.CENTER);
        if (surah == 1 || surah == 9) bas.setVisibility(View.GONE);
        head.addView(bas);
        list.addHeaderView(head, null, false);

        adapter = new BaseAdapter() {
            @Override public int getCount() { return ayahs.length; }
            @Override public Object getItem(int position) { return ayahs[position]; }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                return ayahView(position);
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int position, long id) {
                int idx = position - list.getHeaderViewsCount();
                if (idx >= 0) showActions(idx + 1);
            }
        });
        list.setOnScrollListener(new android.widget.AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(android.widget.AbsListView v, int state) {
                if (state == android.widget.AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL) {
                    lastUserScrollAt = System.currentTimeMillis();
                }
            }
            @Override public void onScroll(android.widget.AbsListView v, int first, int visible, int total) {
                int ayah = first - list.getHeaderViewsCount() + 1;
                if (ayah < 1) ayah = 1;
                if (ayah > ayahs.length) ayah = ayahs.length;
                // Playback owns the position while it plays this surah; scrolling owns it otherwise.
                if (restoring || programmatic) return;
                if (App.I.audio.isPlaying() && App.I.audio.surah() == surah) return;
                if (ayah != currentAyah) {
                    currentAyah = ayah;
                    if (posLabel != null) posLabel.setText(posText());
                    prefs.setLastAyahOf(surah, ayah);
                    prefs.setLastRead(surah, ayah);
                }
            }
        });

        audioBar = buildAudioBar();
        root.addView(audioBar);
        root.addView(ayahNavRow());

        LinearLayout navBar = Ui.row(c);
        navBar.setBackgroundColor(Palette.surface);
        navBar.setPadding(dp(12), dp(8), dp(12), dp(8));
        TextView prev = Ui.title(c, surah > 1 ? "‹ " + App.I.quran.surah(surah - 1).name : "—", 12.5f, surah > 1 ? Palette.text : Palette.textFaint);
        prev.setPadding(dp(10), dp(8), dp(10), dp(8));
        Ui.tapTarget(prev);
        prev.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (surah > 1) { act.replace(new SurahScreen(act, surah - 1, 1), -1); }
            }
        });
        navBar.addView(prev, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView next = Ui.title(c, surah < 114 ? App.I.quran.surah(surah + 1).name + " ›" : "—", 12.5f, surah < 114 ? Palette.text : Palette.textFaint);
        next.setGravity(Gravity.END);
        next.setPadding(dp(10), dp(8), dp(10), dp(8));
        Ui.tapTarget(next);
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (surah < 114) { act.replace(new SurahScreen(act, surah + 1, 1), 1); }
            }
        });
        navBar.addView(next, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(navBar);

        App.I.audio.setListener(this);
        if (App.I.audio.isPlaying() && App.I.audio.surah() == surah) {
            playingAyah = App.I.audio.ayah();
            audioBar.setVisibility(View.VISIBLE);
            audioLabel.setText("الآية " + playingAyah);
            hiPos = playingAyah - 1;
        }
        // Where to open: an explicit target (search result, continue card, playback) wins;
        // otherwise the ayah this reader stopped at in this surah.
        currentAyah = openingAyah();
        restoring = true;
        list.post(new Runnable() {
            @Override public void run() {
                try {
                    centerNow(currentAyah);
                    if (posLabel != null) posLabel.setText(posText());
                } catch (Throwable ignored) { }
                restoring = false;
            }
        });
        prefs.setLastAyahOf(surah, currentAyah);
        prefs.setLastRead(surah, currentAyah);
        return root;
    }

    /** السابق · الآية ٣ من ١١٠ · التالي — reading controls that slide the page the way you moved. */
    private View ayahNavRow() {
        LinearLayout row = Ui.row(c);
        row.setBackgroundColor(Palette.surface);
        row.setPadding(dp(12), dp(8), dp(12), dp(8));

        TextView prev = pill("السابق");
        prev.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.bounce(v); step(-1); }
        });
        row.addView(prev);

        posLabel = Ui.t(c, posText(), 11.5f, Palette.textMuted, Fonts.ui(c));
        posLabel.setGravity(Gravity.CENTER);
        row.addView(posLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView next = pill("التالي");
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.bounce(v); step(1); }
        });
        row.addView(next);
        return row;
    }

    private TextView pill(String label) {
        TextView t = Ui.t(c, label, 12.5f, Palette.gold, Fonts.uiBold(c));
        t.setBackground(Ui.rippleDrawable(c,
                Ui.bgStroke(Ui.alpha(Palette.gold, 0.12f), 14, Ui.alpha(Palette.gold, 0.45f), 1, c),
                Ui.alpha(Palette.gold, 0.2f)));
        t.setPadding(dp(16), dp(9), dp(16), dp(9));
        Ui.tapTarget(t);
        return t;
    }

    /** The presenter follows currentAyah; if anything moved the position elsewhere, resync. */
    private ReaderPresenter nav() {
        if (nav == null || nav.surah() != surah || nav.ayah() != currentAyah) {
            nav = new ReaderPresenter(COUNTS, surah, currentAyah);
        }
        return nav;
    }

    private String posText() {
        return nav().posText();
    }

    /** Next/previous: one ayah at a time, rolling into the neighbouring surah at the edges. */
    private void step(int delta) {
        ReaderPresenter.Pos p = nav().step(delta);
        if (p == null) {
            Ui.toast(c, delta < 0 ? "دي أول سورة" : "دي آخر سورة");
            return;
        }
        if (p.surah != surah) {
            act.replace(new SurahScreen(act, p.surah, p.ayah), delta < 0 ? -1 : 1);
            return;
        }
        goTo(p.ayah);
    }

    /**
     * Moves the reader to one ayah. The state and the label change first and synchronously;
     * everything after that is only what the eye sees (an animated scroll for a near move, a
     * jump for a far one, a soft flash on the row that just became current, a 180ms fade on the
     * label). Nothing here depends on an animation finishing, so the screen can never end up
     * showing the old ayah, and no animation runs longer than 250ms.
     */
    private void goTo(int ayah) {
        int count = ayahs.length;
        if (ayah < 1 || ayah > count) return;
        int from = currentAyah;
        currentAyah = ayah;
        if (posLabel != null) {
            posLabel.setText(posText());
            posLabel.animate().cancel();
            posLabel.setAlpha(0.45f);
            posLabel.animate().alpha(1f).setDuration(180).start();
        }
        prefs.setLastRead(surah, ayah);
        prefs.setLastAyahOf(surah, ayah);
        try {
            if (App.I.audio.isPlaying() && App.I.audio.surah() == surah) App.I.audio.play(surah, ayah);
        } catch (Throwable ignored) { }
        if (list == null) return;
        programmatic = true;
        final int pos = ayah - 1 + list.getHeaderViewsCount();
        // One ayah at a time is a short hop: let the list carry it there so the eye follows.
        // A long jump would spend a second flying past rows nobody asked to see, so it lands
        // at once and only the flash marks the arrival.
        int visible = Math.max(1, list.getLastVisiblePosition() - list.getFirstVisiblePosition());
        boolean near = Math.abs(ayah - from) <= Math.max(3, visible);
        if (near) {
            try { list.smoothScrollToPosition(pos); } catch (Throwable ignored) { list.setSelection(pos); }
        } else {
            list.setSelection(pos);
        }
        list.postDelayed(new Runnable() {
            @Override public void run() { programmatic = false; }
        }, 600L);
        list.postDelayed(new Runnable() {
            @Override public void run() { flashRow(pos); }
        }, near ? 160L : 40L);
    }

    /** A short gold breath on the row the reader just landed on; gone in 250ms. */
    private void flashRow(final int pos) {
        final View hi = hiViewAt(pos - list.getHeaderViewsCount());
        if (hi == null) return;
        hi.animate().cancel();
        if (playingAyah == currentAyah) return; // the playback highlight owns this row
        hi.setAlpha(0.55f);
        hi.animate().alpha(0f).setDuration(250).start();
    }

    /** Puts the ayah in the middle of the screen at once, ignoring the "user is scrolling" guard. */
    private void centerNow(int ayah) {
        if (list == null) return;
        int pos = ayah - 1 + list.getHeaderViewsCount();
        int rowH = dp(120);
        View f = list.getChildAt(0);
        if (f != null && f.getHeight() > 0) rowH = f.getHeight();
        int offset = Math.max(0, (list.getHeight() - rowH) / 2);
        list.setSelectionFromTop(pos, offset);
    }

    /** Explicit target first, then the remembered ayah of this surah, then the top. */
    private int openingAyah() {
        try {
            return openingAyahInner();
        } catch (Throwable t) {
            return 1;
        }
    }

    private int openingAyahInner() {
        if (startAyah > 1) return Math.min(startAyah, ayahs.length);
        if (App.I.audio.isPlaying() && App.I.audio.surah() == surah) {
            return Math.max(1, Math.min(App.I.audio.ayah(), ayahs.length));
        }
        int saved = prefs.lastAyahOf(surah);
        if (saved > 0) return Math.max(1, Math.min(saved, ayahs.length));
        return 1;
    }

    private View ayahView(int position) {
        int num = position + 1;
        TextView t = new TextView(c);
        SpannableString sp = new SpannableString(ayahs[position] + "  ﴿" + Ui.arabicNum(num) + "﴾");
        int start = sp.length() - (String.valueOf(num).length() + 3);
        sp.setSpan(new ForegroundColorSpan(Palette.goldDeep), Math.max(0, start), sp.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sp.setSpan(new RelativeSizeSpan(0.78f), Math.max(0, start), sp.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        t.setText(sp);
        t.setTextSize(23.5f);
        t.setTextColor(Palette.text);
        t.setTypeface(Fonts.quran(c));
        t.setLineSpacing(Ui.dpf(c, 13), 1.02f);
        t.setPadding(dp(12), dp(12), dp(12), dp(12));

        // The highlight is its own layer behind the text so it can fade in and out
        // instead of snapping from ayah to ayah.
        android.widget.FrameLayout row = new android.widget.FrameLayout(c);
        View hi = new View(c);
        hi.setBackground(Ui.bg(Palette.goldSoft, 14, c));
        row.addView(hi, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        row.addView(t, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        boolean on = num == playingAyah;
        hi.setAlpha(on ? 1f : 0f);
        if (on && pendingHi == position) {
            // The highlight moved onto a row that was still off screen: fade it in now
            // that the row exists.
            pendingHi = -1;
            hi.setAlpha(0f);
            hi.animate().alpha(1f).setDuration(280).start();
        }
        return row;
    }

    private View hiViewAt(int pos) {
        if (list == null || pos < 0) return null;
        int idx = pos + list.getHeaderViewsCount() - list.getFirstVisiblePosition();
        if (idx < 0 || idx >= list.getChildCount()) return null;
        View row = list.getChildAt(idx);
        if (!(row instanceof ViewGroup)) return null;
        ViewGroup g = (ViewGroup) row;
        return g.getChildCount() > 0 ? g.getChildAt(0) : null;
    }

    private void fadeHighlight(View v, float from, float to) {
        if (v == null) return;
        v.animate().cancel();
        v.setAlpha(from);
        v.animate().alpha(to).setDuration(280).start();
    }

    /** Moves the highlight with a fade; the old one fades out over the same 280ms. */
    private void moveHighlight(int ayah) {
        int pos = ayah - 1;
        if (pos == hiPos) return;
        int old = hiPos;
        hiPos = pos;
        if (old >= 0) fadeHighlight(hiViewAt(old), 1f, 0f);
        View nh = hiViewAt(pos);
        if (nh != null) fadeHighlight(nh, 0f, 1f);
        else pendingHi = pos;
    }

    /** Smooth, centred scroll; skipped while the user is scrolling themselves. */
    private void centerOn(int ayah) {
        if (list == null || list.getHeight() == 0) return;
        if (System.currentTimeMillis() - lastUserScrollAt < 2500) return;
        int pos = ayah - 1 + list.getHeaderViewsCount();
        int rowH = dp(120);
        View f = list.getChildAt(0);
        if (f != null && f.getHeight() > 0) rowH = f.getHeight();
        int offset = Math.max(0, (list.getHeight() - rowH) / 2);
        list.smoothScrollToPositionFromTop(pos, offset, 320);
    }

    /** The player: close, surah name, ±10s and ayah steps, and a draggable seek bar. */
    private LinearLayout buildAudioBar() {
        final SwipeSeekLayout card = new SwipeSeekLayout(c);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setBackground(Ui.gradient3(Palette.primary, Palette.primaryDeep, Palette.primary, 0, c));
        card.setPadding(dp(14), dp(10), dp(14), dp(10));
        card.setVisibility(View.GONE);

        // top row: X at the far edge, then the surah name
        LinearLayout top = Ui.row(c);
        top.setGravity(Gravity.CENTER_VERTICAL);

        android.widget.ImageView close = Ui.icon(c, R.drawable.ic_close, Palette.onPrimary, 18);
        close.setBackground(Ui.rippleDrawable(c, Ui.bg(Palette.gold, 22, c), Ui.alpha(0xFFFFFFFF, 0.3f)));
        close.setPadding(dp(11), dp(11), dp(11), dp(11));
        Ui.tapTarget(close);
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                App.I.audio.stop();
                audioBar.setVisibility(View.GONE);
                playingAyah = -1;
                hiPos = -1;
                if (adapter != null) adapter.notifyDataSetChanged();
            }
        });
        top.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(12), 0, 0, 0);
        audioLabel = Ui.t(c, "", 12.5f, 0xFFFBF7EC, Fonts.ui(c));
        reciterLabel = Ui.t(c, QuranAudio.RECITERS[App.I.prefs.reciter()], 10, Ui.alpha(0xFFFFFFFF, 0.6f), Fonts.ui(c));
        texts.addView(audioLabel);
        texts.addView(reciterLabel);
        top.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // repeat, in the corner the speed badge used to take: tap cycles the three states,
        // a long press opens them as a list.
        repeatBtn = Ui.icon(c, repeatIcon(prefs.repeatMode()), 0xFFFBF7EC, 20);
        repeatBtn.setBackground(Ui.rippleDrawable(c,
                Ui.bg(Ui.alpha(0xFFFFFFFF, 0.14f), 20, c), Ui.alpha(0xFFFFFFFF, 0.26f)));
        repeatBtn.setPadding(dp(9), dp(9), dp(9), dp(9));
        Ui.tapTarget(repeatBtn);
        repeatBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setRepeat(PlaybackFlow.cycle(prefs.repeatMode())); }
        });
        repeatBtn.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { chooseRepeat(); return true; }
        });
        top.addView(repeatBtn, new LinearLayout.LayoutParams(dp(40), dp(40)));

        card.addView(top);

        // controls: previous ayah, play/pause, next ayah. Jumping through the surah is done by
        // swiping the card or dragging the bar; there are no ±10s buttons anywhere.
        LinearLayout ctrl = Ui.row(c);
        ctrl.setGravity(Gravity.CENTER);
        ctrl.setPadding(0, dp(8), 0, dp(2));
        ctrl.addView(ctrlButton("", R.drawable.ic_med_prev, new Runnable() {
            @Override public void run() { App.I.audio.prevAyah(); }
        }));
        playIcon = Ui.icon(c, R.drawable.ic_pause, Palette.gold, 26);
        playIcon.setPadding(dp(10), dp(10), dp(10), dp(10));
        playIcon.setBackground(Ui.bg(Ui.alpha(Palette.gold, 0.16f), 24, c));
        Ui.tapTarget(playIcon);
        playIcon.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { App.I.audio.toggle(); }
        });
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(48), dp(48));
        plp.leftMargin = dp(10);
        plp.rightMargin = dp(10);
        ctrl.addView(playIcon, plp);
        ctrl.addView(ctrlButton("", R.drawable.ic_med_next, new Runnable() {
            @Override public void run() { App.I.audio.nextAyah(); }
        }));
        card.addView(ctrl);

        // seek row: elapsed, draggable bar, total
        LinearLayout seekRow = Ui.row(c);
        seekRow.setGravity(Gravity.CENTER_VERTICAL);
        seekElapsed = Ui.t(c, "0:00", 10, Ui.alpha(0xFFFFFFFF, 0.75f), Fonts.ui(c));
        seekRow.addView(seekElapsed);
        seekBar = new android.widget.SeekBar(c);
        seekBar.setMax(1000);
        try {
            seekBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Palette.gold));
            seekBar.setThumbTintList(android.content.res.ColorStateList.valueOf(Palette.gold));
        } catch (Throwable ignored) { }
        seekBar.setPadding(dp(6), 0, dp(6), 0);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        seekRow.addView(seekBar, slp);
        seekTotal = Ui.t(c, "0:00", 10, Ui.alpha(0xFFFFFFFF, 0.75f), Fonts.ui(c));
        seekRow.addView(seekTotal);

        // The hint that follows the finger while the card itself is being swiped.
        dragHint = Ui.t(c, "", 12, Palette.gold, Fonts.uiBold(c));
        dragHint.setGravity(Gravity.CENTER);
        dragHint.setVisibility(View.GONE);
        dragHint.setPadding(0, dp(2), 0, dp(2));
        card.addView(dragHint);
        card.addView(seekRow);

        swipeCard = card;
        card.setIgnore(seekBar);
        card.setListener(new SwipeSeekLayout.Listener() {
            @Override public void onSwipePreview(int deltaMs) { showDragHint(deltaMs); }
            @Override public void onSwipeCommit(int deltaMs) {
                hideDragHint();
                if (deltaMs != 0) App.I.audio.skip(deltaMs);
            }
            @Override public void onSwipeCancel() { hideDragHint(); }
        });

        seekBar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser) return;
                int total = App.I.audio.duration();
                if (total <= 0) return;
                seekElapsed.setText(QuranAudio.clock(total * progress / 1000));
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar sb) { seeking = true; }
            @Override public void onStopTrackingTouch(android.widget.SeekBar sb) {
                int total = App.I.audio.duration();
                seeking = false;
                if (total > 0) App.I.audio.seekTo(total * sb.getProgress() / 1000);
            }
        });
        startPlayerTicker();
        return card;
    }

    /** Small square control for the player row. */
    private View ctrlButton(String label, int icon, final Runnable action) {
        LinearLayout box = Ui.col(c);
        box.setGravity(Gravity.CENTER);
        if (label.length() > 0) {
            TextView t = Ui.t(c, label, 11, 0xFFFBF7EC, Fonts.uiBold(c));
            box.addView(t);
        } else {
            android.widget.ImageView iv = Ui.icon(c, icon, 0xFFFBF7EC, 20);
            box.addView(iv);
        }
        Ui.tapTarget(box);
        box.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.bounce(v); action.run(); }
        });
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        return box;
    }

    /** Keeps the seek bar and the two time labels on the playhead while the bar is visible. */
    /** While a swipe is in progress: how far it moves and the time it would land on. */
    private void showDragHint(int deltaMs) {
        if (dragHint == null) return;
        int target = SwipeSeek.targetMs(App.I.audio.position(), deltaMs, App.I.audio.duration());
        String sign = deltaMs >= 0 ? "+" : "−";
        dragHint.setText(sign + QuranAudio.clock(Math.abs(deltaMs)) + "   ·   " + QuranAudio.clock(target));
        dragHint.setVisibility(View.VISIBLE);
        seekElapsed.setText(QuranAudio.clock(target));
    }

    private void hideDragHint() {
        if (dragHint != null) dragHint.setVisibility(View.GONE);
    }

    private void startPlayerTicker() {
        final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        playerTick = new Runnable() {
            @Override public void run() {
                try {
                    if (audioBar != null && audioBar.getVisibility() == View.VISIBLE && seekBar != null) {
                        int total = App.I.audio.duration();
                        int pos = App.I.audio.position();
                        if (total > 0) {
                            if (!seeking) seekBar.setProgress((int) Math.min(1000, (long) pos * 1000 / total));
                            seekTotal.setText(QuranAudio.clock(total));
                        }
                        seekElapsed.setText(QuranAudio.clock(pos));
                    }
                } catch (Throwable ignored) { }
                h.postDelayed(this, 500);
            }
        };
        h.post(playerTick);
    }

    /** Applies a repeat mode everywhere: the stored value, the player, the button's icon. */
    private void setRepeat(int mode) {
        prefs.setRepeatMode(mode);
        App.I.audio.setRepeatMode(mode);
        if (repeatBtn != null) repeatBtn.setImageResource(repeatIcon(mode));
        Ui.toast(c, PlaybackFlow.label(mode));
    }

    /** Long press on the repeat button: the three states as a list instead of a cycle. */
    private void chooseRepeat() {
        final String[] labels = {PlaybackFlow.label(PlaybackFlow.REPEAT_OFF),
                PlaybackFlow.label(PlaybackFlow.REPEAT_SURAH),
                PlaybackFlow.label(PlaybackFlow.REPEAT_AYAH)};
        int checked = prefs.repeatMode() == PlaybackFlow.REPEAT_SURAH ? 1
                : prefs.repeatMode() == PlaybackFlow.REPEAT_AYAH ? 2 : 0;
        Ui.dialog(c).setTitle("التكرار")
                .setSingleChoiceItems(labels, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        setRepeat(which == 1 ? PlaybackFlow.REPEAT_SURAH
                                : which == 2 ? PlaybackFlow.REPEAT_AYAH : PlaybackFlow.REPEAT_OFF);
                        d.dismiss();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private int repeatIcon(int mode) {
        if (mode == PlaybackFlow.REPEAT_SURAH) return R.drawable.ic_repeat_surah;
        if (mode == PlaybackFlow.REPEAT_AYAH) return R.drawable.ic_repeat_ayah;
        return R.drawable.ic_repeat_off;
    }

    private void startPlay(int ayah) {
        App.I.audio.setReciter(prefs.reciter());
        if (reciterLabel != null) reciterLabel.setText(QuranAudio.RECITERS[Math.max(0, Math.min(QuranAudio.RECITERS.length - 1, prefs.reciter()))]);
        App.I.audio.setRepeatMode(prefs.repeatMode());
        audioBar.setVisibility(View.VISIBLE);
        audioLabel.setText("سورة " + App.I.quran.surah(surah).name);
        // Some reciters have no published verse timings; say so once instead of letting the
        // highlight sit still and look broken.
        if (!App.I.audio.canHighlight(surah)) {
            Ui.toast(c, "تظليل الآيات مش متاح للقارئ ده في السورة دي، والصوت شغال عادي");
        }
        App.I.audio.play(surah, ayah);
    }

    private void chooseReciter() {
        Ui.dialog(c).setTitle("اختر القارئ")
                .setSingleChoiceItems(QuranAudio.RECITERS, prefs.reciter(), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        applyReciter(which);
                        d.dismiss();
                    }
                }).show();
    }

    /**
     * One place for changing the reciter: the stored choice, the player's source, the name on the
     * player and the notification all move together, and a stream that is playing restarts on the
     * new reciter from the same ayah.
     */
    private void applyReciter(int which) {
        int at = Math.max(1, currentAyah);
        boolean wasPlaying = App.I.audio.isPlaying() || App.I.audio.isPreparing();
        prefs.setReciter(which);
        App.I.audio.setReciter(which);
        if (reciterLabel != null) reciterLabel.setText(QuranAudio.RECITERS[Math.max(0, Math.min(QuranAudio.RECITERS.length - 1, which))]);
        if (wasPlaying) {
            App.I.audio.stop();
            startPlay(at);
        }
        Ui.toast(c, "القارئ: " + QuranAudio.RECITERS[Math.max(0, Math.min(QuranAudio.RECITERS.length - 1, which))]);
    }

    private void showActions(final int ayah) {
        final String key = "ayah:" + surah + ":" + ayah;
        final String[] items = {"تشغيل التلاوة من هنا", "عرض التفسير", prefs.isFav(key) ? "إزالة من المفضلة" : "إضافة إلى المفضلة", "نسخ الآية"};
        Ui.dialog(c).setTitle("الآية " + ayah)
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) {
                            startPlay(ayah);
                        } else if (which == 1) {
                            showTafsir(ayah);
                        } else if (which == 2) {
                            prefs.toggleFav(key);
                            Ui.toast(c, prefs.isFav(key) ? "أُضيفت إلى المفضلة" : "أُزيلت من المفضلة");
                        } else {
                            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(ClipData.newPlainText("ayah", ayahs[ayah - 1]));
                            Ui.toast(c, "تم نسخ الآية");
                        }
                    }
                }).show();
    }

    private void showTafsir(int ayah) {
        TextView t = Ui.body(c, App.I.quran.tafsir(surah, ayah), 15, Palette.text);
        t.setLineSpacing(Ui.dpf(c, 6), 1f);
        t.setPadding(dp(18), dp(10), dp(18), dp(10));
        android.widget.ScrollView sv = new android.widget.ScrollView(c);
        sv.addView(t);
        Ui.dialog(c).setTitle("تفسير الآية " + ayah + " — الميسر").setView(sv)
                .setPositiveButton("تم", null).show();
    }

    @Override public void onAyahChanged(final int s, final int a) {
        if (s != surah) {
            // The player moved to another surah (from the notification): follow it here too.
            act.replace(new SurahScreen(act, s, Math.max(1, a)), s > surah ? 1 : -1);
            return;
        }
        playingAyah = a;
        currentAyah = a;
        if (posLabel != null) posLabel.setText(posText());
        if (audioLabel != null) audioLabel.setText("سورة " + App.I.quran.surah(surah).name + " · الآية " + Ui.arabicNum(a));
        // Rebuild the visible rows so each one computes its highlight from playingAyah.
        if (adapter != null) {
            try { adapter.notifyDataSetChanged(); } catch (Throwable ignored) { }
        }
        moveHighlight(a);
        if (list != null) list.post(new Runnable() {
            @Override public void run() { centerOn(a); }
        });
        prefs.setLastRead(s, a);
        prefs.setLastAyahOf(s, a);
    }

    @Override public void onPlayingChanged(boolean playing) {
        if (playIcon != null) {
            int want = playing ? R.drawable.ic_pause : R.drawable.ic_play;
            if (playIcon.getTag() == null || ((Integer) playIcon.getTag()) != want) {
                playIcon.setTag(want);
                playIcon.setImageResource(want);
                playIcon.setColorFilter(playing ? Palette.gold : Palette.text);
                Ui.pop(playIcon);
            }
        }
    }

    @Override public void onAudioError(String message) {
        Ui.toast(c, message);
    }

    @Override public void onHide() {
        App.I.audio.setListener(null);
        // Leaving the surah keeps the place, even when the app is closed from the recents list.
        prefs.setLastAyahOf(surah, Math.max(1, currentAyah));
        prefs.setLastRead(surah, Math.max(1, currentAyah));
    }
}
