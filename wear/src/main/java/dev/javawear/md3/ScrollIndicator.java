// Adapted from Wear Compose Material 3 ScrollIndicator.kt, Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** The overlay is drawn in the viewport, independently of the scrolling content. */
final class ScrollIndicator {
    private final View owner;
    private final Paint indicator = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float length, inset, gap;
    private int lastWidth = -1;
    private float gapAngle, sweep;
    private final boolean round;
    private boolean scheduled;
    int thumbColor, trackColor;
    private final Runnable fade = this::startFade;
    static final long IDLE_MS = 2000;
    private static final long FADE_MS = 300;
    private long lastScroll = -IDLE_MS - FADE_MS;
    private boolean scrolling;

    void setScrolling(boolean active) {
        if (scrolling == active) return;
        scrolling = active;
        show();
    }

    ScrollIndicator(View owner) {
        this.owner = owner;
        Context c = owner.getContext();
        thumbColor = WearTheme.color(c, R.color.wear_neutral_80);
        trackColor = WearTheme.color(c, R.color.wear_neutral_20);
        round = Compat.round(owner.getResources());
        float density = c.getResources().getDisplayMetrics().density;
        length = 50 * density;
        inset = 2 * density;
        indicator.setStrokeCap(Paint.Cap.ROUND);
        indicator.setStyle(Paint.Style.STROKE);
        indicator.setStrokeWidth(density * (owner.getResources().getConfiguration().screenWidthDp >= 225 ? 6 : 5));
        gap = indicator.getStrokeWidth() + 3 * density;
    }

    void show() {
        lastScroll = android.os.SystemClock.uptimeMillis();
        if (!scrolling && !scheduled && Compat.attached(owner)) scheduled = owner.postDelayed(fade, IDLE_MS);
        owner.invalidate();
    }

    // At most one timer per viewport, even while a long fling keeps extending the deadline.
    private void startFade() {
        if (scrolling) { scheduled = false; return; }
        long remaining = lastScroll + IDLE_MS - android.os.SystemClock.uptimeMillis();
        scheduled = remaining > 0 && owner.postDelayed(fade, remaining);
        if (!scheduled) owner.invalidate();
    }

    boolean active() {
        return scrolling || android.os.SystemClock.uptimeMillis() - lastScroll < IDLE_MS;
    }

    boolean visible() {
        if (scrolling || android.os.SystemClock.uptimeMillis() - lastScroll < IDLE_MS + FADE_MS) return true;
        if (lastScroll >= 0) reset();
        return false;
    }

    void reset() {
        scheduled = false;
        owner.removeCallbacks(fade);
        lastScroll = -IDLE_MS - FADE_MS;
        scrolling = false;
    }

    void draw(Canvas c, float position, float fraction) {
        draw(c, position, fraction, null);
    }

    void draw(Canvas c, float position, float fraction, WearGestureIndicator gesture) {
        long elapsed = android.os.SystemClock.uptimeMillis() - lastScroll;
        float alpha = scrolling || gesture != null ? 1 : Ui.clamp((IDLE_MS + FADE_MS - elapsed) / (float) FADE_MS);
        if (alpha <= 0) return;
        render(c, position, fraction, gesture, alpha);
        if (!scrolling && gesture == null && elapsed >= IDLE_MS) {
            if (android.os.Build.VERSION.SDK_INT >= 16) owner.postInvalidateOnAnimation();
            else owner.postInvalidateDelayed(16);
        }
    }

    void render(Canvas c, float position, float fraction, WearGestureIndicator gesture, float alpha) {
        // Drag, fling and rotary input already advance the viewport each frame.
        // Restarting a second tween on each draw leaves the thumb behind.
        float size = Math.max(.3f, Math.min(.7f, fraction));
        float start = Ui.clamp(position + (gesture == null ? 0 : gesture.scrollOffset())) * (1 - size);
        int save = c.save();
        if (Compat.rtl(owner)) c.scale(-1, 1, owner.getWidth()/2f, 0);
        indicator.setColor(trackColor);
        indicator.setAlpha((int) (alpha * indicator.getAlpha()));
        segment(c, 0, start);
        segment(c, start + size, 1 - start - size);
        indicator.setColor(gesture == null ? thumbColor : gesture.scrollColor(thumbColor));
        indicator.setAlpha((int) (alpha * indicator.getAlpha()));
        segment(c, start, size);
        c.restoreToCount(save);
        if (gesture != null) gesture.drawPointer(c, false, inset + indicator.getStrokeWidth());
    }

    private void segment(Canvas c, float start, float size) {
        if (size <= 0) return;
        float cy = owner.getHeight() / 2f;
        float margin = inset + indicator.getStrokeWidth() / 2;
        float x = owner.getWidth() - margin;
        if (round) {
            float diameter = owner.getWidth() - 2f * inset;
            if (diameter <= length) return;
            if (lastWidth != owner.getWidth()) {
                lastWidth = owner.getWidth();
                gapAngle = (float) Math.toDegrees(2 * Math.asin(gap / diameter));
                sweep = (float) Math.toDegrees(2 * Math.asin(length / diameter)) + gapAngle;
            }
            Ui.arc(c, indicator, owner.getWidth() / 2f, cy, owner.getWidth() / 2f - margin,
                    (start - .5f) * sweep, size * sweep, gapAngle);
        } else {
            float y = cy + (start - .5f) * (length + gap) + gap / 2;
            float span = size * (length + gap) - gap;
            if (span > 0) {
                c.drawLine(x, y, x, y + span, indicator);
            } else {
                // Same shrinking round cap as drawCurvedIndicatorSegment near either endpoint.
                float ratio = size * (length + gap) / gap;
                int alpha = indicator.getAlpha();
                indicator.setAlpha(Math.round(alpha * ratio));
                indicator.setStyle(Paint.Style.FILL);
                c.drawCircle(x, y + span / 2, indicator.getStrokeWidth() * ratio / 2, indicator);
                indicator.setStyle(Paint.Style.STROKE);
                indicator.setAlpha(alpha);
            }
        }
    }
}
