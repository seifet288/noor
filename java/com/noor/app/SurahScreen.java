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
    private TextView speedChip;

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
        reciterBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { chooseReciter(); }
        });
        bar.addView(reciterBtn);

        final String surahKey = "surah:" + surah;
        final android.widget.ImageView surahFav = Ui.iconButton(c,
                prefs.isFav(surahKey) ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark,
                prefs.isFav(surahKey) ? Palette.gold : Palette.textMuted);
        Ui.marginStart(surahFav, dp(8));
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

        audioBar = buildAudioBar();
        root.addView(audioBar);

        LinearLayout navBar = Ui.row(c);
        navBar.setBackgroundColor(Palette.surface);
        navBar.setPadding(dp(12), dp(8), dp(12), dp(8));
        TextView prev = Ui.title(c, surah > 1 ? "‹ " + App.I.quran.surah(surah - 1).name : "—", 12.5f, surah > 1 ? Palette.text : Palette.textFaint);
        prev.setPadding(dp(10), dp(8), dp(10), dp(8));
        prev.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (surah > 1) { act.pop(); act.push(new SurahScreen(act, surah - 1, 1)); }
            }
        });
        navBar.addView(prev, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView next = Ui.title(c, surah < 114 ? App.I.quran.surah(surah + 1).name + " ›" : "—", 12.5f, surah < 114 ? Palette.text : Palette.textFaint);
        next.setGravity(Gravity.END);
        next.setPadding(dp(10), dp(8), dp(10), dp(8));
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (surah < 114) { act.pop(); act.push(new SurahScreen(act, surah + 1, 1)); }
            }
        });
        navBar.addView(next, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(navBar);

        App.I.audio.setListener(this);
        if (App.I.audio.isPlaying() && App.I.audio.surah() == surah) {
            playingAyah = App.I.audio.ayah();
            audioBar.setVisibility(View.VISIBLE);
            audioLabel.setText("الآية " + playingAyah);
        }
        if (startAyah > 1) list.post(new Runnable() {
            @Override public void run() { list.setSelection(startAyah - 1 + list.getHeaderViewsCount()); }
        });
        prefs.setLastRead(surah, Math.max(1, startAyah));
        return root;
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
        if (num == playingAyah) {
            t.setBackground(Ui.bg(Palette.goldSoft, 14, c));
        } else {
            t.setBackgroundColor(0x00000000);
        }
        return t;
    }

    private LinearLayout buildAudioBar() {
        LinearLayout bar = Ui.row(c);
        bar.setBackground(Ui.gradient3(Palette.primary, Palette.primaryDeep, Palette.primary, 0, c));
        bar.setPadding(dp(16), dp(12), dp(16), dp(12));
        bar.setVisibility(View.GONE);

        playIcon = Ui.icon(c, R.drawable.ic_pause, Palette.gold, 22);
        playIcon.setPadding(dp(4), dp(4), dp(4), dp(4));
        playIcon.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { App.I.audio.toggle(); }
        });
        bar.addView(playIcon);

        LinearLayout texts = Ui.col(c);
        texts.setPadding(dp(12), 0, 0, 0);
        audioLabel = Ui.t(c, "", 12.5f, 0xFFFBF7EC, Fonts.ui(c));
        TextView sub = Ui.t(c, QuranAudio.RECITERS[App.I.prefs.reciter()], 10, Ui.alpha(0xFFFFFFFF, 0.6f), Fonts.ui(c));
        texts.addView(audioLabel);
        texts.addView(sub);
        bar.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        speedChip = Ui.t(c, QuranAudio.SPEED_LABELS[App.I.prefs.speedIdx()], 11.5f, 0xFFFBF7EC, Fonts.uiBold(c));
        speedChip.setBackground(Ui.bg(Ui.alpha(0xFFFFFFFF, 0.12f), 10, c));
        speedChip.setPadding(dp(10), dp(5), dp(10), dp(5));
        speedChip.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int idx = (App.I.prefs.speedIdx() + 1) % QuranAudio.SPEEDS.length;
                App.I.prefs.setSpeedIdx(idx);
                App.I.audio.setSpeedIdx(idx);
                speedChip.setText(QuranAudio.SPEED_LABELS[idx]);
                Ui.bounce(speedChip);
            }
        });
        bar.addView(speedChip);

        android.widget.ImageView close = Ui.icon(c, R.drawable.ic_close, Ui.alpha(0xFFFFFFFF, 0.7f), 18);
        close.setPadding(dp(12), dp(8), dp(2), dp(8));
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                App.I.audio.stop();
                audioBar.setVisibility(View.GONE);
                playingAyah = -1;
                adapter.notifyDataSetChanged();
            }
        });
        bar.addView(close);
        return bar;
    }

    private void startPlay(int ayah) {
        App.I.audio.setReciter(prefs.reciter());
        App.I.audio.setSpeedIdx(prefs.speedIdx());
        audioBar.setVisibility(View.VISIBLE);
        audioLabel.setText("الآية " + ayah);
        App.I.audio.play(surah, ayah);
    }

    private void chooseReciter() {
        Ui.dialog(c).setTitle("اختر القارئ")
                .setSingleChoiceItems(QuranAudio.RECITERS, prefs.reciter(), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        prefs.setReciter(which);
                        App.I.audio.setReciter(which);
                        if (App.I.audio.isPlaying()) startPlay(App.I.audio.ayah());
                        d.dismiss();
                        Ui.toast(c, "القارئ: " + QuranAudio.RECITERS[which]);
                    }
                }).show();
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
        playingAyah = a;
        if (audioLabel != null) audioLabel.setText("الآية " + a);
        if (adapter != null) adapter.notifyDataSetChanged();
        if (list != null) {
            list.post(new Runnable() {
                @Override public void run() { list.setSelection(a - 1 + list.getHeaderViewsCount()); }
            });
        }
        prefs.setLastRead(s, a);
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
    }
}
