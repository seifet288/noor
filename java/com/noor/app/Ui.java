package com.noor.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

public final class Ui {

    /** Views that already carry the press animation, so it is never attached twice. */
    private static final java.util.WeakHashMap<View, Boolean> PRESS_ATTACHED = new java.util.WeakHashMap<>();

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable bg(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(dpf(c, radiusDp));
        return d;
    }

    public static float dpf(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    public static GradientDrawable bgStroke(int color, float radiusDp, int strokeColor, float strokeDp, Context c) {
        GradientDrawable d = bg(color, radiusDp, c);
        d.setStroke(Math.max(1, dp(c, strokeDp)), strokeColor);
        return d;
    }

    public static GradientDrawable gradient(int from, int to, float radiusDp, Context c, boolean vertical) {
        GradientDrawable d = new GradientDrawable(
                vertical ? GradientDrawable.Orientation.TOP_BOTTOM : GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{from, to});
        d.setCornerRadius(dpf(c, radiusDp));
        return d;
    }

    public static GradientDrawable gradient3(int a, int b, int cc, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{a, b, cc});
        d.setCornerRadius(dpf(c, radiusDp));
        return d;
    }

    public static RippleDrawable ripple(Context c, int color, float radiusDp, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), bg(color, radiusDp, c), null);
    }

    public static RippleDrawable rippleDrawable(Context c, android.graphics.drawable.Drawable content, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    public static TextView t(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(tf);
        v.setIncludeFontPadding(false);
        v.setLineSpacing(dpf(c, 4), 1f);
        return v;
    }

    public static TextView body(Context c, CharSequence s, float sp, int color) {
        return t(c, s, sp, color, Fonts.ui(c));
    }

    public static TextView title(Context c, CharSequence s, float sp, int color) {
        return t(c, s, sp, color, Fonts.uiBold(c));
    }

    public static TextView quran(Context c, CharSequence s, float sp, int color) {
        TextView v = t(c, s, sp, color, Fonts.quran(c));
        v.setLineSpacing(dpf(c, 10), 1f);
        return v;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpw(float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.weight = weight;
        return p;
    }

    public static Space space(Context c, float h) {
        Space s = new Space(c);
        s.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, h)));
        return s;
    }

    public static View divider(Context c) {
        View v = new View(c);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f)));
        v.setLayoutParams(p);
        v.setBackgroundColor(Palette.divider);
        return v;
    }

    public static ImageView icon(Context c, int res, int tint, float sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(tint);
        int s = dp(c, sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return iv;
    }

    /** Header icon: a 26dp glyph inside a 48dp touch target. */
    public static ImageView iconButton(Context c, int res, int tint) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(tint);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int box = dp(c, 48);
        int pad = dp(c, 11);
        iv.setPadding(pad, pad, pad, pad);
        iv.setLayoutParams(new LinearLayout.LayoutParams(box, box));
        pressFeedback(iv);
        return iv;
    }

    /** Start margin on an icon button's existing layout params. */
    public static void marginStart(View v, int px) {
        if (v.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            ((LinearLayout.LayoutParams) v.getLayoutParams()).setMarginStart(px);
        }
    }

    /** Makes a small view a full 48dp touch target without changing how it looks. */
    public static void tapTarget(View v) {
        if (v == null) return;
        int min = dp(v.getContext(), 48);
        v.setMinimumWidth(min);
        v.setMinimumHeight(min);
        v.setClickable(true);
        pressFeedback(v);
    }

    /**
     * The one press animation for the whole app: the element shrinks to 0.96 in 90ms and
     * settles back in 140ms. The listener returns false, so the click and any list scrolling
     * happen at full speed; this is only what the eye sees.
     */
    public static void pressFeedback(final View v) {
        if (v == null) return;
        synchronized (PRESS_ATTACHED) {
            if (PRESS_ATTACHED.containsKey(v)) return;
            PRESS_ATTACHED.put(v, Boolean.TRUE);
        }
        // No extra foreground layer: a mask-less ripple is not clipped to the view and showed
        // up as a second circle behind the buttons. Elements keep their own background ripple.

        v.setOnTouchListener(new View.OnTouchListener() {
            private float dx, dy;
            private boolean dragged;
            @Override public boolean onTouch(View view, android.view.MotionEvent e) {
                switch (e.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        dx = e.getRawX();
                        dy = e.getRawY();
                        dragged = false;
                        view.animate().cancel();
                        view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90)
                                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
                        break;
                    case android.view.MotionEvent.ACTION_MOVE:
                        if (Math.abs(e.getRawX() - dx) > dp(view.getContext(), 12)
                                || Math.abs(e.getRawY() - dy) > dp(view.getContext(), 12)) {
                            dragged = true;
                        }
                        break;
                    case android.view.MotionEvent.ACTION_UP:
                        settle(view);
                        if (!dragged) TouchSound.play();
                        break;
                    case android.view.MotionEvent.ACTION_CANCEL:
                        settle(view);
                        break;
                }
                return false;
            }

            private void settle(View view) {
                view.animate().cancel();
                view.animate().scaleX(1f).scaleY(1f).setDuration(140)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            }
        });
    }

    /** Kept for older call sites: the click sound is part of pressFeedback now. */
    public static void soundOnTap(final View v) {
        pressFeedback(v);
    }

    /** Chip/row selection: gold fill, gold text and a gold edge when on; muted when off. */
    public static void chipStyle(TextView chip, boolean on) {
        tapTarget(chip);
        Context ctx = chip.getContext();
        if (on) {
            chip.setBackground(rippleDrawable(ctx, bgStroke(Palette.goldSoft, 16, Palette.gold, 1, ctx), alpha(Palette.gold, 0.18f)));
            chip.setTextColor(Palette.gold);
            chip.setTypeface(Fonts.uiBold(ctx));
        } else {
            chip.setBackground(rippleDrawable(ctx, bgStroke(Palette.surfaceAlt, 16, Palette.stroke, 1, ctx), alpha(Palette.gold, 0.12f)));
            chip.setTextColor(Palette.text);
            chip.setTypeface(Fonts.ui(ctx));
        }
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(bgStroke(Palette.surface, 22, Palette.stroke, 1, c));
        l.setPadding(dp(c, 18), dp(c, 18), dp(c, 18), dp(c, 18));
        l.setElevation(dpf(c, 1.5f));
        return l;
    }

    public static LinearLayout screen(Context c) {
        LinearLayout l = col(c);
        l.setBackgroundColor(Palette.bg);
        l.setPadding(dp(c, 18), dp(c, 8), dp(c, 18), dp(c, 28));
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    public static ScrollView scroll(Context c, View content) {
        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sv.setBackgroundColor(Palette.bg);
        return sv;
    }

    public static void reveal(final View v) {
        reveal(v, 0);
    }

    public static void reveal(final View v, int delay) {
        v.setAlpha(0f);
        v.setTranslationY(dpf(v.getContext(), 14));
        v.animate().alpha(1f).translationY(0f).setStartDelay(delay)
                .setDuration(340).setInterpolator(new DecelerateInterpolator()).start();
    }

    public static void pressScale(final View v) {
        pressFeedback(v);
    }

    public static void pop(View v) {
        v.animate().cancel();
        v.setScaleX(0.85f);
        v.setScaleY(0.85f);
        v.animate().scaleX(1.15f).scaleY(1.15f).setDuration(120).start();
        v.animate().scaleX(1f).scaleY(1f).setStartDelay(130).setDuration(110).start();
        v.setAlpha(0.55f);
        v.animate().alpha(1f).setStartDelay(60).setDuration(170).start();
    }

    public static void bounce(View v) {
        v.animate().scaleX(1.25f).scaleY(1.25f).setDuration(110).withEndAction(new Runnable() {
            @Override public void run() {
            }
        }).start();
        v.animate().scaleX(1f).scaleY(1f).setStartDelay(120).setDuration(160).start();
    }

    /** The versionCode actually installed on the device. */
    public static int versionCode(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** The version actually installed on the device, so no screen can show a stale number. */
    public static String versionName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    public static void toast(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    public static int statusBarHeight(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 24);
    }

    public static String digits(String s) {
        return s;
    }

    public static int mix(int a, int b, float f) {
        return Color.argb(
                (int) (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * f),
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f));
    }

    public static int alpha(int color, float a) {
        return (color & 0x00FFFFFF) | (((int) (255 * a)) << 24);
    }

    public static String two(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    public static android.app.AlertDialog.Builder dialog(Context c) {
        int theme = Palette.dark
                ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert;
        return new android.app.AlertDialog.Builder(c, theme);
    }

    public static String arabicNum(int n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') b.append((char) ('\u0660' + (ch - '0')));
            else b.append(ch);
        }
        return b.toString();
    }
}
