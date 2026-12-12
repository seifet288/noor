package com.noor.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateScreen extends Screen {

    private TextView status;
    private TextView percent;
    private ProgressBar bar;
    private LinearLayout actionBox;
    private UpdateChecker.Info info;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean downloading;
    private volatile boolean cancelled;

    public UpdateScreen(MainActivity a) {
        super(a);
    }

    @Override protected View onCreate() {
        LinearLayout root = Ui.col(c);
        root.setBackgroundColor(Palette.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout bar0 = Ui.row(c);
        bar0.setPadding(dp(14), dp(12), dp(14), dp(8));
        android.widget.ImageView back = Ui.iconButton(c, R.drawable.ic_back, Palette.text);
        Ui.tapTarget(back);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.pop(); }
        });
        bar0.addView(back);
        TextView title = Ui.title(c, "تحديث التطبيق", 16, Palette.text);
        title.setPadding(dp(10), 0, 0, 0);
        bar0.addView(title);
        root.addView(bar0);

        ScrollView sv = new ScrollView(c);
        sv.setBackgroundColor(Palette.bg);
        LinearLayout content = Ui.col(c);
        content.setPadding(dp(18), dp(10), dp(18), dp(28));
        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout card = Ui.col(c);
        card.setBackground(Ui.bgStroke(Palette.surface, 18, Palette.stroke, 1, c));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        content.addView(card);

        status = Ui.t(c, "جارٍ التحقق من آخر إصدار…", 13, Palette.textMuted, Fonts.ui(c));
        card.addView(status);
        card.addView(Ui.space(c, 12));

        bar = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setVisibility(View.GONE);
        card.addView(bar);
        percent = Ui.t(c, "", 12, Palette.textFaint, Fonts.ui(c));
        percent.setVisibility(View.GONE);
        percent.setPadding(0, dp(6), 0, 0);
        card.addView(percent);

        actionBox = Ui.col(c);
        actionBox.setPadding(0, dp(16), 0, 0);
        card.addView(actionBox);

        content.addView(Ui.space(c, 14));
        TextView note = Ui.t(c, "التطبيق بيتأكد من الإصدار الجديد أول ما تفتحه وكل ٢٤ ساعة. التنزيل بيحصل جوه التطبيق، والتثبيت بتأكيد منك.", 10.5f, Palette.textFaint, Fonts.ui(c));
        content.addView(note);

        // an explicit check, so the state is never a guess
        TextView again = secondary("تحقق من التحديث");
        Ui.tapTarget(again);
        again.setPadding(0, dp(6), 0, dp(6));
        again.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                actionBox.removeAllViews();
                bar.setVisibility(View.GONE);
                percent.setVisibility(View.GONE);
                startCheck();
            }
        });
        content.addView(again);

        startCheck();
        return root;
    }

    private void startCheck() {
        status.setText("جارٍ التحقق من آخر إصدار…");
        UpdateChecker.check(c, new UpdateChecker.Callback() {
            @Override public void onResult(UpdateChecker.Info i, boolean newer, String error) {
                info = i;
                if (i != null && App.I != null) App.I.saveUpdateResult(i, newer);
                if (i == null) {
                    status.setText("تعذّر الوصول لخادم التحديثات. اتأكد من الإنترنت وحاول تاني.");
                    addRetry();
                    return;
                }
                if (!newer) {
                    status.setText("إنت على آخر إصدار (" + Ui.versionName(c) + ").");
                    return;
                }
                status.setText("الإصدار الجديد " + i.versionName + " متاح الآن."
                        + (i.size > 0 ? "  (" + UpdateLogic.megabytes(i.size) + ")" : ""));
                if (i.notes.length() > 0) {
                    TextView n = Ui.t(c, i.notes, 12, Palette.text, Fonts.ui(c));
                    n.setPadding(0, dp(10), 0, 0);
                    actionBox.addView(n);
                }
                addDownloadButton();
            }
        });
    }

    private void addRetry() {
        actionBox.removeAllViews();
        TextView again = primary("حاول تاني");
        Ui.tapTarget(again);
        again.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                actionBox.removeAllViews();
                startCheck();
            }
        });
        actionBox.addView(again);
    }

    private void addDownloadButton() {
        actionBox.removeAllViews();
        TextView btn = primary("تنزيل وتثبيت");
        Ui.tapTarget(btn);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { download(); }
        });
        actionBox.addView(btn);
    }

    private TextView secondary(String label) {
        TextView t = Ui.t(c, label, 13, Palette.textMuted, Fonts.ui(c));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(12), 0, dp(12));
        return t;
    }

    private TextView primary(String label) {
        TextView t = Ui.t(c, label, 14, 0xFFFFFFFF, Fonts.uiBold(c));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(14), 0, dp(14));
        t.setBackground(Ui.ripple(c, Palette.primary, 16, Ui.alpha(Palette.gold, 0.2f)));
        return t;
    }

    private void download() {
        if (info == null || downloading) return;
        downloading = true;
        actionBox.removeAllViews();
        bar.setVisibility(View.VISIBLE);
        percent.setVisibility(View.VISIBLE);
        bar.setProgress(0);
        percent.setText("٠٪");
        status.setText("بنزّل التحديث…");
        cancelled = false;
        TextView cancel = secondary("إلغاء التنزيل");
        Ui.tapTarget(cancel);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!downloading) return;
                cancelled = true;
                status.setText("بنجهّز الإلغاء…");
            }
        });
        actionBox.addView(cancel);

        new Thread(new Runnable() {
            @Override public void run() {
                final File out = new File(c.getExternalFilesDir(null), ApkProvider.NAME);
                File tmp = new File(out.getAbsolutePath() + ".part");
                String err = null;
                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(info.apkUrl).openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);
                    conn.setRequestProperty("Cache-Control", "no-cache");
                    conn.connect();
                    if (conn.getResponseCode() != 200) throw new Exception("HTTP " + conn.getResponseCode());
                    long total = conn.getContentLength();
                    InputStream in = conn.getInputStream();
                    FileOutputStream fo = new FileOutputStream(tmp);
                    byte[] buf = new byte[65536];
                    long done = 0;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        if (cancelled) throw new Exception("__cancel__");
                        fo.write(buf, 0, n);
                        done += n;
                        final int p = UpdateLogic.percent(done, total);
                        if (p >= 0) {
                            main.post(new Runnable() {
                                @Override public void run() {
                                    bar.setProgress(p);
                                    percent.setText(Ui.arabicNum(p) + "٪");
                                }
                            });
                        }
                    }
                    fo.close();
                    in.close();
                    conn.disconnect();
                    if (!UpdateLogic.complete(done, total)) throw new Exception("الملف ناقص");
                    if (out.exists()) out.delete();
                    if (!tmp.renameTo(out)) throw new Exception("مش قادر أحفظ الملف");
                } catch (Exception e) {
                    err = e.getMessage();
                    try { if (tmp.exists()) tmp.delete(); } catch (Exception ignored) { }
                }
                final boolean wasCancelled = "__cancel__".equals(err);
                final String fe = err;
                main.post(new Runnable() {
                    @Override public void run() {
                        downloading = false;
                        if (wasCancelled) {
                            status.setText("اتلغى التنزيل. تقدر تنزّل تاني وقت ما تحب.");
                            bar.setVisibility(View.GONE);
                            percent.setVisibility(View.GONE);
                            addDownloadButton();
                            return;
                        }
                        if (fe != null) {
                            status.setText("فشل التنزيل: " + fe);
                            bar.setVisibility(View.GONE);
                            percent.setVisibility(View.GONE);
                            addRetry();
                            return;
                        }
                        status.setText("التنزيل خلص. جارٍ فتح شاشة التثبيت…");
                        install();
                    }
                });
            }
        }).start();
    }

    private void install() {
        if (Build.VERSION.SDK_INT >= 26 && !c.getPackageManager().canRequestPackageInstalls()) {
            status.setText("محتاج إذن تثبيت التطبيقات من داخل نور. فعّله وارجع للتحديث.");
            actionBox.removeAllViews();
            TextView btn = primary("فتح إعدادات الإذن");
            Ui.tapTarget(btn);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try {
                        Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + c.getPackageName()));
                        c.startActivity(i);
                    } catch (Exception e) {
                        Ui.toast(c, "افتح الإعدادات > التطبيقات > نور > تثبيت تطبيقات غير معروفة");
                    }
                }
            });
            actionBox.addView(btn);
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(ApkProvider.uriFor(), "application/vnd.android.package-archive");
            i.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            status.setText("مش لاقي شاشة تثبيت على الجهاز ده.");
        }
    }
}
