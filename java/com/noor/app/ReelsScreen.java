package com.noor.app;

import android.content.Intent;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.List;

public class ReelsScreen extends Screen implements TextureView.SurfaceTextureListener {

    private TextureView texture;
    private MediaPlayer player;
    private FrameLayout root;
    private LinearLayout textBox, actionCol;
    private ProgressBar loader;
    private TextView likeIcon, saveIcon, counter, errorText;
    private int index = 0;
    private int videoW = 0, videoH = 0;
    private boolean prepared = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private List<ReelsRepo.Reel> reels;

    public ReelsScreen(MainActivity a) {
        super(a);
    }

    @Override public int tab() { return 2; }

    @Override
    protected View onCreate() {
        reels = App.I.reels.reels;
        root = new FrameLayout(c);
        root.setBackgroundColor(0xFF000000);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        texture = new TextureView(c);
        root.addView(texture, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        texture.setSurfaceTextureListener(this);

        loader = new ProgressBar(c);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(38), dp(38));
        lp.gravity = Gravity.CENTER;
        root.addView(loader, lp);

        errorText = Ui.t(c, "", 13, 0xFFFFFFFF, Fonts.ui(c));
        errorText.setGravity(Gravity.CENTER);
        errorText.setPadding(dp(30), dp(30), dp(30), dp(30));
        errorText.setVisibility(View.GONE);
        FrameLayout.LayoutParams ep = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ep.gravity = Gravity.CENTER;
        root.addView(errorText, ep);

        // top bar
        LinearLayout top = Ui.row(c);
        top.setPadding(dp(16), dp(16), dp(16), dp(10));
        top.setBackground(Ui.gradient(0x99000000, 0x00000000, 0, c, true));
        TextView title = Ui.title(c, "الريلز", 16, 0xFFFFFFFF);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView info = Ui.t(c, "اسحب لفوق للي بعده", 10.5f, 0xCCFFFFFF, Fonts.ui(c));
        info.setBackground(Ui.bg(0x33FFFFFF, 10, c));
        info.setPadding(dp(9), dp(4), dp(9), dp(4));
        info.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.dialog(c).setTitle("عن الريلز")
                        .setMessage(App.I.reels.source + "\n\nاسحب لفوق أو لتحت للتنقل بين السور، ودوس على المقطع للإيقاف والتشغيل.")
                        .setPositiveButton("تم", null).show();
            }
        });
        top.addView(info);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.gravity = Gravity.TOP;
        root.addView(top, tp);

        // bottom text
        textBox = Ui.col(c);
        textBox.setPadding(dp(78), dp(14), dp(18), dp(20));
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.gravity = Gravity.BOTTOM;
        root.addView(textBox, bp);

        // actions
        actionCol = Ui.col(c);
        actionCol.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(dp(58), ViewGroup.LayoutParams.WRAP_CONTENT);
        ap.gravity = Gravity.BOTTOM | Gravity.LEFT;
        ap.leftMargin = dp(10);
        ap.bottomMargin = dp(70);
        root.addView(actionCol, ap);

        likeIcon = action(R.drawable.ic_heart, "إعجاب", new Runnable() {
            @Override public void run() {
                ReelsRepo.Reel r = current();
                if (r == null) return;
                prefs.toggleSet("likes", String.valueOf(r.id));
                refreshActions();
            }
        });
        saveIcon = action(R.drawable.ic_bookmark, "حفظ", new Runnable() {
            @Override public void run() {
                ReelsRepo.Reel r = current();
                if (r == null) return;
                prefs.toggleFav("reel:" + r.id);
                refreshActions();
                Ui.toast(c, prefs.isFav("reel:" + r.id) ? "أُضيف إلى المفضلة" : "أُزيل من المفضلة");
            }
        });
        action(R.drawable.ic_share, "مشاركة", new Runnable() {
            @Override public void run() {
                ReelsRepo.Reel r = current();
                if (r == null) return;
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                StringBuilder sb = new StringBuilder("سورة " + r.title);
                if (r.artist != null && r.artist.length() > 0) sb.append("\n").append(r.artist);
                if (r.page != null && r.page.length() > 0) sb.append("\n").append(r.page);
                i.putExtra(Intent.EXTRA_TEXT, sb.toString());
                c.startActivity(Intent.createChooser(i, "مشاركة المقطع"));
            }
        });

        root.setClickable(true);
        root.setOnTouchListener(new View.OnTouchListener() {
            private float downY, downX;
            private long downAt;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downY = e.getY();
                        downX = e.getX();
                        downAt = System.currentTimeMillis();
                        return true;
                    case MotionEvent.ACTION_UP:
                        float dy = e.getY() - downY;
                        float dx = e.getX() - downX;
                        long dt = Math.max(1, System.currentTimeMillis() - downAt);
                        if (Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > dp(70)) {
                            move(dy < 0 ? 1 : -1);
                        } else if (Math.abs(dy) < dp(14) && Math.abs(dx) < dp(14)) {
                            togglePlay();
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                }
                return false;
            }
        });

        render();
        return root;
    }

    private TextView action(int icon, String label, final Runnable r) {
        LinearLayout box = Ui.col(c);
        box.setGravity(Gravity.CENTER);
        box.setPadding(0, dp(10), 0, dp(10));
        final android.widget.ImageView iv = Ui.icon(c, icon, 0xFFFFFFFF, 26);
        box.addView(iv);
        TextView t = Ui.t(c, label, 9.5f, 0xCCFFFFFF, Fonts.ui(c));
        t.setPadding(0, dp(3), 0, 0);
        box.addView(t);
        box.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                r.run();
                Ui.bounce(iv);
                v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            }
        });
        actionCol.addView(box);
        return t;
    }

    private ReelsRepo.Reel current() {
        if (reels == null || reels.isEmpty()) return null;
        return reels.get(Math.max(0, Math.min(reels.size() - 1, index)));
    }

    private void render() {
        ReelsRepo.Reel r = current();
        if (r == null) {
            errorText.setText("لا توجد فيديوهات متاحة حاليًا.");
            errorText.setVisibility(View.VISIBLE);
            loader.setVisibility(View.GONE);
            return;
        }
        textBox.removeAllViews();
        TextView title = Ui.title(c, "سورة " + r.title, 15, 0xFFFFFFFF);
        textBox.addView(title);
        String by = r.artist != null && r.artist.length() > 0 ? r.artist
                : (r.reciter != null && r.reciter.length() > 0 ? r.reciter : "تلاوة من everyayah.com");
        TextView artist = Ui.t(c, by, 11, 0xCCFFFFFF, Fonts.ui(c));
        artist.setPadding(0, dp(4), 0, 0);
        textBox.addView(artist);
        String src = r.license != null && r.license.length() > 0 ? r.license : "everyayah.com";
        TextView lic = Ui.t(c, src + " · " + Ui.arabicNum(index + 1) + "/" + Ui.arabicNum(reels.size()),
                10, Palette.gold, Fonts.ui(c));
        lic.setPadding(0, dp(6), 0, 0);
        lic.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ReelsRepo.Reel rr = current();
                if (rr == null) return;
                String page = rr.page;
                if (page != null && page.length() > 0) {
                    try {
                        c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(page)));
                        return;
                    } catch (Exception ignored) { }
                }
                Ui.dialog(c).setTitle("مصدر المقطع")
                        .setMessage(App.I.reels.source)
                        .setPositiveButton("تم", null).show();
            }
        });
        textBox.addView(lic);
        refreshActions();
        load(r);
    }

    private void refreshActions() {
        ReelsRepo.Reel r = current();
        if (r == null) return;
        boolean liked = prefs.inSet("likes", String.valueOf(r.id));
        boolean saved = prefs.isFav("reel:" + r.id);
        android.widget.ImageView like = (android.widget.ImageView) ((LinearLayout) actionCol.getChildAt(0)).getChildAt(0);
        like.setImageResource(liked ? R.drawable.ic_heart_fill : R.drawable.ic_heart);
        like.setColorFilter(liked ? 0xFFE2574C : 0xFFFFFFFF);
        android.widget.ImageView save = (android.widget.ImageView) ((LinearLayout) actionCol.getChildAt(1)).getChildAt(0);
        save.setImageResource(saved ? R.drawable.ic_bookmark_fill : R.drawable.ic_bookmark);
        save.setColorFilter(saved ? Palette.gold : 0xFFFFFFFF);
    }

    private void load(ReelsRepo.Reel r) {
        release();
        prepared = false;
        loader.setVisibility(View.VISIBLE);
        errorText.setVisibility(View.GONE);
        try {
            player = new MediaPlayer();
            if (r.file != null && r.file.length() > 0) {
                java.io.File cached = new java.io.File(c.getCacheDir(),
                        r.file.replace('/', '_'));
                if (!cached.exists() || cached.length() == 0) {
                    java.io.InputStream in = c.getAssets().open(r.file);
                    java.io.FileOutputStream fo = new java.io.FileOutputStream(cached);
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) fo.write(buf, 0, n);
                    fo.close();
                    in.close();
                }
                player.setDataSource(cached.getAbsolutePath());
            } else {
                player.setDataSource(r.url);
            }
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer mp) {
                    prepared = true;
                    loader.setVisibility(View.GONE);
                    videoW = mp.getVideoWidth();
                    videoH = mp.getVideoHeight();
                    updateTransform();
                    mp.setLooping(true);
                    mp.start();
                    TouchSound.reelsPlaying = true;
                }
            });
            player.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() {
                @Override public void onVideoSizeChanged(MediaPlayer mp, int width, int height) {
                    videoW = width;
                    videoH = height;
                    updateTransform();
                }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer mp, int what, int extra) {
                    loader.setVisibility(View.GONE);
                    errorText.setText("تعذّر تحميل هذا المقطع. تأكد من الإنترنت أو جرّب مقطعًا آخر بالسحب.");
                    errorText.setVisibility(View.VISIBLE);
                    return true;
                }
            });
            player.prepareAsync();
        } catch (Exception e) {
            loader.setVisibility(View.GONE);
            errorText.setText("تعذّر تحميل هذا المقطع. تحقق من اتصال الإنترنت.");
            errorText.setVisibility(View.VISIBLE);
        }
    }

    private void updateTransform() {
        if (texture == null || videoW == 0 || videoH == 0) return;
        float viewW = texture.getWidth();
        float viewH = texture.getHeight();
        if (viewW == 0 || viewH == 0) return;
        // fit the whole frame inside the view (letterbox), never crop the ayah text
        float scale = Math.min(viewW / videoW, viewH / videoH);
        float dx = (viewW - videoW * scale) / 2f;
        float dy = (viewH - videoH * scale) / 2f;
        Matrix m = new Matrix();
        m.setScale(scale, scale);
        m.postTranslate(dx, dy);
        texture.setTransform(m);
    }

    private void togglePlay() {
        if (player == null || !prepared) return;
        if (player.isPlaying()) { player.pause(); TouchSound.reelsPlaying = false; }
        else { player.start(); TouchSound.reelsPlaying = true; }
    }

    private void move(int delta) {
        if (reels == null || reels.isEmpty()) return;
        int next = index + delta;
        if (next < 0) { Ui.toast(c, "أول مقطع"); return; }
        if (next >= reels.size()) { Ui.toast(c, "آخر مقطع"); return; }
        index = next;
        render();
    }

    private void release() {
        if (player != null) {
            try { player.reset(); player.release(); } catch (Exception ignored) { }
            player = null;
        }
        TouchSound.reelsPlaying = false;
        prepared = false;
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int width, int height) {
        if (player != null) {
            player.setSurface(new Surface(st));
        }
        handler.post(new Runnable() {
            @Override public void run() {
                updateTransform();
                if (player == null) render();
            }
        });
    }

    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int width, int height) {
        updateTransform();
    }

    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        release();
        return true;
    }

    @Override public void onSurfaceTextureUpdated(SurfaceTexture st) {}

    @Override public void onShow() {
        if (player != null && prepared) { player.start(); TouchSound.reelsPlaying = true; }
    }

    @Override public void onHide() {
        if (player != null && prepared && player.isPlaying()) player.pause();
        TouchSound.reelsPlaying = false;
    }
}
