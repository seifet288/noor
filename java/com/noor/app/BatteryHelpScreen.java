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

public class BatteryHelpScreen extends Screen {

    private TextView batteryState, dndState;

    public BatteryHelpScreen(MainActivity a) {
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

        LinearLayout header = Ui.row(c);
        header.setPadding(dp(18), dp(14), dp(18), dp(10));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        header.addView(back);
        LinearLayout titles = Ui.col(c);
        titles.setPadding(dp(10), 0, 0, 0);
        titles.addView(Ui.title(c, "تشغيل الإشعارات دائمًا", 20, Palette.text));
        titles.addView(Ui.t(c, "شاومي · أوبو · ريلمي · فيفو · سامسونج", 11.5f, Palette.textMuted, Fonts.ui(c)));
        header.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(header);

        LinearLayout content = Ui.col(c);
        content.setPadding(dp(18), 0, dp(18), dp(28));
        root.addView(content);

        content.addView(statusCard("استثناء تحسين البطارية",
                "لازم يكون مفعّل عشان النظام مايقفلش التطبيق ويوقّف الأذان.",
                new Runnable() {
                    @Override public void run() {
                        try {
                            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:" + c.getPackageName()));
                            c.startActivity(i);
                        } catch (Exception e) {
                            openAppDetails();
                        }
                    }
                }, true));

        content.addView(statusCard("الأذان في وضع عدم الإزعاج",
                "بدون الإذن ده، الأذان بيتكتم لو الفون في وضع عدم الإزعاج (DND).",
                new Runnable() {
                    @Override public void run() {
                        try {
                            c.startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                        } catch (Exception ignored) { }
                    }
                }, false));

        content.addView(sectionTitle("خطوات كل ماركة"));
        content.addView(brandCard("شاومي / Redmi (MIUI · HyperOS)", new String[]{
                "الإعدادات ← التطبيقات ← إدارة التطبيقات ← نور",
                "فعّل «التشغيل التلقائي» (Autostart)",
                "فعّل «عرض النوافذ المنبثقة» و«التشغيل في الخلفية»",
                "البطارية ← بدون قيود (No restrictions)",
                "من قائمة التطبيقات الحديثة: اسحب نور لتحت واقفلها 🔒"
        }));
        content.addView(brandCard("أوبو / ريلمي (ColorOS)", new String[]{
                "الإعدادات ← البطارية ← تحسين البطارية ← نور ← اسمح بالتشغيل في الخلفية",
                "الإعدادات ← التطبيقات ← نور ← استخدام البطارية ← اسمح بالنشاط في الخلفية",
                "من قائمة التطبيقات الحديثة: اقفل نور 🔒"
        }));
        content.addView(brandCard("فيفو (Funtouch · OriginOS)", new String[]{
                "i Manager ← إدارة التطبيقات ← التشغيل التلقائي ← فعّل نور",
                "الإعدادات ← البطارية ← استخدام البطارية عالي الخلفية ← اسمح",
                "من قائمة التطبيقات الحديثة: اقفل نور 🔒"
        }));
        content.addView(brandCard("سامسونج (One UI)", new String[]{
                "الإعدادات ← العناية بالبطارية ← حدود استخدام الخلفية ← نور ← لا تقيّد",
                "الإعدادات ← التطبيقات ← نور ← البطارية ← غير مقيّد"
        }));

        TextView note = Ui.t(c, "بعد الخطوات دي، جرّب تقفل التطبيق وتستنى أقرب أذان. لو الإشعار لسه بيتأخر، ارجع للشاشة دي وشوف إن الاستثناءين مفعّلين.",
                10.5f, Palette.textFaint, Fonts.ui(c));
        note.setPadding(0, dp(14), 0, 0);
        content.addView(note);

        TextView open = Ui.title(c, "افتح إعدادات التطبيق", 13, Palette.text);
        open.setGravity(Gravity.CENTER);
        open.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surface, 16, Palette.stroke, 1, c), Ui.alpha(Palette.gold, 0.15f)));
        open.setPadding(0, dp(14), 0, dp(14));
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        op.topMargin = dp(16);
        open.setLayoutParams(op);
        open.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openAppDetails(); }
        });
        content.addView(open);
        return sv;
    }

    private void openAppDetails() {
        try {
            c.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + c.getPackageName())));
        } catch (Exception e) {
            Ui.toast(c, "افتح إعدادات النظام وابحث عن نور");
        }
    }

    private boolean batteryExempt() {
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean dndGranted() {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm != null && nm.isNotificationPolicyAccessGranted();
        } catch (Throwable t) {
            return false;
        }
    }

    private View statusCard(String title, String sub, final Runnable action, boolean battery) {
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c));
        card.setPadding(dp(14), dp(14), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        LinearLayout top = Ui.row(c);
        top.addView(Ui.title(c, title, 13.5f, Palette.text), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView state = Ui.t(c, "", 11.5f, Palette.goldDeep, Fonts.uiBold(c));
        state.setBackground(Ui.bg(Palette.goldSoft, 10, c));
        state.setPadding(dp(10), dp(4), dp(10), dp(4));
        top.addView(state);
        card.addView(top);

        if (battery) batteryState = state; else dndState = state;
        refresh(state, battery ? batteryExempt() : dndGranted());

        TextView s = Ui.t(c, sub, 10.5f, Palette.textMuted, Fonts.ui(c));
        s.setPadding(0, dp(8), 0, dp(10));
        card.addView(s);

        TextView btn = Ui.title(c, "افتح الإعدادات", 12, Palette.text);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.rippleDrawable(c, Ui.bgStroke(Palette.surfaceAlt, 14, Palette.stroke, 1, c), Ui.alpha(Palette.gold, 0.15f)));
        btn.setPadding(0, dp(11), 0, dp(11));
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        card.addView(btn);
        return card;
    }

    private void refresh(TextView state, boolean on) {
        state.setText(on ? "مفعّل" : "مش مفعّل");
        state.setTextColor(on ? Palette.goldDeep : 0xFFD9756B);
    }

    private View sectionTitle(String s) {
        TextView t = Ui.title(c, s, 14, Palette.gold);
        t.setPadding(dp(2), dp(14), dp(2), dp(8));
        return t;
    }

    private View brandCard(String brand, String[] steps) {
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);
        card.addView(Ui.title(c, brand, 12.5f, Palette.text));
        for (int i = 0; i < steps.length; i++) {
            TextView step = Ui.t(c, (i + 1) + ". " + steps[i], 11, Palette.textMuted, Fonts.ui(c));
            step.setPadding(0, dp(7), 0, 0);
            card.addView(step);
        }
        return card;
    }

    @Override public void onShow() {
        if (batteryState != null) refresh(batteryState, batteryExempt());
        if (dndState != null) refresh(dndState, dndGranted());
        // granting DND access changes the prayer channel, so rebuild the channels
        Notifications.ensureChannels(c);
    }
}
