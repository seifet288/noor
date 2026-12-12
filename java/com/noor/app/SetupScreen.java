package com.noor.app;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * First-run permission pass: shows exactly which permission is missing and a button that opens
 * the right system screen. Every state is re-read from the system, so it updates the moment the
 * user comes back from a settings screen or answers the permission dialog.
 */
public class SetupScreen extends Screen {

    private LinearLayout rows;
    private boolean checkFailed;
    private TextView stamp;

    public SetupScreen(MainActivity a) {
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

        LinearLayout header = Ui.col(c);
        header.setPadding(dp(18), dp(18), dp(18), dp(8));
        header.addView(Ui.title(c, "خلّي التنبيهات تشتغل", 22, Palette.text));
        header.addView(Ui.t(c, "نور محتاج الإذنات دي عشان الأذان وإشعارات الصلاة يوصلوك في وقتهم.",
                11.5f, Palette.textMuted, Fonts.ui(c)));
        root.addView(header);

        rows = Ui.col(c);
        rows.setPadding(dp(18), 0, dp(18), dp(18));
        root.addView(rows);
        fill();
        return sv;
    }

    /** Re-reads every permission from the system and rebuilds the list. */
    public void refresh() {
        if (rows != null) fill();
    }

    private void fill() {
        rows.removeAllViews();
        checkFailed = false;

        boolean notif = notificationsGranted();
        boolean exact = exactAlarmsOk();
        boolean battery = batteryExempt();
        boolean dnd = dndGranted();
        boolean blocked = !notif && notifBlocked();

        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US);
        TextView refreshRow = Ui.t(c, "اتفحص دلوقتي " + fmt.format(new java.util.Date())
                + " · الحالة بتتحدّث لوحدها، أو دوس هنا.",
                10.5f, Palette.gold, Fonts.uiBold(c));
        stamp = refreshRow;
        refreshRow.setPadding(dp(2), 0, dp(2), dp(12));
        Ui.tapTarget(refreshRow);
        refreshRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                fill();
                Ui.toast(c, "تم تحديث الحالة");
            }
        });
        rows.addView(refreshRow);

        if (blocked) {
            rows.addView(permCard("إشعارات التطبيق", false, "ممنوع من النظام",
                    "الإذن اتمنع خلاص من النظام، فلازم يتفعّل من إعدادات التطبيق: الإشعارات ← السماح.",
                    "افتح إعدادات التطبيق", new Runnable() {
                        @Override public void run() { openAppDetails(); }
                    }));
        } else {
            rows.addView(permCard("إشعارات التطبيق", notif, notif ? "مفعّل" : "مش مفعّل",
                    "من غيرها مش هيوصلك أي إشعار (أندرويد ١٣ وأحدث).",
                    "افتح الإعداد", new Runnable() {
                        @Override public void run() {
                            if (Build.VERSION.SDK_INT >= 33) {
                                prefs.setNotifAsked(true);
                                act.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 4301);
                            } else {
                                openAppDetails();
                            }
                        }
                    }));
        }

        rows.addView(permCard("منبهات دقيقة", exact, exact ? "مفعّل" : "مش مفعّل",
                "عشان الأذان ييجي في وقته بالظبط مش متأخر.",
                "افتح الإعداد", new Runnable() {
                    @Override public void run() {
                        try {
                            if (Build.VERSION.SDK_INT >= 31) {
                                act.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:" + c.getPackageName())));
                            } else {
                                openAppDetails();
                            }
                        } catch (Exception e) { openAppDetails(); }
                    }
                }));

        rows.addView(permCard("تشغيل في الخلفية بدون قيود", battery, battery ? "مفعّل" : "مش مفعّل",
                "عشان النظام مايقفلش التطبيق ويوقف الأذان.",
                "افتح الإعداد", new Runnable() {
                    @Override public void run() {
                        try {
                            act.startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:" + c.getPackageName())));
                        } catch (Exception e) { openAppDetails(); }
                    }
                }));

        rows.addView(permCard("الأذان في وضع عدم الإزعاج", dnd, dnd ? "مفعّل" : "مش مفعّل",
                "بدون الإذن ده الأذان بيتكتم لو الفون في DND.",
                "افتح الإعداد", new Runnable() {
                    @Override public void run() {
                        try {
                            act.startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                        } catch (Exception ignored) { }
                    }
                }));

        if (checkFailed) {
            LinearLayout warn = Ui.col(c);
            warn.setBackground(Ui.bgStroke(Palette.surface, 14, Palette.stroke, 1, c));
            warn.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wp.bottomMargin = dp(10);
            warn.setLayoutParams(wp);
            warn.addView(Ui.t(c, "تعذّر التحقق من بعض الإذونات. جرّب تاني.", 11.5f, 0xFFD9756B, Fonts.uiBold(c)));
            TextView retry = Ui.title(c, "إعادة المحاولة", 12, 0xFFFFFFFF);
            retry.setGravity(Gravity.CENTER);
            retry.setBackground(Ui.ripple(c, Palette.primary, 12, Ui.alpha(0xFFFFFFFF, 0.2f)));
            retry.setPadding(0, dp(10), 0, dp(10));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.topMargin = dp(10);
            retry.setLayoutParams(rp);
            Ui.tapTarget(retry);
            retry.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { fill(); }
            });
            warn.addView(retry);
            rows.addView(warn);
        }

        TextView more = Ui.t(c, "فيه خطوات زيادة لشاومي وأوبو وفيفو (Autostart وقفل التطبيق) — موجودة في الإعدادات ← تشغيل الإشعارات على شاومي/أوبو/فيفو.",
                10.5f, Palette.textFaint, Fonts.ui(c));
        more.setPadding(dp(2), dp(10), dp(2), 0);
        rows.addView(more);

        boolean all = notif && exact && battery;
        if (all) prefs.setSetupDone(true);
        TextView done = Ui.title(c, all ? "تمام، التنبيهات جاهزة ✓" : "تمام، كمّل الباقي لما تقدر", 14,
                all ? 0xFFFFFFFF : Palette.text);
        done.setGravity(Gravity.CENTER);
        done.setBackground(Ui.ripple(c, all ? Palette.primary : Palette.surfaceAlt, 16, Ui.alpha(0xFFFFFFFF, 0.2f)));
        done.setPadding(0, dp(15), 0, dp(15));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        done.setLayoutParams(lp);
        Ui.tapTarget(done);
        done.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                App.I.prefs.setSetupDone(true);
                if (!App.I.prefs.cityChosen()) act.replace(new CityPickerScreen(act, null, false));
                else act.pop();
            }
        });
        rows.addView(done);
    }

    private View permCard(String title, boolean ok, String stateText, String why, String buttonText, final Runnable action) {
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c));
        card.setPadding(dp(14), dp(13), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        LinearLayout top = Ui.row(c);
        top.addView(Ui.title(c, title, 13.5f, Palette.text), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView state = Ui.t(c, stateText, 11.5f, ok ? Palette.goldDeep : 0xFFD9756B, Fonts.uiBold(c));
        state.setBackground(Ui.bg(Palette.goldSoft, 10, c));
        state.setPadding(dp(10), dp(4), dp(10), dp(4));
        top.addView(state);
        card.addView(top);

        TextView s = Ui.t(c, why, 10.5f, Palette.textMuted, Fonts.ui(c));
        s.setPadding(0, dp(8), 0, 0);
        card.addView(s);

        if (!ok) {
            TextView btn = Ui.title(c, buttonText, 12, 0xFFFFFFFF);
            btn.setGravity(Gravity.CENTER);
            btn.setBackground(Ui.ripple(c, Palette.primary, 12, Ui.alpha(0xFFFFFFFF, 0.2f)));
            btn.setPadding(0, dp(11), 0, dp(11));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.topMargin = dp(10);
            btn.setLayoutParams(bp);
            Ui.tapTarget(btn);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    action.run();
                    if (rows != null) rows.postDelayed(new Runnable() {
                        @Override public void run() { refresh(); }
                    }, 900);
                }
            });
            card.addView(btn);
        }
        return card;
    }

    private void openAppDetails() {
        try {
            act.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + c.getPackageName())));
        } catch (Exception ignored) { }
    }

    private boolean notificationsGranted() {
        if (Build.VERSION.SDK_INT < 33) return true;
        try {
            return c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            checkFailed = true;
            return false;
        }
    }

    /** True once the user has said no for good: the system will not show the dialog again. */
    private boolean notifBlocked() {
        if (Build.VERSION.SDK_INT < 33) return false;
        try {
            if (!prefs.notifAsked()) return false;
            return !act.shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS");
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean exactAlarmsOk() {
        try {
            if (Build.VERSION.SDK_INT < 31) return true;
            android.app.AlarmManager am = (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) { checkFailed = true; return false; }
            return am.canScheduleExactAlarms();
        } catch (Throwable t) {
            checkFailed = true;
            return false;
        }
    }

    private boolean batteryExempt() {
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (pm == null) { checkFailed = true; return false; }
            return pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Throwable t) {
            checkFailed = true;
            return false;
        }
    }

    private boolean dndGranted() {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) { checkFailed = true; return false; }
            return nm.isNotificationPolicyAccessGranted();
        } catch (Throwable t) {
            checkFailed = true;
            return false;
        }
    }

    @Override public void onShow() {
        refresh();
    }
}
