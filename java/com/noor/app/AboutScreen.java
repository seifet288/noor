package com.noor.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class AboutScreen extends Screen {

    public AboutScreen(MainActivity a) {
        super(a);
    }

    /** What the published data file says, and when we last read it. */
    private String dataLine() {
        long at = prefs.remoteDataAt();
        StringBuilder b = new StringBuilder();
        if (at > 0L) {
            java.util.Calendar g = java.util.Calendar.getInstance();
            g.setTimeInMillis(at);
            b.append("آخر تحديث للبيانات: ").append(HijriDate.gregorian(g));
            b.append(" · الساعة ").append(TimeFmt.clock(at)).append("\n");
        } else {
            b.append("لسه مفيش تحديث بيانات — التطبيق بيستخدم تقويم الجهاز.\n");
        }
        if (RemoteData.current.hasMonths()) {
            b.append("فيه تصحيحات شهور مطبّقة من الملف (ملف بتاريخ ")
                    .append(RemoteData.current.updatedLabel()).append(").\n");
        }
        b.append("التطبيق بيقرأ ملف بيانات صغير كل ٢٤ ساعة. لو فيه تصحيح لطول شهر (٢٩ أو ٣٠ يوم) بيكسب على تقويم الجهاز، فمش محتاج نسخة جديدة عشان رمضان يبقى ٣٠ يوم.");
        return b.toString();
    }

    @Override
    protected View onCreate() {
        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView sv = new ScrollView(c);
        sv.setBackgroundColor(Palette.bg);
        sv.addView(root);

        LinearLayout bar = Ui.row(c);
        bar.setPadding(dp(14), dp(12), dp(14), dp(8));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar.addView(back);
        TextView title = Ui.title(c, "عن التطبيق", 16, Palette.text);
        title.setPadding(dp(10), 0, 0, 0);
        bar.addView(title);
        root.addView(bar);

        LinearLayout content = Ui.col(c);
        content.setPadding(dp(18), dp(10), dp(18), dp(28));
        root.addView(content);

        LinearLayout hero = Ui.col(c);
        hero.setBackground(Ui.gradient3(Palette.primary, Palette.primaryDeep, Palette.primary, 22, c));
        hero.setPadding(dp(20), dp(22), dp(20), dp(22));
        hero.addView(Ui.title(c, "نور NOOR", 22, 0xFFFBF7EC));
        hero.addView(Ui.t(c, "تطبيق إسلامي للاستخدام اليومي · الإصدار " + Ui.versionName(c), 11.5f, Ui.alpha(0xFFFFFFFF, 0.7f), Fonts.ui(c)));
        content.addView(hero);
        content.addView(Ui.space(c, 16));

        content.addView(block("مصادر المحتوى", "نص القرآن الكريم بالرسم العثماني وتفسير الميسر: AlQuran Cloud (api.alquran.cloud).\n"
                + "التلاوات الصوتية: everyayah.com — ١٢ قارئًا.\n"
                + "الأذكار: حصن المسلم للإمام سعيد بن علي بن وهف القحطاني (hisnmuslim.com).\n"
                + "قصص الأنبياء: كتاب قصص الأنبياء للإمام ابن كثير، نص من ويكي مصدر.\n"
                + "الريلز: فيديوهات من ويكيميديا كومنز بتراخيص مفتوحة، وكل فيديو يعرض اسمه ومؤلفه وترخيصه داخل التطبيق.\n"
                + "صوت الأذان: تسجيل \"The Adhan - Muslim Call to Prayer\" للمؤذن Aaqib Azeez، مرفوع على ويكيميديا كومنز بترخيص CC0 (الملكية العامة).\n"
                + "تذكير الصلاة على النبي: تسجيل صوتي خاص بالتطبيق."));
        content.addView(Ui.space(c, 12));
        content.addView(block("ملاحظة عن التاريخ الهجري", "التاريخ الهجري داخل التطبيق من تقويم أم القرى على الجهاز، وقد يختلف يومًا واحدًا عن التقويم الرسمي المعتمد على رؤية الهلال. ولو نزل تصحيح من ملف البيانات، التصحيح ده هو اللي بيتّبع."));
        content.addView(Ui.space(c, 12));
        content.addView(block("بيانات التقويم", dataLine()));
        content.addView(Ui.space(c, 12));
        content.addView(block("مواقيت الصلاة", "تُحسب على الجهاز حسب إحداثيات مدينتك وطريقة الحساب المختارة. الافتراضي في مصر: الهيئة المصرية العامة للمساحة."));
        content.addView(Ui.space(c, 12));
        TextView by = Ui.t(c, "تطوير سيف سيد", 12.5f, Palette.goldDeep, Fonts.uiBold(c));
        by.setGravity(android.view.Gravity.CENTER);
        by.setPadding(0, dp(6), 0, dp(10));
        content.addView(by);
        content.addView(block("الخصوصية", "التطبيق لا يرسل بياناتك لأي جهة. الموقع يُستخدم فقط لحساب المواقيت، وكل الإعدادات والمفضلة محفوظة على جهازك."));
        return sv;
    }

    private View block(String title, String body) {
        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.addView(Ui.title(c, title, 13.5f, Palette.goldDeep));
        TextView t = Ui.t(c, body, 12, Palette.textMuted, Fonts.ui(c));
        t.setPadding(0, dp(6), 0, 0);
        t.setLineSpacing(Ui.dpf(c, 5), 1f);
        card.addView(t);
        return card;
    }
}
