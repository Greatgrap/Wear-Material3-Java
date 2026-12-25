// Copyright 2026 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 PullToRefresh.kt.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

/** A WearScreen that can refresh its list when pulled down at the top. */
public final class WearPullToRefresh extends WearScreen {
    public interface OnRefreshListener { void onRefresh(); }

    private final FrameLayout indicator;
    private final WearProgress spinner;
    private final Arrow arrow;
    private final int slop, travel, diameter;
    private final ValueAnimator motion = ValueAnimator.ofFloat(0, 1);
    private OnRefreshListener listener;
    private float threshold, downX, downY, origin, distance, from;
    private boolean tracking, pulling, refreshing, exiting, reduced, systemReduced;

    public WearPullToRefresh(Context c) { this(c, null); }

    public WearPullToRefresh(Context c, AttributeSet attrs) {
        super(c, attrs);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        threshold = Ui.dp(c, 34);
        travel = Ui.dp(c, 68);
        diameter = Ui.dp(c, 40);
        indicator = new FrameLayout(c);
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(WearTheme.color(c, R.color.wear_surface_container));
        indicator.setBackgroundDrawable(background);
        arrow = new Arrow(c);
        indicator.addView(arrow, -1, -1);
        spinner = new WearProgress(c);
        spinner.setIndeterminate(true);
        spinner.setStrokeWidthDp(2.5f);
        int size = Ui.dp(c, 16);
        indicator.addView(spinner, new LayoutParams(size, size, Gravity.CENTER));
        addView(indicator, new LayoutParams(diameter, diameter, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        motion.setInterpolator(null);
        motion.addUpdateListener(a -> frame(a.getAnimatedFraction()));
        new WearMotion(this, value -> {
            systemReduced = value;
            if (value && motion.isStarted()) motion.end();
        });
        render(0, 0, 1, 1);
    }

    /** Call setRefreshing(true) from the listener to accept a request, then false when done. */
    public void setOnRefreshListener(OnRefreshListener value) {
        listener = value;
        if (value == null) cancelPull();
    }

    public void setThresholdDp(float dp) {
        if (!(dp > 0) || Float.isInfinite(dp)) throw new IllegalArgumentException("Invalid threshold");
        threshold = Math.max(1, Ui.dp(getContext(), dp));
    }

    public float getDistanceFraction() { return distance; }
    public boolean isRefreshing() { return refreshing; }
    public boolean isAnimating() { return motion.isStarted(); }

    public void setReduceMotion(boolean enabled) {
        reduced = enabled;
        spinner.setReduceMotion(enabled);
        if (enabled && motion.isStarted()) motion.end();
    }

    /** Programmatic changes never invoke the listener. */
    public void setRefreshing(boolean value) {
        if (refreshing == value) return;
        refreshing = value;
        pulling = tracking = false;
        animateIndicator(!value);
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled) cancelPull();
    }

    private boolean atTop() {
        WearList list = getList();
        return list.getFirstVisiblePosition() == 0 && (list.getChildCount() == 0
                || list.getChildAt(0).getTop() >= list.getPaddingTop());
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelPull();
            tracking = isEnabled() && listener != null && !refreshing && !isAnimating();
            downX = e.getX();
            downY = e.getY();
        }
        if (!tracking) return super.dispatchTouchEvent(e);
        if (action == MotionEvent.ACTION_CANCEL || e.getPointerCount() > 1) {
            boolean consumed = pulling;
            cancelPull();
            return consumed || super.dispatchTouchEvent(e);
        }
        if (action == MotionEvent.ACTION_MOVE) {
            float y = e.getY();
            if (!pulling) {
                float dx = Math.abs(e.getX() - downX), dy = y - downY;
                if (dx > slop && dx >= Math.abs(dy)) tracking = false;
                else if (!atTop() || dy < 0) downY = y;
                else if (dy > slop) {
                    // The list may already own the gesture when it reaches its first row.
                    dispatchCopy(e, MotionEvent.ACTION_CANCEL, y);
                    pulling = true;
                    origin = downY + slop;
                }
            }
            if (pulling) {
                if (y < origin) {
                    // Hand a reversal back to the list without waiting for the next gesture.
                    pulling = false;
                    downY = y;
                    render(0, 0, 1, 1);
                    dispatchCopy(e, MotionEvent.ACTION_DOWN, origin + slop + 1);
                    super.dispatchTouchEvent(e);
                } else {
                    float progress = (y - origin) * .5f / threshold;
                    render(progress <= 1 ? progress : 1 + tension(progress), 0, 1, 1);
                }
                return true;
            }
        }
        if (action == MotionEvent.ACTION_UP) {
            tracking = false;
            if (pulling) {
                pulling = false;
                if (distance > 1) listener.onRefresh();
                if (!refreshing && !motion.isStarted()) animateIndicator(false);
                return true;
            }
        }
        return super.dispatchTouchEvent(e);
    }

    private void dispatchCopy(MotionEvent source, int action, float y) {
        MotionEvent copy = MotionEvent.obtain(source);
        copy.setAction(action);
        copy.setLocation(source.getX(), y);
        try { super.dispatchTouchEvent(copy); }
        finally { copy.recycle(); }
    }

    private void cancelPull() {
        tracking = false;
        if (!pulling) return;
        pulling = false;
        animateIndicator(false);
    }

    private static float tension(float progress) {
        float extra = Math.min(2, Math.max(0, progress - 1));
        return extra - extra * extra / 4;
    }

    private void animateIndicator(boolean exit) {
        motion.cancel();
        exiting = exit;
        from = distance;
        if (reduced || systemReduced || !isShown()) frame(1);
        else {
            motion.setDuration(refreshing ? 500 : 350);
            motion.start();
        }
    }

    private static float spring(float seconds, int stiffness, double damping) {
        double t = seconds * Math.sqrt(stiffness);
        if (damping == 1) return (float) (1 - (1 + t) * Math.exp(-t));
        double w = Math.sqrt(1 - damping * damping);
        return (float) (1 - Math.exp(-damping * t) * (Math.cos(w*t) + damping / w * Math.sin(w*t)));
    }

    private void frame(float f) {
        if (f >= 1) {
            render(refreshing ? 1 : 0, refreshing ? 1 : 0, 1, 1);
            return;
        }
        float t = f * motion.getDuration() / 1000f;
        if (exiting) render(1, 1, 1 - .8f * spring(t, 1400, 1), 1 - spring(t, 500, 1));
        else if (refreshing) render(from + (1 - from) * spring(t, 350, .75), spring(t, 500, 1), 1, 1);
        else render(from * (1 - spring(t, 500, 1)), 0, 1, 1);
    }

    private void render(float fraction, float spin, float scale, float alpha) {
        distance = fraction;
        indicator.setVisibility(fraction > 0 ? VISIBLE : INVISIBLE);
        indicator.setTranslationY(travel * fraction - diameter);
        indicator.setAlpha(alpha);
        indicator.setScaleX(scale);
        indicator.setScaleY(scale);
        spinner.setVisibility(spin > 0 ? VISIBLE : INVISIBLE);
        spinner.setAlpha(spin);
        arrow.setAlpha((1 - spin) * (fraction >= 1 ? 1 : .3f));
        arrow.invalidate();
    }

    @Override protected void onDetachedFromWindow() {
        tracking = pulling = false;
        motion.cancel();
        frame(1);
        super.onDetachedFromWindow();
    }

    private final class Arrow extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds = new RectF(-6.75f, -6.75f, 6.75f, 6.75f);
        private final Path tip = new Path();

        Arrow(Context c) {
            super(c);
            paint.setColor(WearTheme.color(c, R.color.wear_primary));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.5f);
        }

        @Override protected void onDraw(Canvas canvas) {
            float p = Ui.clamp((distance - .4f) * 5 / 3);
            if (p == 0) return;
            float d = getResources().getDisplayMetrics().density;
            float rotation = (-.25f + .4f * p + tension(distance)) * .5f;
            float start = rotation * 360, sweep = p * 288;
            canvas.translate(getWidth() / 2f, getHeight() / 2f);
            canvas.scale(d, d);
            canvas.rotate(rotation);
            canvas.drawArc(bounds, start, sweep, false, paint);
            canvas.rotate(start + sweep - 2.5f * d);
            tip.rewind();
            tip.moveTo(6.75f - 5*p, -2.5f);
            tip.lineTo(6.75f, 5*p - 2.5f);
            tip.lineTo(6.75f + 5*p, -2.5f);
            canvas.drawPath(tip, paint);
        }
    }
}
