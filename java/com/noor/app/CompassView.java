package com.noor.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * The qibla dial: a rotating compass rose, a gold Kaaba marker at the qibla bearing and a needle
 * from the centre. Everything is drawn from the heading and the bearing, so the view never keeps
 * state of its own.
 */
public class CompassView extends View {

    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint letter = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hub = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hubText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint kaaba = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint kaabaBand = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    /** Device heading in degrees (0 = north), already smoothed by the screen. */
    private float heading;
    private double bearing = 136;
    private int state = Qibla.CALIBRATING;
    private boolean dim;
    private boolean aligned;

    public CompassView(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Ui.dpf(c, 2));
        ring.setColor(Palette.stroke);
        tick.setStrokeWidth(Ui.dpf(c, 1.2f));
        letter.setTextSize(Ui.dpf(c, 15));
        letter.setTextAlign(Paint.Align.CENTER);
        letter.setTypeface(Fonts.uiBold(c));
        needle.setStyle(Paint.Style.FILL);
        hub.setStyle(Paint.Style.FILL);
        hubText.setTextAlign(Paint.Align.CENTER);
        hubText.setTypeface(Fonts.uiBold(c));
        hubText.setTextSize(Ui.dpf(c, 20));
        kaaba.setStyle(Paint.Style.FILL);
        kaabaBand.setStyle(Paint.Style.FILL);
    }

    public void setHeading(float degrees) {
        heading = degrees;
        invalidate();
    }

    public void setBearing(double degrees) {
        bearing = degrees;
        invalidate();
    }

    /** Dims the needle when the reading is not trustworthy, so a bad angle never looks confident. */
    public void setDim(boolean d) {
        dim = d;
        invalidate();
    }

    /** A green ring when the phone is actually facing the qibla, not just when the sensor is happy. */
    public void setAligned(boolean a) {
        aligned = a;
        invalidate();
    }

    public void setState(int s) {
        state = s;
        invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f - Ui.dpf(getContext(), 4);

        // dial
        cv.drawCircle(cx, cy, r, fill(Palette.surface));
        cv.drawCircle(cx, cy, r, ring);
        if (aligned) {
            Paint ok = new Paint(Paint.ANTI_ALIAS_FLAG);
            ok.setStyle(Paint.Style.STROKE);
            ok.setStrokeWidth(Ui.dpf(getContext(), 3));
            ok.setColor(0xFF4CAF50);
            cv.drawCircle(cx, cy, r - Ui.dpf(getContext(), 3), ok);
        }

        // ticks every 15 degrees, the cardinal ones longer and gold
        for (int deg = 0; deg < 360; deg += 15) {
            boolean cardinal = deg % 90 == 0;
            double a = Math.toRadians(deg - heading - 90);
            float r1 = r - Ui.dpf(getContext(), cardinal ? 22 : 14);
            float r2 = r - Ui.dpf(getContext(), 8);
            tick.setColor(cardinal ? Palette.gold : Palette.textFaint);
            tick.setStrokeWidth(Ui.dpf(getContext(), cardinal ? 2.2f : 1.2f));
            cv.drawLine(cx + (float) (r1 * Math.cos(a)), cy + (float) (r1 * Math.sin(a)),
                    cx + (float) (r2 * Math.cos(a)), cy + (float) (r2 * Math.sin(a)), tick);
        }

        // cardinal letters ride with the dial
        letter.setColor(Palette.text);
        String[] names = {"ش", "ق", "ج", "غ"};
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(k * 90 - heading - 90);
            float rr = r - Ui.dpf(getContext(), 40);
            cv.drawText(names[k], cx + (float) (rr * Math.cos(a)),
                    cy + (float) (rr * Math.sin(a)) + Ui.dpf(getContext(), 5), letter);
        }

        // kaaba marker on the dial at the qibla bearing
        double qa = Math.toRadians(bearing - heading - 90);
        float kx = cx + (float) ((r - Ui.dpf(getContext(), 56)) * Math.cos(qa));
        float ky = cy + (float) ((r - Ui.dpf(getContext(), 56)) * Math.sin(qa));
        float kr = Ui.dpf(getContext(), 19);
        glow.setColor(withAlpha(Palette.gold, 60));
        cv.drawCircle(kx, ky, kr, glow);
        float s = Ui.dpf(getContext(), 9);
        kaaba.setColor(dim ? withAlpha(Palette.goldDeep, 90) : Palette.goldDeep);
        cv.drawRect(kx - s, ky - s, kx + s, ky + s, kaaba);
        kaabaBand.setColor(Palette.onPrimary);
        cv.drawRect(kx - s, ky - s * 0.25f, kx + s, ky + s * 0.1f, kaabaBand);

        // needle from the centre towards the kaaba
        float tipR = r - Ui.dpf(getContext(), 34);
        float tx = cx + (float) (tipR * Math.cos(qa)), ty = cy + (float) (tipR * Math.sin(qa));
        float tail = Ui.dpf(getContext(), 10);
        float bx = cx + (float) (tail * Math.cos(qa)), by = cy + (float) (tail * Math.sin(qa));
        double perp = qa + Math.PI / 2;
        float wd = Ui.dpf(getContext(), 13);
        needle.setColor(dim ? withAlpha(Palette.gold, 70) : Palette.gold);
        android.graphics.Path p = new android.graphics.Path();
        p.moveTo(tx, ty);
        p.lineTo(bx + (float) (wd * Math.cos(perp)), by + (float) (wd * Math.sin(perp)));
        p.lineTo(bx - (float) (wd * Math.cos(perp)), by - (float) (wd * Math.sin(perp)));
        p.close();
        cv.drawPath(p, needle);

        // hub with the bearing
        float hubR = Ui.dpf(getContext(), 46);
        hub.setColor(Palette.surface);
        cv.drawCircle(cx, cy, hubR, hub);
        ring.setColor(withAlpha(Palette.gold, 140));
        cv.drawCircle(cx, cy, hubR, ring);
        ring.setColor(Palette.stroke);
        Paint small = new Paint(hubText);
        small.setTextSize(Ui.dpf(getContext(), 9));
        small.setTypeface(Fonts.ui(getContext()));
        small.setColor(Palette.textMuted);
        cv.drawText("القبلة", cx, cy - Ui.dpf(getContext(), 6), small);
        hubText.setColor(Palette.text);
        cv.drawText(Math.round(bearing) + "°", cx, cy + Ui.dpf(getContext(), 18), hubText);
    }

    private Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        return p;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }
}
