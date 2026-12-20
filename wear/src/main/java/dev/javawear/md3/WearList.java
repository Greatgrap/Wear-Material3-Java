package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.util.AttributeSet;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ListView;
import android.widget.Space;

/** Recycling vertical list with edge transformations and a transient position indicator. */
public class WearList extends ListView {
    private final Paint indicator = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final IndicatorMotion indicatorMotion = new IndicatorMotion(this);
    private final boolean round;
    private final int length, inset;
    private final ResponsiveTransform responsive;
    private final int extra;
    private final View footer;
    private final Runnable fade = this::invalidate;
    private long lastScroll;
    private boolean transform = true, systemReduced;
    private final RotaryInput rotary = new RotaryInput(this);
    private final ValueAnimator rotation = ValueAnimator.ofFloat(0, 1);
    private float pendingPixels, velocity, initialDistance, initialVelocity, hapticDistance;
    private int applied;

    public WearList(Context c) { this(c, null); }
    public WearList(Context c, AttributeSet attrs) {
        this(c, attrs, 0);
    }

    WearList(Context c, AttributeSet attrs, int overscan) {
        super(c, attrs);
        rotation.setInterpolator(new LinearInterpolator());
        rotation.setDuration(320);
        rotation.addUpdateListener(a -> advanceRotary(a.getAnimatedFraction()));
        new WearMotion(this, reduced -> {
            systemReduced = reduced;
            if (reduced) {
                finishRotary();
                indicatorMotion.reset();
            }
            invalidate();
        });
        extra = overscan;
        responsive = new ResponsiveTransform(getResources().getConfiguration().screenWidthDp);
        round = getResources().getConfiguration().isScreenRound();
        length = Ui.dp(c, 50);
        inset = Ui.dp(c, 2);
        indicator.setStrokeCap(Paint.Cap.ROUND);
        indicator.setStyle(Paint.Style.STROKE);
        indicator.setStrokeWidth(Ui.dp(c, getResources().getConfiguration().screenWidthDp >= 225 ? 6 : 5));
        setVerticalScrollBarEnabled(false);
        setDivider(new ColorDrawable(Color.TRANSPARENT));
        setDividerHeight(Ui.dp(c, 4));
        setSelector(new ColorDrawable(Color.TRANSPARENT));
        setOverScrollMode(OVER_SCROLL_NEVER);
        setItemsCanFocus(true);
        setSmoothScrollbarEnabled(true);
        int side = Ui.dp(c, (float) Math.ceil(getResources().getConfiguration().screenWidthDp * .052f));
        setPadding(side, 0, side, 0);
        addHeaderView(spacer(c, 24), null, false);
        footer = spacer(c, round ? 42 : 16);
        addFooterView(footer, null, false);
    }

    void reserveBottom(int pixels) {
        int height = extra + (pixels == 0 ? Ui.dp(getContext(), round ? 42 : 16)
                : Math.max(0, pixels - getDividerHeight()));
        if (footer.getLayoutParams().height == height) return;
        footer.getLayoutParams().height = height;
        footer.requestLayout();
        requestLayout();
    }

    // The final adapter row precedes the footer. Use its transformed bottom,
    // excluding the overscan buffer on both sides of the visible viewport.
    int spaceAfterContent() {
        if (getCount() <= 2) return getHeight() - 2 * extra;
        int index = getCount() - 2 - getFirstVisiblePosition();
        if (index < 0) return getHeight() - 2 * extra;
        if (index >= getChildCount()) return 0;
        transformRows();
        View last = getChildAt(index);
        float bottom = last.getY() + last.getPivotY() * (1 - last.getScaleY())
                + last.getHeight() * last.getScaleY();
        return Math.round(getHeight() - extra - bottom);
    }

    private View spacer(Context c, int dp) {
        Space space = new Space(c);
        space.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, extra + Ui.dp(c, dp)));
        return space;
    }

    public void setTransformEnabled(boolean enabled) {
        transform = enabled;
        invalidate();
    }

    @Override public boolean onGenericMotionEvent(MotionEvent e) {
        if (isEnabled() && RotaryInput.matches(e)) {
            float delta = rotary.pixels(e);
            if (delta == 0) return true;
            if (systemReduced) {
                scrollListBy(Math.round(delta));
                return true;
            }
            if (!rotation.isStarted() && isAttachedToWindow()) fling(0);
            rotation.cancel();
            if (delta * pendingPixels < 0) pendingPixels = velocity = 0;
            initialDistance = pendingPixels + delta;
            initialVelocity = velocity;
            applied = 0;
            rotation.start();
            return true;
        }
        return super.onGenericMotionEvent(e);
    }

    // Critically damped spring, k=1500. Carry both displacement and speed across events.
    private void advanceRotary(float fraction) {
        double t = .32 * fraction, omega = Math.sqrt(1500);
        double b = omega * initialDistance - initialVelocity;
        double decay = fraction >= 1 ? 0 : Math.exp(-omega * t);
        double remaining = (initialDistance + b * t) * decay;
        velocity = (float) ((omega * remaining) - b * decay);
        int next = Math.round((float) (initialDistance - remaining));
        int delta = next - applied;
        pendingPixels = initialDistance - next;
        applied = next;
        if (delta == 0) return;
        int direction = delta > 0 ? 1 : -1;
        if (canScrollVertically(direction)) scrollListBy(delta);
        if (!canScrollVertically(direction)) {
            rotary.feedback(true);
            stopRotary();
        } else {
            hapticDistance += delta;
            if (Math.abs(hapticDistance) >= 50) {
                rotary.feedback(false);
                hapticDistance %= 50;
            }
        }
    }

    void finishRotary() {
        if (rotation.isStarted()) rotation.end();
    }

    private void stopRotary() {
        rotation.cancel();
        rotary.reset();
        pendingPixels = velocity = hapticDistance = 0;
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) stopRotary();
        return super.dispatchTouchEvent(event);
    }

    @Override protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (rotation != null && visibility != VISIBLE) stopRotary();
    }

    @Override protected void onScrollChanged(int x, int y, int oldX, int oldY) {
        super.onScrollChanged(x, y, oldX, oldY);
        lastScroll = android.os.SystemClock.uptimeMillis();
        if (fade != null) {
            removeCallbacks(fade);
            postDelayed(fade, 1250);
        }
    }

    @Override protected void onDetachedFromWindow() {
        indicatorMotion.reset();
        stopRotary();
        removeCallbacks(fade);
        super.onDetachedFromWindow();
    }

    @Override protected void dispatchDraw(Canvas c) {
        transformRows();
        super.dispatchDraw(c);
    }

    private void transformRows() {
        int count = getChildCount();
        float h = getHeight() - 2f * extra;
        if (round && transform && !systemReduced && h > 0 && count > 0) {
            int anchor = centerAnchor();
            View center = getChildAt(anchor);
            boolean above = center.getTop() + center.getBottom() < getHeight();
            float distance = Math.min(center.getBottom(), getHeight() - center.getTop()) - extra;
            float saved = responsive.apply(center, h, distance, 0, above);
            float shift = above ? saved : 0;
            for (int i = anchor - 1; i >= 0; i--) {
                View row = getChildAt(i);
                shift = responsive.apply(row, h, row.getBottom() - extra, shift, true);
            }
            shift = above ? 0 : saved;
            for (int i = anchor + 1; i < count; i++) {
                View row = getChildAt(i);
                shift = responsive.apply(row, h, getHeight() - extra - row.getTop(), shift, false);
            }
        } else for (int i = 0; i < count; i++) {
            View v = getChildAt(i);
            float distance = Math.min(v.getBottom(), h - v.getTop());
            float t = transform && !systemReduced ? Ui.clamp(1 - distance / (h * .25f + v.getHeight() * .5f)) : 0;
            float scale = 1 - .13f * t * t;
            v.setTranslationY(0);
            // Anchor to the edge facing the middle of the screen.
            v.setPivotX(v.getWidth() / 2f);
            v.setPivotY(v.getTop() + v.getHeight() / 2f < h / 2 ? v.getHeight() : 0);
            v.setScaleX(scale);
            v.setScaleY(scale);
            v.setAlpha(1 - t * t);
        }
    }

    // Prefer the row spanning the viewport center, then the closest visual center.
    private int centerAnchor() {
        float center = getHeight() / 2f;
        float nearest = Float.MAX_VALUE;
        int best = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View row = getChildAt(i);
            float top = row.getY() + row.getPivotY() * (1 - row.getScaleY());
            float height = row.getHeight() * row.getScaleY();
            if (top < center && top + height > center) return i;
            float distance = Math.abs(top + height / 2 - center);
            if (distance < nearest) {
                nearest = distance;
                best = i;
            }
        }
        return best;
    }

    @Override public void draw(Canvas c) {
        super.draw(c);
        if (getChildCount() == 0 || (!canScrollVertically(1) && !canScrollVertically(-1))) return;
        long elapsed = android.os.SystemClock.uptimeMillis() - lastScroll;
        float alpha = Ui.clamp((1550 - elapsed) / 300f);
        if (alpha <= 0) { indicatorMotion.reset(); return; }
        // Exclude overscan rows. Count partial rows using the same transformed bounds as drawing.
        float first = itemAt(extra), last = itemAt(getHeight() - extra);
        float size = Math.max(.3f, Math.min(.7f, (last - first) / Math.max(1, getCount())));
        float remaining = Math.max(0, getCount() - last);
        float start = first / Math.max(.001f, first + remaining) * (1 - size);
        indicatorMotion.move(start, size, transform && !systemReduced);
        start = indicatorMotion.start;
        size = indicatorMotion.size;
        int save = c.save();
        if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) c.scale(-1, 1, getWidth()/2f, 0);
        indicator.setColor(getContext().getColor(R.color.wear_neutral_20));
        indicator.setAlpha((int) (alpha * 255));
        segment(c, 0, start);
        segment(c, start + size, 1 - start - size);
        indicator.setColor(getContext().getColor(R.color.wear_neutral_80));
        indicator.setAlpha((int) (alpha * 255));
        segment(c, start, size);
        c.restoreToCount(save);
        if (elapsed >= 1250) postInvalidateOnAnimation();
    }

    private float itemAt(float y) {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            float top = child.getY() + child.getPivotY() * (1 - child.getScaleY());
            float height = child.getHeight() * child.getScaleY();
            int index = getFirstVisiblePosition() + i;
            if (index == 0) { top += extra; height -= extra; }
            if (index == getCount() - 1) height -= extra;
            if (y <= top + height)
                return index + Ui.clamp((y - top) / Math.max(1, height));
        }
        return getFirstVisiblePosition() + getChildCount();
    }

    private void segment(Canvas c, float start, float size) {
        if (size <= 0) return;
        float cy = getHeight() / 2f;
        float margin = inset + indicator.getStrokeWidth() / 2;
        float x = getWidth() - margin;
        float gap = indicator.getStrokeWidth() + Ui.dp(getContext(), 3);
        if (round) {
            float diameter = getWidth() - 2f * inset;
            if (diameter <= length) return;
            float gapAngle = (float) Math.toDegrees(2 * Math.asin(gap / diameter));
            float sweep = (float) Math.toDegrees(2 * Math.asin(length / diameter)) + gapAngle;
            Ui.arc(c, indicator, getWidth() / 2f, cy, getWidth() / 2f - margin,
                    (start - .5f) * sweep, size * sweep, gapAngle);
        } else {
            float y = cy + (start - .5f) * (length + gap) + gap / 2;
            float span = size * (length + gap) - gap;
            if (span > 0) c.drawLine(x, y, x, y + span, indicator);
        }
    }
}
