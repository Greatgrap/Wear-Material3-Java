// Copyright 2023, 2024 The Android Open Source Project, Apache-2.0.
// Slider, SliderTokens and RepeatableClickable adapted from Wear Compose 1.8.0-beta01.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.accessibility.AccessibilityNodeInfo;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.SeekBar;

/** Discrete slider with two repeatable buttons and an optional draggable track. */
public class WearSlider extends SeekBar {
    public enum Segments { AUTO, ON, OFF }

    /** ARGB colors for either the enabled or disabled state. */
    public static final class Colors {
        final int container, icon, selected, unselected, selectedDot, unselectedDot;

        public Colors(int container, int icon, int selected, int unselected, int selectedDot, int unselectedDot) {
            this.container = container;
            this.icon = icon;
            this.selected = selected;
            this.unselected = unselected;
            this.selectedDot = selectedDot;
            this.unselectedDot = unselectedDot;
        }
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path track = new Path(), section = new Path();
    private final RectF bounds = new RectF();
    private final float[] corners = new float[8];
    private final float unit;
    private final int slop;
    private final ValueAnimator motion = new ValueAnimator();
    private float fraction, target = -1;
    private float valueStart, valueEnd;
    private boolean mapped;
    private boolean animateProgress = true, systemReduced;
    private float trackY;
    private int end, pointer, focusEnd = -1;
    private boolean repeated, userStep, draggable, dragging, showMinimum, showFocus;
    private Segments segments = Segments.AUTO;
    private Drawable increaseIcon, decreaseIcon;
    private Colors enabledColors, disabledColors;
    private int focusColor = 0xffeee59a;
    private final Runnable repeat = new Runnable() {
        @Override public void run() {
            if (end == 0 || !isEnabled() || !isShown()) return;
            repeated = true;
            if (step(end) && canStep(end)) postDelayed(this, 60);
        }
    };

    public WearSlider(Context c) { this(c, null); }
    public WearSlider(Context c, AttributeSet attrs) {
        super(c, attrs);
        // ICS dereferences the replacement thumb even when null.
        setThumb(android.os.Build.VERSION.SDK_INT >= 16 ? null : new android.graphics.drawable.ColorDrawable(0));
        setProgressDrawable(null);
        setBackgroundDrawable(null);
        new WearMotion(this, reduced -> {
            systemReduced = reduced;
            if (reduced && motion.isStarted()) motion.end();
        });
        unit = getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        int padding = Ui.dp(c, 48);
        setPadding(padding, 0, padding, 0);
        int surface = WearTheme.color(c, R.color.wear_surface_container);
        int onSurface = WearTheme.color(c, R.color.wear_on_surface);
        int primary = WearTheme.color(c, R.color.wear_primary);
        int outline = WearTheme.color(c, R.color.wear_outline_variant);
        int inactive = alpha(WearTheme.color(c, R.color.wear_background), 77);
        enabledColors = new Colors(surface, onSurface, primary, inactive,
                WearTheme.color(c, R.color.wear_primary_container), alpha(primary, 128));
        disabledColors = new Colors(alpha(onSurface, 31), alpha(onSurface, 97), outline, inactive,
                surface, alpha(outline, 128));
        TypedArray a = c.obtainStyledAttributes(attrs, R.styleable.WearSlider);
        try {
            segments = Segments.values()[a.getInt(R.styleable.WearSlider_wearSegments, 0)];
            showMinimum = a.getBoolean(R.styleable.WearSlider_wearShowMinimumSegment, false);
            draggable = a.getBoolean(R.styleable.WearSlider_wearTrackDraggable, false);
            showFocus = a.getBoolean(R.styleable.WearSlider_wearInsetFocusRing, false);
            setIcons(a.getResourceId(R.styleable.WearSlider_wearIncreaseIcon, 0),
                    a.getResourceId(R.styleable.WearSlider_wearDecreaseIcon, 0));
        } finally { a.recycle(); }
        motion.setDuration(150);
        motion.setInterpolator(Compat.curve(0, 0, 0, 1));
        motion.addUpdateListener(a1 -> {
            fraction = (float) a1.getAnimatedValue();
            invalidate();
        });
    }

    private static int alpha(int color, int value) { return (color & 0xffffff) | (value << 24); }
    private int minimum() { return Build.VERSION.SDK_INT >= 26 ? getMin() : 0; }
    private boolean rtl() { return Compat.rtl(this); }

    /** Map SeekBar positions 0..steps+1 to a range. Steps excludes the two endpoints. */
    public void setValueRange(float start, float finish, int steps) {
        if (!(start < finish) || Float.isInfinite(start) || Float.isInfinite(finish)
                || steps < 0 || steps == Integer.MAX_VALUE)
            throw new IllegalArgumentException("Expected a finite increasing range and nonnegative steps");
        stopRepeat();
        valueStart = start;
        valueEnd = finish;
        mapped = true;
        if (Build.VERSION.SDK_INT >= 26) setMin(0);
        setMax(steps + 1);
        invalidate();
    }

    /** Integer values 1..count with a visible first segment at the minimum. */
    public void setStepCount(int count) {
        if (count < 2) throw new IllegalArgumentException("At least two values required");
        setValueRange(1, count, count - 2);
        setShowMinimumSegment(true);
        setSegments(count <= 8 ? Segments.ON : Segments.OFF);
    }

    public float getValue() {
        if (!mapped) return getProgress();
        double span = getMax() - (double) minimum();
        if (span <= 0 || getProgress() <= minimum()) return valueStart;
        if (getProgress() >= getMax()) return valueEnd;
        double ratio = (getProgress() - (double) minimum()) / span;
        return (float) (valueStart + ratio * (valueEnd - (double) valueStart));
    }

    private int position(float value) {
        if (!mapped) return Math.round(value);
        if (value <= valueStart) return minimum();
        if (value >= valueEnd) return getMax();
        double ratio = (value - (double) valueStart) / (valueEnd - (double) valueStart);
        return (int) Math.round(minimum() + ratio * (getMax() - (double) minimum()));
    }

    public void setValue(float value) {
        if (Float.isNaN(value)) throw new IllegalArgumentException("Invalid slider value");
        setProgress(position(value));
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (android.os.Build.VERSION.SDK_INT >= 19 && mapped) info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT, valueStart, valueEnd, getValue()));
    }

    @Override public boolean performAccessibilityAction(int action, android.os.Bundle args) {
        if (isEnabled()) {
            if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) return step(1);
            if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) return step(-1);
            if (mapped && Build.VERSION.SDK_INT >= 24 &&
                    action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId()) {
                String key = AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE;
                if (args == null || !args.containsKey(key) || Float.isNaN(args.getFloat(key))) return false;
                int next = position(args.getFloat(key));
                if (next == getProgress()) return false;
                userStep = true;
                try { setProgress(next); }
                finally { userStep = false; }
                return true;
            }
        }
        return android.os.Build.VERSION.SDK_INT >= 16 && super.performAccessibilityAction(action, args);
    }

    public void setSegments(Segments mode) {
        if (mode == null) throw new IllegalArgumentException("Missing segment mode");
        segments = mode;
        invalidate();
    }

    public void setShowMinimumSegment(boolean show) { showMinimum = show; invalidate(); }
    public void setTrackDraggable(boolean enabled) { draggable = enabled; }

    /** Disable the step transition when the caller already supplies animated values. */
    public void setProgressAnimationEnabled(boolean enabled) {
        animateProgress = enabled;
        if (!enabled) {
            motion.cancel();
            target = -1;
            invalidate();
        }
    }
    public void setInsetFocusRing(boolean enabled) { showFocus = enabled; invalidate(); }
    public void setFocusRingColor(int argb) { focusColor = argb; invalidate(); }

    public void setColors(Colors enabled, Colors disabled) {
        if (enabled == null || disabled == null) throw new IllegalArgumentException("Both palettes required");
        enabledColors = enabled;
        disabledColors = disabled;
        invalidate();
    }

    /** Use 0 to restore the built-in plus or minus. */
    public void setIcons(int increase, int decrease) {
        increaseIcon = increase == 0 ? null : Compat.drawable(getContext(), increase).mutate();
        decreaseIcon = decrease == 0 ? null : Compat.drawable(getContext(), decrease).mutate();
        invalidate();
    }

    @Override public void setOnSeekBarChangeListener(OnSeekBarChangeListener callback) {
        super.setOnSeekBarChangeListener(callback == null ? null : new OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                boolean byButton = userStep;
                userStep = false;
                callback.onProgressChanged(bar, value, fromUser || byButton);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { callback.onStartTrackingTouch(bar); }
            @Override public void onStopTrackingTouch(SeekBar bar) { callback.onStopTrackingTouch(bar); }
        });
    }

    @Override protected void onMeasure(int width, int height) {
        setMeasuredDimension(resolveSize(Ui.dp(getContext(), 180), width),
                resolveSize(Ui.dp(getContext(), 52), height));
    }

    private boolean canStep(int delta) {
        return isEnabled() && (delta < 0 ? getProgress() > minimum() : delta > 0 && getProgress() < getMax());
    }

    private boolean step(int delta) {
        if (!canStep(delta)) return false;
        focusEnd = delta;
        userStep = true;
        try { incrementProgressBy(delta); }
        finally { userStep = false; }
        if (Build.VERSION.SDK_INT >= 34)
            performHapticFeedback(canStep(delta) ? HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                    : HapticFeedbackConstants.GESTURE_END);
        else performHapticFeedback(Compat.tick());
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }

    private int side(float x) {
        float local = rtl() ? getWidth() - x : x;
        float control = Math.min(getPaddingLeft(), getWidth() / 2f);
        return local < control ? -1 : local >= getWidth() - control ? 1 : 0;
    }

    private void stopRepeat() {
        removeCallbacks(repeat);
        if (end != 0) {
            end = 0;
            setPressed(false);
            invalidate();
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled()) return false;
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            stopRepeat();
            int button = side(e.getX());
            dragging = button == 0 && draggable;
            if (button != 0 && canStep(button)) {
                end = button;
                pointer = e.getPointerId(0);
                repeated = false;
                setPressed(true);
                postDelayed(repeat, 500);
                invalidate();
                return true;
            }
        }
        if (dragging) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) dragging = false;
            return super.onTouchEvent(e);
        }
        if (end == 0) return false;
        int index = e.findPointerIndex(pointer);
        if (index < 0 || action == MotionEvent.ACTION_CANCEL ||
                (action == MotionEvent.ACTION_POINTER_UP && index == e.getActionIndex()) ||
                e.getY(index) < -slop || e.getY(index) > getHeight() + slop ||
                e.getX(index) < -slop || e.getX(index) > getWidth() + slop || side(e.getX(index)) != end) {
            stopRepeat();
        } else if (action == MotionEvent.ACTION_UP) {
            int delta = end;
            stopRepeat();
            if (!repeated && step(delta)) performClick();
        }
        return true;
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        if (isEnabled() && (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT)) {
            int delta = (code == KeyEvent.KEYCODE_DPAD_LEFT) != rtl() ? -1 : 1;
            return step(delta);
        }
        return super.onKeyDown(code, event);
    }

    @Override public void setEnabled(boolean enabled) {
        if (!enabled && repeat != null) stopRepeat();
        super.setEnabled(enabled);
    }

    @Override protected void onFocusChanged(boolean gain, int direction, Rect previous) {
        super.onFocusChanged(gain, direction, previous);
        if (gain) focusEnd = canStep(-1) ? -1 : 1;
        invalidate();
    }

    @Override protected void onVisibilityChanged(android.view.View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (visibility != VISIBLE && repeat != null) stopRepeat();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        if (!focused) stopRepeat();
        super.onWindowFocusChanged(focused);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        track.reset();
        int barHeight = Math.round(12 * unit);
        trackY = Math.round((h - barHeight) / 2f) + barHeight / 2f;
        float r = barHeight / 2f;
        if (w > getPaddingLeft() + getPaddingRight())
            track.addRoundRect(Compat.rect(getPaddingLeft(), trackY-r, w-getPaddingRight(), trackY+r), r, r, Path.Direction.CW);
    }

    @Override protected void onDetachedFromWindow() {
        stopRepeat();
        motion.cancel();
        target = -1;
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas c) {
        float h = getHeight(), w = getWidth(), y = trackY;
        Colors colors = isEnabled() ? enabledColors : disabledColors;
        p.setStyle(Paint.Style.FILL);
        p.setColor(colors.container);
        c.drawRoundRect(Compat.rect(0, 0, w, h), h/2, h/2, p);
        float control = Math.min(getPaddingLeft(), w / 2);
        float width = w - 2 * control;
        int min = minimum();
        long range = (long) getMax() - min;
        long count = range + (showMinimum ? 1 : 0);
        float value = count == 0 ? 0 : ((long) getProgress() - min + (showMinimum ? 1 : 0)) / (float) count;
        if (value != target) {
            motion.cancel();
            if (!animateProgress || target < 0 || dragging || !Compat.attached(this) || systemReduced)
                fraction = value;
            else {
                motion.setFloatValues(fraction, value);
                motion.start();
            }
            target = value;
        }
        boolean segmented = segments == Segments.ON || (segments == Segments.AUTO && range <= 9);
        float dot = 2 * unit, bar = 6 * unit;
        float active = segmented && fraction > 0
                ? (width + 2 * dot) * fraction + 4 * unit : width * fraction;
        int save = c.save();
        if (rtl()) { c.translate(w, 0); c.scale(-1, 1); }
        c.clipPath(track);
        p.setColor(colors.unselected);
        if (active < width) c.drawRoundRect(Compat.rect(control+active, y-dot, w-control, y+dot), dot, dot, p);
        p.setColor(colors.selected);
        if (active > 0) c.drawRoundRect(Compat.rect(control, y-bar, control+active, y+bar), bar, bar, p);
        // Skip indistinguishable dots for ranges larger than the physical pixel width.
        if (segmented && count <= width) {
            for (int i = 1; i < count; i++) {
                float ratio = i / (float) count;
                p.setColor(ratio <= fraction ? colors.selectedDot : colors.unselectedDot);
                c.drawCircle(control + ratio * (width + 2 * dot) - dot, y, dot, p);
            }
        }
        c.restoreToCount(save);
        if (end != 0) drawSection(c, end, control, false);
        if (showFocus && isFocused() && isEnabled()) {
            int focused = canStep(focusEnd) ? focusEnd : -focusEnd;
            if (canStep(focused)) drawSection(c, focused, control, true);
        }
        drawIcon(c, -1, control, decreaseIcon);
        drawIcon(c, 1, control, increaseIcon);
    }

    private void drawSection(Canvas c, int delta, float width, boolean ring) {
        int save = c.save();
        if ((delta > 0) != rtl()) { c.translate(getWidth(), 0); c.scale(-1, 1); }
        float inset = ring ? unit : 0;
        float outer = getHeight() / 2f - inset;
        corners[0] = corners[1] = corners[6] = corners[7] = outer;
        corners[2] = corners[3] = corners[4] = corners[5] = unit * 2 - inset;
        bounds.set(inset, inset, width-inset, getHeight()-inset);
        section.rewind();
        section.addRoundRect(bounds, corners, Path.Direction.CW);
        if (ring) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(6 * unit);
            p.setColor(WearTheme.color(getContext(), R.color.wear_background));
            c.save();
            c.clipPath(section);
            c.drawPath(section, p);
            c.restore();
            p.setStrokeWidth(2 * unit);
            p.setColor(focusColor);
        } else p.setColor(alpha(enabledColors.icon, 31));
        c.drawPath(section, p);
        c.restoreToCount(save);
    }

    private void drawIcon(Canvas c, int delta, float control, Drawable icon) {
        float x = (delta > 0) != rtl() ? getWidth() - control/2 : control/2;
        float y = getHeight()/2f;
        int color = (canStep(delta) ? enabledColors : disabledColors).icon;
        if (icon != null) {
            int size = Math.min(Math.round(control), Math.round(24 * unit));
            int l = Math.round(x - size/2f), top = Math.round(y - size/2f);
            icon.setBounds(l, top, l + size, top + size);
            Compat.tint(icon, color);
            icon.draw(c);
            return;
        }
        p.setColor(color);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2 * unit);
        float r = 6 * unit;
        // A single stroke prevents translucent plus signs from darkening at the joint.
        section.rewind();
        section.moveTo(x-r, y);
        section.lineTo(x+r, y);
        if (delta > 0) {
            section.moveTo(x, y-r);
            section.lineTo(x, y+r);
        }
        p.setStyle(Paint.Style.STROKE);
        c.drawPath(section, p);
    }
}
