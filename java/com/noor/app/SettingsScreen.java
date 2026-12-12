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
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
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

        content.addView(section("التحديثات"));
        content.addView(pickRow("تحديث التطبيق",
                prefs.updateCode() > 0 ? "إصدار " + prefs.updateName() + " متاح" : "تحقق من وجود إصدار جديد",
                new Runnable() {
                    @Override public void run() { act.push(new UpdateScreen(act)); }
                }));
        content.addView(Ui.space(c, 14));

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
                                act.replace(new SettingsScreen(act));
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
                                act.replace(new SettingsScreen(act));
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
        content.addView(switchRow("تشغيل السورة اللي بعدها تلقائيًا", prefs.autoNextSurah(), new SwitchListener() {
            @Override public void onChanged(boolean value) {
                prefs.setAutoNextSurah(value);
                Ui.toast(c, value ? "هي كمّل للسورة اللي بعدها" : "هيوقف في آخر السورة");
            }
        }));
        content.addView(switchRow("تذكير الصلاة على النبي", prefs.salawatNotif(), new SwitchListener() {
            @Override public void onChanged(boolean value) {
                prefs.setSalawatNotif(value);
                Notifications.scheduleSalawat(c);
                if (value) requestNotifPermission();
            }
        }));
        content.addView(pickRow("صوت الأذان", Notifications.ADHAN_MODES[prefs.adhanMode()], new Runnable() {
            @Override public void run() {
                Ui.dialog(c).setTitle("صوت الأذان")
                        .setSingleChoiceItems(Notifications.ADHAN_MODES, prefs.adhanMode(), new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                prefs.setAdhanMode(which);
                                d.dismiss();
                                Notifications.ensureChannels(c);
                                act.replace(new SettingsScreen(act));
                            }
                        }).show();
            }
        }));
        if (Notifications.MUEZZINS.length > 1) {
            content.addView(pickRow("المؤذن", Notifications.MUEZZINS[prefs.adhanReciter()], new Runnable() {
                @Override public void run() {
                    Ui.dialog(c).setTitle("المؤذن")
                            .setSingleChoiceItems(Notifications.MUEZZINS, prefs.adhanReciter(), new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface d, int which) {
                                    prefs.setAdhanReciter(which);
                                    d.dismiss();
                                    Notifications.ensureChannels(c);
                                    act.replace(new SettingsScreen(act));
                                }
                            }).show();
                }
            }));
        }
        content.addView(pickRow("التذكير كل", everyLabel(prefs.salawatEvery()), new Runnable() {
            @Override public void run() {
                final int[] hours = {1, 2, 3, 4};
                final String[] labels = new String[hours.length];
                int current = 1;
                for (int i = 0; i < hours.length; i++) {
                    labels[i] = everyLabel(hours[i]);
                    if (hours[i] == prefs.salawatEvery()) current = i;
                }
                Ui.dialog(c).setTitle("التذكير كل كام ساعة")
                        .setSingleChoiceItems(labels, current, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                prefs.setSalawatEvery(hours[which]);
                                d.dismiss();
                                Notifications.scheduleSalawat(c);
                                act.replace(new SettingsScreen(act));
                            }
                        }).show();
            }
        }));
        content.addView(switchRow("صوت التذكير (تسجيل صوتي)", prefs.salawatVoice(), new SwitchListener() {
            @Override public void onChanged(boolean value) {
                prefs.setSalawatVoice(value);
                Notifications.ensureChannels(c);
            }
        }));
        content.addView(switchRow("تذكير طوال اليوم بدون ساعات هدوء", prefs.salawatAllDay(), new SwitchListener() {
            @Override public void onChanged(boolean value) {
                prefs.setSalawatAllDay(value);
                Notifications.scheduleSalawat(c);
            }
        }));
        content.addView(pickRow("نص التذكير", prefs.salawatText(), new Runnable() {
            @Override public void run() {
                final android.widget.EditText input = new android.widget.EditText(c);
                input.setText(prefs.salawatText());
                input.setTextSize(14);
                input.setPadding(dp(16), dp(10), dp(16), dp(10));
                input.setGravity(Gravity.RIGHT);
                Ui.dialog(c).setTitle("نص التذكير")
                        .setView(input)
                        .setPositiveButton("حفظ", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                String v = input.getText().toString().trim();
                                if (v.length() > 0) prefs.setSalawatText(v);
                                act.replace(new SettingsScreen(act));
                            }
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            }
        }));
        if (Build.VERSION.SDK_INT >= 23) {
            content.addView(pickRow("تشغيل في الخلفية بدون قيود", "إيقاف توفير البطارية", new Runnable() {
                @Override public void run() {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:" + c.getPackageName()));
                        c.startActivity(i);
                    } catch (Exception e) {
                        Ui.toast(c, "افتح إعدادات النظام ثم البطارية واستثنِ التطبيق");
                    }
                }
            }));
        }
        if (Build.VERSION.SDK_INT >= 26) {
            content.addView(pickRow("صوت التنبيه", "إعدادات صوت الإشعار", new Runnable() {
                @Override public void run() {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
                        i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.getPackageName());
                        i.putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, Notifications.prayerChannelId(prefs));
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
        content.addView(pickRow("تشغيل الإشعارات على شاومي/أوبو/فيفو", "خطوات وإعدادات النظام", new Runnable() {
            @Override public void run() { act.push(new BatteryHelpScreen(act)); }
        }));
        content.addView(switchRow("تذكير أذكار الصباح والمساء", prefs.adhkarNotif(), new SwitchListener() {
            @Override public void onChanged(boolean value) {
                prefs.setAdhkarNotif(value);
                Notifications.scheduleAdhkar(c);
                Ui.toast(c, value ? "هيذكرك بعد الفجر وبعد المغرب" : "تذكير الأذكار اتوقف");
            }
        }));
        content.addView(switchRow("تذكير الصيام (8 م)", prefs.fastingNotif(), new SwitchListener() {
            @Override public void onChanged(boolean value) {
                prefs.setFastingNotif(value);
                Notifications.scheduleFasting(c);
            }
        }));
        content.addView(switchRow("صوت اللمس", prefs.touchSound(), new SwitchListener() {
            @Override public void onChanged(boolean value) {
                prefs.setTouchSound(value);
                if (value) TouchSound.play();
            }
        }));
        content.addView(switchRow("اهتزاز عند التسبيح والعدّ", prefs.vibration(), new SwitchListener() {
            @Override public void onChanged(boolean value) { prefs.setVibration(value); }
        }));
        content.addView(Ui.space(c, 16));

        TextView note = Ui.t(c, "الإشعارات شغالة والتطبيق مقفول: كل الجدولة على مستوى النظام (AlarmManager) وبتعيد ضبط نفسها بعد كل إشعار. بعض الهواتف زي شاومي وأوبو بتمنع الإشعارات لما التطبيق مقفول، فاستخدم خيار «تشغيل في الخلفية بدون قيود» تحت.",
                10.5f, Palette.textFaint, Fonts.ui(c));
        content.addView(note);
        return sv;
    }

    private interface SwitchListener {
        void onChanged(boolean value);
    }

    private String everyLabel(int hours) {
        if (hours == 1) return "كل ساعة";
        if (hours == 2) return "كل ساعتين";
        if (hours == 3) return "كل ٣ ساعات";
        if (hours == 4) return "كل ٤ ساعات";
        return "كل " + Ui.arabicNum(hours) + " ساعات";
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
            TextView chip = Ui.t(c, labels[i], 12.5f, Palette.text, Fonts.ui(c));
            chip.setGravity(Gravity.CENTER);
            Ui.chipStyle(chip, on);
            chip.setPadding(0, dp(12), 0, dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            chip.setLayoutParams(lp);
            Ui.tapTarget(chip);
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
        Ui.tapTarget(row);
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
