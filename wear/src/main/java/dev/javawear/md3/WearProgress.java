// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted for Canvas from Wear Compose 1.8.0-beta01 progress indicators.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ProgressBar;

/** Linear, circular and segmented progress, with circular and arc loading modes. */
public class WearProgress extends ProgressBar {
    private static final android.view.animation.Interpolator STANDARD = Compat.curve(.2f, 0, 0, 1);
    private static final android.view.animation.Interpolator ARC = Compat.curve(.3f, 0, .7f, 1);
    private static final android.view.animation.Interpolator ACCELERATE = Compat.curve(.3f, 0, 1, 1);
    private static final android.view.animation.Interpolator DECELERATE = Compat.curve(0, 0, 0, 1);
    private static final float[] SWEEPS = {0, .8f, .2f, .8f, 0};
    private final ValueAnimator clock = ValueAnimator.ofFloat(0, 1);
    private final ValueAnimator change = ValueAnimator.ofFloat(0, 1);
    private static final android.animation.ArgbEvaluator colorEvaluator = new android.animation.ArgbEvaluator();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ValueAnimator fade = ValueAnimator.ofFloat(0, 1);
    private float overflowMix;
    private boolean fadingToOverflow;
    private float phase, startAngle = 270, sweep = 360;
    private float arcStart = 65, arcSweep = 50;
    private float customStroke, customGap = -1;
    private int segments = 1;
    private boolean[] states;
    private boolean circular = true, arc, clockwise, overflow, reduced, systemReduced;
    // CircularProgressIndicator.kt reserves a final 5% of travel for closing the seam.
    private static final float GAP_EXTRA = .05f;
    private boolean animate = true;
    private float requested = Float.NaN, shown, target = Float.NaN, from;
    private int indicator, track, overflowTrack, disabledIndicator, disabledTrack, disabledOverflow;

    public WearProgress(Context c) { this(c, null); }
    public WearProgress(Context c, AttributeSet attrs) {
        super(c, attrs, android.R.attr.progressBarStyleHorizontal);
        setIndeterminateDrawable(null);
        indicator = WearTheme.color(c, R.color.wear_primary);
        track = WearTheme.color(c, R.color.wear_surface_container);
        overflowTrack = (indicator & 0xffffff) | 0x99000000;
        int surface = WearTheme.color(c, R.color.wear_on_surface) & 0xffffff;
        disabledIndicator = surface | 0x61000000;
        disabledTrack = surface | 0x1f000000;
        disabledOverflow = (indicator & 0xffffff) | 0x12000000;
        TypedArray a = c.obtainStyledAttributes(attrs, R.styleable.WearProgress);
        try {
            circular = a.getBoolean(R.styleable.WearProgress_wearCircular, true);
            overflow = a.getBoolean(R.styleable.WearProgress_wearAllowProgressOverflow, false);
            arc = a.getBoolean(R.styleable.WearProgress_wearLoadingArc, false);
            clockwise = a.getBoolean(R.styleable.WearProgress_wearLoadingClockwise, false);
            customStroke = a.getDimension(R.styleable.WearProgress_wearStrokeWidth, 0);
            customGap = a.getDimension(R.styleable.WearProgress_wearGapSize, -1);
            setSegmentCount(a.getInt(R.styleable.WearProgress_wearSegmentCount, 1));
            float start = a.getFloat(R.styleable.WearProgress_wearStartAngle, 270);
            setAngles(start, a.getFloat(R.styleable.WearProgress_wearEndAngle, start));
        } finally { a.recycle(); }
        clock.setInterpolator(new LinearInterpolator());
        clock.setRepeatCount(ValueAnimator.INFINITE);
        clock.addUpdateListener(a1 -> {
            phase = a1.getAnimatedFraction();
            invalidate();
        });
        fade.setDuration(300);
        fade.setInterpolator(t -> {
            double x = Math.sqrt(1400) * t * .3;
            return t == 1 ? 1 : (float) (1 - (1 + x) * Math.exp(-x));
        });
        fade.addUpdateListener(animation -> {
            overflowMix = (float) animation.getAnimatedValue();
            invalidate();
        });
        change.setInterpolator(new LinearInterpolator());
        change.addUpdateListener(a1 -> {
            shown = interpolate(from, target, a1.getAnimatedFraction(), circular);
            setOverflowColor(overflow && target > 1 && shown >= 1, true);
            invalidate();
        });
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStyle(Paint.Style.STROKE);
        updateStroke();
        new WearMotion(this, enabled -> {
            systemReduced = enabled;
            updateClock();
        });
    }

    private void updateStroke() {
        boolean small = getResources().getConfiguration().screenWidthDp < 225;
        float dp = isIndeterminate() ? (arc ? 6 : 3) : circular && small ? 8 : 12;
        paint.setStrokeWidth(customStroke > 0 ? customStroke : dp * getResources().getDisplayMetrics().density);
    }

    private static void finite(float n) {
        if (Float.isInfinite(n) || Float.isNaN(n)) throw new IllegalArgumentException("Expected finite value");
    }

    public void setStrokeWidthDp(float dp) {
        finite(dp);
        if (dp <= 0 || (!circular && dp < 8)) throw new IllegalArgumentException("Invalid stroke width");
        customStroke = dp * getResources().getDisplayMetrics().density;
        updateStroke();
        requestLayout();
        invalidate();
    }

    public void setGapSizeDp(float dp) {
        finite(dp);
        if (dp < 0) throw new IllegalArgumentException("Negative gap");
        customGap = dp * getResources().getDisplayMetrics().density;
        invalidate();
    }

    /** Angles in degrees, clockwise from three o'clock. Equal endpoints give a full circle. */
    public void setAngles(float start, float end) {
        finite(start);
        finite(end);
        startAngle = start % 360;
        sweep = 360 - ((startAngle - end % 360) % 360 + 360) % 360;
        invalidate();
    }

    public void setLoadingArcAngles(float start, float end, boolean clockwise) {
        finite(start);
        finite(end);
        arcStart = start % 360;
        arcSweep = ((end % 360 - arcStart) % 360 + 360) % 360;
        this.clockwise = clockwise;
        invalidate();
    }

    public void setColors(int indicator, int track, int overflowTrack) {
        this.indicator = indicator;
        this.track = track;
        this.overflowTrack = overflowTrack;
        invalidate();
    }

    public void setDisabledColors(int indicator, int track, int overflowTrack) {
        disabledIndicator = indicator;
        disabledTrack = track;
        disabledOverflow = overflowTrack;
        invalidate();
    }

    public void setSegmentCount(int count) {
        if (count < 1) throw new IllegalArgumentException("Positive segment count required");
        segments = count;
        states = null;
        invalidate();
    }

    /** Show individual completed segments. setSegmentCount returns to continuous progress. */
    public void setSegmentStates(boolean... completed) {
        if (completed == null || completed.length == 0) throw new IllegalArgumentException("Empty segments");
        states = completed.clone();
        segments = states.length;
        int count = 0;
        for (boolean on : states) if (on) count++;
        setProgressFraction(count / (float) segments, false);
        invalidate();
    }

    public void setAllowProgressOverflow(boolean enabled) {
        if (overflow != enabled) {
            // Never interpret seam travel as a second lap when switching modes.
            change.cancel();
            shown = Ui.clamp(shown);
            target = Float.NaN;
        }
        overflow = enabled;
        if (!Float.isNaN(requested)) setProgressFraction(requested, false);
        invalidate();
    }

    static float wrap(float f) {
        if (f <= 1) return Math.max(0, f);
        float part = Math.round((f % 1) * 100000) / 100000f;
        return part == 0 ? 1 : part;
    }

    public void setProgressFraction(float value) { setProgressFraction(value, true); }

    /** A value of 1 is one complete turn. Keep the native range synchronized for accessibility. */
    public synchronized void setProgressFraction(float value, boolean animate) {
        finite(value);
        if (isIndeterminate()) return;
        requested = Math.max(0, value);
        this.animate = animate;
        int min = minimum();
        double part = circular && overflow ? wrap(requested) : Ui.clamp(requested);
        setNativeProgress((int) Math.round(min + part * (getMax() - (double) min)));
        postInvalidate();
    }

    // Dalvik dispatches ProgressBar.setProgress(int) back to our two-argument
    // overload on some 4.x builds. Keep the integer position locally there.
    private int legacyPosition = -1;

    @Override public synchronized int getProgress() {
        if (android.os.Build.VERSION.SDK_INT >= 24 || legacyPosition < 0) return super.getProgress();
        return isIndeterminate() ? 0 : Math.min(getMax(), legacyPosition);
    }

    @Override public synchronized void setMax(int max) {
        super.setMax(max);
        if (legacyPosition > getMax()) legacyPosition = getMax();
    }

    private void setNativeProgress(int value) {
        if (android.os.Build.VERSION.SDK_INT >= 24) super.setProgress(value, false);
        else legacyPosition = Math.max(0, Math.min(value, getMax()));
    }

    private int minimum() { return android.os.Build.VERSION.SDK_INT >= 26 ? getMin() : 0; }

    public synchronized float getProgressFraction() {
        if (!Float.isNaN(requested)) return requested;
        int min = minimum();
        return (getProgress() - (float) min) / Math.max(1f, getMax() - (float) min);
    }

    @Override public synchronized void setProgress(int value) { setProgress(value, true); }

    @Override public synchronized void setProgress(int value, boolean animate) {
        if (isIndeterminate()) return;
        requested = Float.NaN;
        this.animate = animate;
        setNativeProgress(value);
        postInvalidate();
    }

    private static long duration(float distance) {
        return distance <= 1 ? 600 : 650 + Math.min(Integer.MAX_VALUE, (long) ((distance - .365f) * 500));
    }

    private float interpolate(float start, float end, float t, boolean circular) {
        if (t >= 1) return end;
        float distance = Math.abs(end - start);
        if (!overflow || distance <= 1) {
            // Critically damped slow circular and default linear effects springs.
            double x = Math.sqrt(circular ? 260 : 500) * t * .6;
            return start + (end - start) * (float) (1 - (1 + x) * Math.exp(-x));
        }
        // Accelerate for 250ms, travel at two turns per second, decelerate for 400ms.
        long total = duration(distance);
        float ms = t * total;
        float travel;
        if (ms < 250) travel = .205f * ACCELERATE.getInterpolation(ms / 250);
        else if (ms < total - 400) travel = .205f + (distance - .365f) * (ms - 250) / (total - 650);
        else travel = distance - .16f * (1 - DECELERATE.getInterpolation((ms - total + 400) / 400));
        return start + Math.copySign(travel, end - start);
    }

    private void setOverflowColor(boolean extra, boolean animated) {
        if (animated && extra == fadingToOverflow) return;
        fadingToOverflow = extra;
        fade.cancel();
        float next = extra ? 1 : 0;
        if (!animated) overflowMix = next;
        else {
            fade.setFloatValues(overflowMix, next);
            fade.start();
        }
    }

    private boolean closedRing() {
        return circular && sweep == 360 && !overflow && segments == 1 && states == null;
    }

    // Scale the actual gap angle continuously. A hard switch at 100% drops
    // both rounded caps in one frame, especially noticeable on small rings.
    static float remainingGap(float travel, float gap) {
        if (travel <= 1) return gap;
        return gap * Ui.clamp((1 + GAP_EXTRA - travel) / GAP_EXTRA);
    }

    float displayProgress() {
        float value = getProgressFraction();
        if (!circular || !overflow) value = Ui.clamp(value);
        if (closedRing() && value == 1) value += GAP_EXTRA;
        if (value != target || (!animate && (change.isStarted() || fade.isStarted()))) {
            change.cancel();
            if (!animate || Float.isNaN(target) || !Compat.attached(this) || systemReduced || reduced || states != null) {
                shown = value;
                setOverflowColor(overflow && value > 1, false);
            } else {
                from = shown;
                change.setDuration(overflow ? duration(Math.abs(value - from)) : 600);
                target = value;
                change.start();
            }
            target = value;
        }
        return circular && overflow ? shown : Ui.clamp(shown);
    }

    public void setReduceMotion(boolean enabled) {
        reduced = enabled;
        updateClock();
    }


    /** Select a bottom arc instead of a spinner during indeterminate loading. */
    public void setLoadingArc(boolean enabled) {
        if (arc == enabled) return;
        arc = enabled;
        resetLoading();
    }

    @Override public synchronized void setIndeterminate(boolean enabled) {
        super.setIndeterminate(enabled);
        if (clock != null) resetLoading(); // also called by ProgressBar's constructor
    }

    private void resetLoading() {
        clock.cancel();
        phase = 0;
        updateStroke();
        requestLayout();
        invalidate();
        updateClock();
    }

    private void updateClock() {
        if (clock == null) return;
        boolean visible = !reduced && !systemReduced && Compat.attached(this) && isShown()
                && getWindowVisibility() == VISIBLE;
        if (!visible || isIndeterminate()) {
            if (change.isStarted()) change.end();
            if (fade.isStarted()) fade.end();
        }
        invalidate();
        if (!visible || !isIndeterminate()) clock.cancel();
        else if (!clock.isStarted()) {
            clock.setDuration(arc ? 2000 : 5000);
            clock.start();
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateClock();
    }

    @Override protected void onDetachedFromWindow() {
        clock.cancel();
        if (change.isStarted()) change.end();
        if (fade.isStarted()) fade.end();
        super.onDetachedFromWindow();
    }

    @Override protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        updateClock();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateClock();
    }

    public void setCircular(boolean circular) {
        this.circular = circular;
        if (!Float.isNaN(requested)) setProgressFraction(requested, false);
        updateStroke();
        requestLayout();
        invalidate();
    }

    @Override protected void onMeasure(int width, int height) {
        if (isIndeterminate()) {
            int size = arc ? Math.round(getResources().getConfiguration().screenWidthDp
                    * .8124f * getResources().getDisplayMetrics().density) : Ui.dp(getContext(), 24);
            setMeasuredDimension(resolveSize(size, width), resolveSize(size, height));
            return;
        }
        setMeasuredDimension(resolveSize(Ui.dp(getContext(), circular ? 80 : 160), width),
                resolveSize(Ui.dp(getContext(), circular ? 80 : 20), height));
    }

    @Override protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float stroke = paint.getStrokeWidth();
        paint.setStyle(Paint.Style.STROKE);
        int active = isEnabled() ? indicator : disabledIndicator;
        int base = isEnabled() ? track : disabledTrack;
        float r = Math.min(cx, cy) - stroke / 2;
        if (isIndeterminate()) {
            paint.setColor(base);
            if (r > 0) drawLoading(c, cx, cy, r, active, reduced || systemReduced ? .2f : phase);
            return;
        }
        float value = displayProgress();
        if (!circular) {
            drawLinear(c, cx, cy, stroke, value, base, active);
            return;
        }
        if (r <= 0) return;
        boolean extra = overflow && value > 1 && states == null;
        if (extra) {
            base = isEnabled() ? (int) colorEvaluator.evaluate(overflowMix, indicator, overflowTrack) : disabledOverflow;
        }
        float f = wrap(value);
        float spacing = stroke + (customGap < 0 ? stroke / 3 : customGap);
        float gap = (float) Math.toDegrees(2 * Math.asin(Math.min(1, spacing / (2*r))));
        if (segments == 1 && states == null) {
            paint.setColor(base);
            Ui.arc(c, paint, cx, cy, r, startAngle + sweep*f, sweep*(1-f), gap);
            paint.setColor(active);
            Ui.arc(c, paint, cx, cy, r, startAngle, sweep*f, closedRing() ? remainingGap(shown, gap) : gap);
            return;
        }
        float step = sweep / segments;
        for (int i = 0; i < segments; i++) {
            float start = startAngle + i * step;
            float part = states == null ? Ui.clamp(f * segments - i) : states[i] ? 1 : 0;
            if (part < 1) {
                paint.setColor(base);
                Ui.arc(c, paint, cx, cy, r, start, step, gap);
            }
            if (part > 0) {
                paint.setColor(active);
                paint.setStrokeWidth(stroke + 1);
                boolean growing = change.isStarted() && (wrap(target) * segments - i) * step > gap;
                float span = growing ? part * step : Math.max(gap, part * step);
                Ui.arc(c, paint, cx, cy, r, start, Math.min(step, span), gap);
                paint.setStrokeWidth(stroke);
            }
        }
    }

    private void drawLinear(Canvas c, float cx, float cy, float stroke, float f, int base, int active) {
        c.save();
        if (Compat.rtl(this)) c.scale(-1, 1, cx, cy);
        float dot = 2 * getResources().getDisplayMetrics().density, margin = 2 * dot;
        float outer = Math.round(dot);
        float start = outer + stroke/2, end = getWidth()-start, x = start + (end-start)*f;
        paint.setColor(base);
        c.drawLine(start, cy, end, cy, paint);
        paint.setColor(active);
        if (f > 0) c.drawLine(start, cy, x, cy, paint);
        float center = getWidth() - outer - dot - margin;
        float scale = Ui.clamp((center - dot - x - stroke/2) / margin);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(Math.round(paint.getAlpha() * scale));
        if (scale > 0) c.drawCircle(center, cy, dot * scale, paint);
        c.restore();
    }

    void drawLoading(Canvas c, float cx, float cy, float r, int color, float t) {
        float diameter = 2 * Math.min(cx, cy);
        float stroke = paint.getStrokeWidth();
        float spacing = stroke + (customGap < 0 ? stroke / 3 : customGap);
        if (arc) {
            float gap = (float) Math.toDegrees(2 * Math.asin(Math.min(1, spacing / diameter)));
            float head = arcSweep * ARC.getInterpolation(Ui.clamp(t / .3f));
            float tail = arcSweep * ARC.getInterpolation(Ui.clamp((t - .15f) / .3f));
            float offset = clockwise ? tail : arcSweep - head;
            Ui.arc(c, paint, cx, cy, r, arcStart, offset, gap);
            Ui.arc(c, paint, cx, cy, r, arcStart + offset + head - tail, arcSweep - offset - head + tail, gap);
            paint.setColor(color);
            Ui.arc(c, paint, cx, cy, r, arcStart + offset, head - tail, gap);
        } else {
            int step = Math.min(3, (int) (4 * t));
            float eased = STANDARD.getInterpolation(4 * t - step);
            float sweep = 360 * (SWEEPS[step] + eased * (SWEEPS[step+1] - SWEEPS[step]));
            float angle = 270 + 1440 * t + (step % 2 == 1 ? 360 * eased : 0);
            float gap = (float) (360 * spacing / (Math.PI * diameter));
            Ui.arc(c, paint, cx, cy, r, angle + sweep, 360 - sweep, Math.min(gap, sweep));
            paint.setColor(color);
            Ui.arc(c, paint, cx, cy, r, angle, sweep, gap);
        }
    }
}
