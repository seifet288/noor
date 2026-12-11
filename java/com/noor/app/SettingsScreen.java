package com.noor.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsScreen extends Screen {

    public SettingsScreen(MainActivity a) {
        super(a);
    }

    @Override
    protected View onCreate() {
        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView sv = new ScrollView(c);
        sv.setBackgroundColor(Palette.bg);
        sv.setClipToPadding(false);
        sv.addView(root);

        LinearLayout bar = Ui.row(c);
        bar.setPadding(dp(14), dp(12), dp(14), dp(8));
        android.widget.ImageView back = Ui.icon(c, R.drawable.ic_back, Palette.text, 22);
        back.setPadding(dp(2), dp(2), dp(2), dp(2));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);
        TextView title = Ui.title(c, "الإعدادات", 16, Palette.text);
        title.setPadding(dp(10), 0, 0, 0);
        bar.addView(title);
        root.addView(bar);

        LinearLayout content = Ui.col(c);
        content.setPadding(dp(18), dp(6), dp(18), dp(28));
        root.addView(content);

        content.addView(section("المظهر"));
        content.addView(themePicker());
        content.addView(Ui.space(c, 14));

        content.addView(section("القرآن"));
        content.addView(pickRow("القارئ المفضل", QuranAudio.RECITERS[prefs.reciter()], new Runnable() {
            @Override public void run() {
                Ui.dialog(c).setTitle("القارئ المفضل")
                        .setSingleChoiceItems(QuranAudio.RECITERS, prefs.reciter(), new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                prefs.setReciter(which);
                                App.I.audio.setReciter(which);
                                d.dismiss();
                                act.pop();
                                act.push(new SettingsScreen(act));
                            }
                        }).show();
            }
        }));
        content.addView(Ui.space(c, 14));

        content.addView(section("مواقيت الصلاة"));
        content.addView(pickRow("طريقة الحساب", PrayerCalculator.METHODS[prefs.method()], new Runnable() {
            @Override public void run() {
                Ui.dialog(c).setTitle("طريقة الحساب")
                        .setSingleChoiceItems(PrayerCalculator.METHODS, prefs.method(), new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                prefs.setMethod(which);
                                d.dismiss();
                                Notifications.scheduleAll(c);
                                act.pop();
                                act.push(new SettingsScreen(act));
                            }
                        }).show();
            }
        }));
        content.addView(pickRow("المدينة", prefs.cityName(), new Runnable() {
            @Override public void run() { act.push(new PrayerTimesScreen(act)); }
        }));
        content.addView(Ui.space(c, 14));

        content.addView(section("الإشعارات"));
        content.addView(switchRow("إشعارات أوقات الصلاة", prefs.prayerNotif(), new SwitchListener() {
            @Override public void onChanged(boolean value) {
                prefs.setPrayerNotif(value);
                Notifications.scheduleAll(c);
                if (value) requestNotifPermission();
                Ui.toast(c, value ? "تم تشغيل إشعارات الصلاة" : "تم إيقاف إشعارات الصلاة");
            }
        }));
        for (int i = 0; i < PrayerCalculator.NAMES.length; i++) {
            if (i == 1) continue;
            final String key = PrayerCalculator.KEYS[i];
            content.addView(switchRow("إشعار " + PrayerCalculator.NAMES[i], prefs.prayerOn(key), new SwitchListener() {
                @Override public void onChanged(boolean value) {
                    prefs.setPrayerOn(key, value);
                    Notifications.scheduleAll(c);
                }
            }));
        }
        content.addView(switchRow("تذكير الصلاة على النبي", prefs.salawatNotif(), new SwitchListener() {
            @Override public void onChanged(boolean value) {
                prefs.setSalawatNotif(value);
                Notifications.scheduleSalawat(c);
                if (value) requestNotifPermission();
            }
        }));
        content.addView(pickRow("عدد التذكيرات اليومية", String.valueOf(prefs.salawatPerDay()), new Runnable() {
            @Override public void run() {
                final String[] options = {"1", "2", "3", "5", "8", "12"};
                int current = 2;
                for (int i = 0; i < options.length; i++) if (Integer.parseInt(options[i]) == prefs.salawatPerDay()) current = i;
                Ui.dialog(c).setTitle("عدد التذكيرات في اليوم")
                        .setSingleChoiceItems(options, current, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                prefs.setSalawatPerDay(Integer.parseInt(options[which]));
                                d.dismiss();
                                Notifications.scheduleSalawat(c);
                                act.pop();
                                act.push(new SettingsScreen(act));
                            }
                        }).show();
            }
        }));
        if (Build.VERSION.SDK_INT >= 26) {
            content.addView(pickRow("صوت التنبيه", "إعدادات صوت الإشعار", new Runnable() {
                @Override public void run() {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
                        i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.getPackageName());
                        i.putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, Notifications.CH_PRAYER);
                        c.startActivity(i);
                    } catch (Exception e) {
                        Ui.toast(c, "افتح إعدادات التطبيق لتغيير الصوت");
                    }
                }
            }));
        }
        if (Build.VERSION.SDK_INT >= 31) {
            content.addView(pickRow("إذن الإشعارات الدقيقة", "فتح إعدادات النظام", new Runnable() {
                @Override public void run() {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + c.getPackageName()));
                        c.startActivity(i);
                    } catch (Exception e) {
                        Ui.toast(c, "افتح إعدادات النظام واضبط الإشعارات يدويًا");
                    }
                }
            }));
        }
        content.addView(switchRow("اهتزاز عند التسبيح والعدّ", prefs.vibration(), new SwitchListener() {
            @Override public void onChanged(boolean value) { prefs.setVibration(value); }
        }));
        content.addView(Ui.space(c, 16));

        TextView note = Ui.t(c, "الإشعارات تعمل على الجهاز بعد منح الإذن. بعض الهواتف تقيّد العمل في الخلفية لتوفير البطارية، وقد تحتاج استثناء التطبيق من تحسين البطارية.",
                10.5f, Palette.textFaint, Fonts.ui(c));
        content.addView(note);
        return sv;
    }

    private interface SwitchListener {
        void onChanged(boolean value);
    }

    private void requestNotifPermission() {
        if (Build.VERSION.SDK_INT >= 33 && act.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            act.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 4301);
        }
    }

    private View section(String s) {
        TextView t = Ui.title(c, s, 13.5f, Palette.goldDeep);
        t.setPadding(0, dp(10), 0, dp(10));
        return t;
    }

    private View themePicker() {
        LinearLayout row = Ui.row(c);
        final String[] labels = {"حسب النظام", "فاتح", "داكن"};
        for (int i = 0; i < labels.length; i++) {
            final int mode = i;
            boolean on = prefs.themeMode() == i;
            TextView chip = Ui.t(c, labels[i], 12.5f, on ? 0xFFFFFFFF : Palette.text, Fonts.ui(c));
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Ui.ripple(c, on ? Palette.primary : Palette.surface, 14, Ui.alpha(Palette.gold, 0.2f)));
            chip.setPadding(0, dp(12), 0, dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.setThemeMode(mode);
                    act.refreshTheme();
                }
            });
            row.addView(chip);
        }
        return row;
    }

    private View pickRow(String label, String value, final Runnable action) {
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

    private View switchRow(String label, boolean checked, final SwitchListener listener) {
        LinearLayout row = Ui.row(c);
        row.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(4);
        row.setLayoutParams(lp);
        TextView t = Ui.t(c, label, 13, Palette.text, Fonts.ui(c));
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final Switch sw = new Switch(c);
        sw.setChecked(checked);
        sw.setButtonTintList(null);
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton b, boolean isChecked) {
                listener.onChanged(isChecked);
            }
        });
        row.addView(sw);
        return row;
    }
}
