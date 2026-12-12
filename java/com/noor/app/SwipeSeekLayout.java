package com.noor.app;

import android.content.Context;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

/**
 * The player card, with one extra gesture: swiping sideways anywhere on it jumps the recitation
 * forward or back. A drag only becomes a seek once it is clearly horizontal and longer than the
 * touch slop, so taps on the buttons and a drag that starts on the seek bar behave exactly as
 * before. While the finger is down the listener gets previews; letting go commits.
 */
public class SwipeSeekLayout extends LinearLayout {

    public interface Listener {
        void onSwipePreview(int deltaMs);
        void onSwipeCommit(int deltaMs);
        void onSwipeCancel();
    }

    /** A full-width swipe covers this much audio; small moves stay small. */
    private int maxMs = 120000;

    private final int slop;
    private float downX;
    private float downY;
    private boolean dragging;
    private boolean decided;
    private View ignore;
    private Listener listener;

    public SwipeSeekLayout(Context c) {
        super(c);
        setOrientation(VERTICAL);
        slop = ViewConfiguration.get(c).getScaledTouchSlop() * 2;
    }

    /** Gestures that start inside this view (the seek bar) are never taken over. */
    public void setIgnore(View v) {
        ignore = v;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                dragging = false;
                decided = false;
                if (ignore != null && ignore.getWidth() > 0) {
                    Rect r = new Rect();
                    ignore.getHitRect(r);
                    if (r.contains((int) e.getX(), (int) e.getY())) decided = true;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (!decided) {
                    float dx = e.getX() - downX;
                    float dy = e.getY() - downY;
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) {
                        dragging = true;
                        decided = true;
                        return true;
                    }
                    if (Math.abs(dy) > slop) decided = true;
                }
                break;
            default:
                break;
        }
        return dragging;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (dragging && listener != null) listener.onSwipePreview(delta(e.getX()));
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    dragging = false;
                    if (listener != null) listener.onSwipeCommit(delta(e.getX()));
                    return true;
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    dragging = false;
                    if (listener != null) listener.onSwipeCancel();
                    return true;
                }
                break;
            default:
                break;
        }
        return true;
    }

    /** Swiping the way the progress bar fills: leftwards in Arabic, rightwards in English. */
    private int delta(float x) {
        int w = Math.max(1, getWidth());
        float f = (x - downX) / w;
        if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) f = -f;
        int ms = (int) (f * maxMs);
        if (ms > maxMs) ms = maxMs;
        if (ms < -maxMs) ms = -maxMs;
        return ms;
    }
}
