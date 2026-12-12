package com.noor.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** The little compass in the home card: a ring with a gold arrow pointing at the qibla. */
public class QiblaMini extends View {

    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private double bearing = 136;
    private double shown = 136;

    public QiblaMini(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Ui.dpf(c, 2));
        arrow.setStyle(Paint.Style.FILL);
    }

    public void setBearing(double deg) {
        bearing = deg;
        shown = deg;
        invalidate();
    }

    /** Sweeps the arrow round to the qibla on first show, so the card has motion of its own. */
    public void animateTo(double deg) {
        bearing = deg;
        android.animation.ValueAnimator a =
                android.animation.ValueAnimator.ofFloat((float) shown, (float) deg);
        a.setDuration(280);
        a.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(android.animation.ValueAnimator an) {
                shown = ((Number) an.getAnimatedValue()).doubleValue();
                invalidate();
            }
        });
        a.start();
    }

    @Override protected void onDraw(Canvas cv) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) / 2f - Ui.dpf(getContext(), 2);
        ring.setColor(Palette.gold);
        cv.drawCircle(cx, cy, r, ring);
        double a = Math.toRadians(shown - 90);
        float tx = cx + (float) (r * 0.82 * Math.cos(a));
        float ty = cy + (float) (r * 0.82 * Math.sin(a));
        double perp = a + Math.PI / 2;
        float w = Ui.dpf(getContext(), 7);
        path.reset();
        path.moveTo(tx, ty);
        path.lineTo(cx - (float) (w * Math.cos(perp)), cy - (float) (w * Math.sin(perp)));
        path.lineTo(cx + (float) (w * Math.cos(perp)), cy + (float) (w * Math.sin(perp)));
        path.close();
        arrow.setColor(Palette.gold);
        cv.drawPath(path, arrow);
    }
}
