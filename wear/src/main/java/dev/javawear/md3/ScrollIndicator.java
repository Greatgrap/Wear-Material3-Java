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
    private final IndicatorMotion indicatorMotion;
    private final int length, inset;
    private final boolean round;
    private boolean scheduled;
    private final Runnable fade = this::startFade;
    private long lastScroll = -2000;

    ScrollIndicator(View owner) {
        this.owner = owner;
        Context c = owner.getContext();
        round = Compat.round(owner.getResources());
        indicatorMotion = new IndicatorMotion(owner);
        length = Ui.dp(c, 50);
        inset = Ui.dp(c, 2);
        indicator.setStrokeCap(Paint.Cap.ROUND);
        indicator.setStyle(Paint.Style.STROKE);
        indicator.setStrokeWidth(Ui.dp(c, owner.getResources().getConfiguration().screenWidthDp >= 225 ? 6 : 5));
    }

    void show() {
        lastScroll = android.os.SystemClock.uptimeMillis();
        if (!scheduled && Compat.attached(owner)) scheduled = owner.postDelayed(fade, 1250);
        owner.invalidate();
    }

    // At most one timer per viewport, even while a long fling keeps extending the deadline.
    private void startFade() {
        long remaining = lastScroll + 1250 - android.os.SystemClock.uptimeMillis();
        scheduled = remaining > 0 && owner.postDelayed(fade, remaining);
        if (!scheduled) owner.invalidate();
    }

    boolean visible() {
        if (android.os.SystemClock.uptimeMillis() - lastScroll < 1550) return true;
        if (lastScroll >= 0) reset();
        return false;
    }

    void reset() {
        scheduled = false;
        owner.removeCallbacks(fade);
        indicatorMotion.reset();
        lastScroll = -2000;
    }

    void draw(Canvas c, float position, float fraction, boolean animate) {
        long elapsed = android.os.SystemClock.uptimeMillis() - lastScroll;
        float alpha = Ui.clamp((1550 - elapsed) / 300f);
        if (alpha <= 0) { indicatorMotion.reset(); return; }
        float size = Math.max(.3f, Math.min(.7f, fraction));
        float start = Ui.clamp(position) * (1 - size);
        indicatorMotion.move(start, size, animate);
        start = indicatorMotion.start;
        size = indicatorMotion.size;
        int save = c.save();
        if (Compat.rtl(owner)) c.scale(-1, 1, owner.getWidth()/2f, 0);
        indicator.setColor(WearTheme.color(owner.getContext(), R.color.wear_neutral_20));
        indicator.setAlpha((int) (alpha * 255));
        segment(c, 0, start);
        segment(c, start + size, 1 - start - size);
        indicator.setColor(WearTheme.color(owner.getContext(), R.color.wear_neutral_80));
        indicator.setAlpha((int) (alpha * 255));
        segment(c, start, size);
        c.restoreToCount(save);
        if (elapsed >= 1250) owner.postInvalidateDelayed(16);
    }

    private void segment(Canvas c, float start, float size) {
        if (size <= 0) return;
        float cy = owner.getHeight() / 2f;
        float margin = inset + indicator.getStrokeWidth() / 2;
        float x = owner.getWidth() - margin;
        float gap = indicator.getStrokeWidth() + Ui.dp(owner.getContext(), 3);
        if (round) {
            float diameter = owner.getWidth() - 2f * inset;
            if (diameter <= length) return;
            float gapAngle = (float) Math.toDegrees(2 * Math.asin(gap / diameter));
            float sweep = (float) Math.toDegrees(2 * Math.asin(length / diameter)) + gapAngle;
            Ui.arc(c, indicator, owner.getWidth() / 2f, cy, owner.getWidth() / 2f - margin,
                    (start - .5f) * sweep, size * sweep, gapAngle);
        } else {
            float y = cy + (start - .5f) * (length + gap) + gap / 2;
            float span = size * (length + gap) - gap;
            if (span > 0) c.drawLine(x, y, x, y + span, indicator);
        }
    }
}
