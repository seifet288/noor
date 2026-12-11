package com.noor.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class RingView extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float progress = 0.3f;
    private float stroke = 7f;

    public RingView(Context c) {
        super(c);
        stroke = Ui.dpf(c, 5.5f);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(stroke);
        track.setColor(Ui.alpha(Palette.gold, 0.22f));
        bar.setStyle(Paint.Style.STROKE);
        bar.setStrokeWidth(stroke);
        bar.setStrokeCap(Paint.Cap.ROUND);
        bar.setColor(Palette.gold);
    }

    public void setProgress(float p) {
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float inset = stroke / 2f + 1f;
        rect.set(inset, inset, getWidth() - inset, getHeight() - inset);
        canvas.drawArc(rect, 0, 360, false, track);
        canvas.drawArc(rect, -90, 360f * progress, false, bar);
    }
}
