// Copyright 2022, 2024 The Android Open Source Project, Apache-2.0.
// Picker and ScalingLazyColumnMeasure defaults adapted for ListView.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

/** Integer wheel. The selected value is the row nearest the center. */
public class WearPicker extends ListView {
    // Leave room for ListView's internal 100 units per row when calculating scroll range.
    private static final int REPEATED_COUNT = 10_000_000;
    private final int textSize;
    private int pitch, sharedBaseline;
    // Spacing belongs to the scroll pitch, never to the scaled option itself.
    private final int spacing;

    // Called during group construction, before the adapter creates its first row.
    void setRowMetrics(int height, int baseline) {
        pitch = height;
        sharedBaseline = baseline;
    }
    private final boolean timeField;
    private boolean active = true;
    private final Paint fade = new Paint();
    private final int activeTint, invalidTint;
    private boolean reduced;
    private final android.view.animation.Interpolator easing = Compat.curve(.25f, 0, .75f, 1);
    private int min = 0, max = 59;
    private int pendingIndex;
    private final RotaryInput rotary = new RotaryInput(this);
    private int rotaryTarget = -1;
    private boolean pending, touching, scrolling, stopping;
    private ValueAnimator snap;
    private final Runnable settle = this::settleIfIdle;
    public interface Formatter { CharSequence format(int value); }
    public interface OnValueChangedListener { void onValueChanged(int value); }
    private Formatter formatter;
    private OnValueChangedListener listener;
    private int lastValue;
    private int validMin = Integer.MIN_VALUE, validMax = Integer.MAX_VALUE;
    interface SettledListener { void onSettled(boolean moved); }
    private SettledListener onSettled;
    private boolean moved;

    void setOnSettledListener(SettledListener callback) { onSettled = callback; }

    void setValidOptions(int low, int high) {
        if (validMin == low && validMax == high) return;
        validMin = low;
        validMax = high;
        invalidate();
    }

    boolean isMoving() { return touching || scrolling || snap != null; }

    private void notifySettled() {
        if (isMoving()) return;
        boolean changed = moved;
        moved = false;
        if (onSettled != null) onSettled.onSettled(changed);
    }

    // On a repeating wheel cross the seam only when it strictly shortens the trip.
    int nearestValidValue() {
        int current = getValue();
        int clamped = Math.max(validMin, Math.min(current, validMax));
        if (!repeat || clamped == current) return clamped;
        int forward = (validMin - current + options()) % options();
        int back = (current - validMax + options()) % options();
        return forward == back ? clamped : forward < back ? validMin : validMax;
    }

    private int stepsTo(int value) {
        int steps = value - getValue();
        if (repeat && Math.abs(steps) * 2 > options()) steps -= Integer.signum(steps) * options();
        return steps;
    }

    boolean animateCorrection(int value) {
        if (!active || pending || getChildCount() == 0 || reduced) return false;
        snapTo(stepsTo(value));
        return true;
    }

    // Keep one absolute adapter target even after the center crosses several
    // rows. This also covers a correction across the repeating wheel seam.
    private void snapTo(int steps) {
        cancelSettle();
        int destination = centerIndex() + steps;
        int distance = steps * pitch + centerError();
        snap = ValueAnimator.ofInt(distance, 0);
        snap.setDuration(steps == 0 ? 140 : Math.min(320, 160 + 24 * Math.abs(steps)));
        if (steps != 0) snap.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
        snap.addUpdateListener(animation -> {
            int remaining = (int) animation.getAnimatedValue();
            int delta = (destination - centerIndex()) * pitch + centerError() - remaining;
            if (delta != 0) Compat.scroll(this, delta);
            if (animation.getAnimatedFraction() == 1f && animation == snap) {
                snap = null;
                if (centerIndex() != destination) {
                    // A dropped frame can exceed ListView's one-viewport scroll limit.
                    correctImmediately(min + destination % options());
                } else if (centerError() != 0) setSelectionFromTop(destination, 0);
                notifySettled();
            }
        });
        snap.start();
    }

    private void correctImmediately(int value) {
        setValue(value);
        moved = true;
        if (listener != null) listener.onValueChanged(value);
    }

    private int inactiveColor;

    void setInactiveColor(int color) { inactiveColor = WearTheme.color(getContext(), color); invalidate(); }

    public void setFormatter(Formatter value) {
        formatter = value;
        numbers.notifyDataSetChanged();
    }

    public void setOnValueChangedListener(OnValueChangedListener callback) {
        listener = callback;
        lastValue = getValue();
    }
    static TextView optionText(Context context, int size, boolean timeField) {
        TextView text = timeField ? new OptionRow(context) : Ui.text(context, size, R.color.wear_primary);
        (size == 30 ? WearTheme.Font.NUMERAL_SMALL : WearTheme.Font.NUMERAL).apply(text);
        if (timeField) text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, size);
        return text;
    }

    // LinearLayout can shrink a previously measured column. Fit against the row's final
    // width, leaving room for integer glyph advances in fallback fonts.
    private static final class OptionRow extends TextView {
        private final android.text.TextPaint measure = new android.text.TextPaint();
        private final android.graphics.Rect ink = new android.graphics.Rect();
        private boolean measuredInk;
        private float inkCorrection;

        float correction() {
            if (!measuredInk) {
                String label = getText().toString();
                getPaint().getTextBounds(label, 0, label.length(), ink);
                inkCorrection = ink.isEmpty() || getBaseline() < 0 ? 0
                        : getHeight() / 2f - getBaseline() - ink.exactCenterY();
                measuredInk = true;
            }
            return inkCorrection;
        }

        OptionRow(Context c) {
            super(c);
            setIncludeFontPadding(false);
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            measuredInk = false;
            int width = MeasureSpec.getSize(widthSpec) - getCompoundPaddingLeft() - getCompoundPaddingRight();
            measure.set(getPaint());
            measure.setTextScaleX(1);
            float natural = measure.measureText(getText(), 0, getText().length());
            float scale = 1;
            if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED && width > 0 && natural > width)
                scale = Math.max(1, width - Ui.dp(getContext(), 1)) / natural;
            if (getTextScaleX() != scale) setTextScaleX(scale);
            super.onMeasure(widthSpec, heightSpec);
        }
    }

    private boolean repeat;
    private final BaseAdapter numbers = new BaseAdapter() {
        @Override public int getCount() { return repeat ? REPEATED_COUNT : options(); }
        @Override public Integer getItem(int position) { return min + position % options(); }
        @Override public long getItemId(int position) { return position; }
        @Override public View getView(int position, View old, ViewGroup parent) {
            TextView t = old == null ? optionText(getContext(), textSize, timeField) : (TextView) old;
            if (old == null) {
                // setMaxLines can override TextView.setHeight. ListView must own the exact row pitch.
                t.setLayoutParams(new ListView.LayoutParams(LayoutParams.MATCH_PARENT, pitch));
                t.setGravity(Gravity.CENTER);
                t.setMaxLines(1);
                if (android.os.Build.VERSION.SDK_INT >= 16) t.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
            int value = min + position % options();
            if (timeField) ((OptionRow) t).measuredInk = false;
            t.setText(optionLabel(value));
            return t;
        }
    };

    private CharSequence optionLabel(int value) {
        return formatter != null ? formatter.format(value)
                : timeField && value >= 0 && value < 10 ? "0" + value : String.valueOf(value);
    }

    private boolean canStep(boolean forward) {
        return isEnabled() && options() > 1 && (repeat || (forward ? getValue() < max : getValue() > min));
    }

    // Expose the logical choices, never the repeated adapter's millions of rows.
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.NumberPicker");
        CharSequence label = optionLabel(getValue());
        info.setText(label);
        if (android.os.Build.VERSION.SDK_INT >= 30) info.setStateDescription(label);
        else if (!android.text.TextUtils.isEmpty(getContentDescription()))
            info.setContentDescription(android.text.TextUtils.concat(getContentDescription(), ", ", label));
        if (android.os.Build.VERSION.SDK_INT >= 19) {
            info.setCollectionInfo(null);
            if (min < max) info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                    AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, min, max, getValue()));
        }
        if (android.os.Build.VERSION.SDK_INT >= 16 && onActivate != null) {
            info.setSelected(active);
            info.setClickable(isEnabled());
            if (isEnabled()) info.addAction(AccessibilityNodeInfo.ACTION_CLICK);
        }
        info.setScrollable(canStep(true) || canStep(false));
        if (android.os.Build.VERSION.SDK_INT >= 16) {
            if (canStep(true)) info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            if (canStep(false)) info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
        }
    }

    @Override public void onInitializeAccessibilityEvent(AccessibilityEvent event) {
        super.onInitializeAccessibilityEvent(event);
        event.setClassName("android.widget.NumberPicker");
        event.setItemCount(options());
        int index = getValue() - min;
        event.setCurrentItemIndex(index);
        event.setFromIndex(index);
        event.setToIndex(index);
    }

    @Override public boolean performAccessibilityAction(int action, android.os.Bundle args) {
        if (android.os.Build.VERSION.SDK_INT < 16) return false;
        if (action == AccessibilityNodeInfo.ACTION_CLICK && onActivate != null) {
            if (!isEnabled()) return false;
            if (active) onAdvance.run();
            else onActivate.run();
            return true;
        }
        if (action != AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                && action != AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
            return super.performAccessibilityAction(action, args);
        boolean forward = action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD;
        if (!canStep(forward)) return false;
        if (onActivate != null) onActivate.run();
        int value = getValue();
        int next = forward ? (value == max ? min : value + 1) : (value == min ? max : value - 1);
        setValue(next);
        moved = true;
        if (listener != null) listener.onValueChanged(next);
        notifySettled();
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
        return true;
    }

    Runnable onActivate, onAdvance;

    public WearPicker(Context c) { this(c, null); }
    public WearPicker(Context c, AttributeSet attrs) { this(c, attrs, false); }
    WearPicker(Context c, AttributeSet attrs, boolean timeField) {
        super(c, attrs);
        this.timeField = timeField;
        activeTint = WearTheme.color(c, timeField ? R.color.wear_on_background : R.color.wear_primary);
        inactiveColor = WearTheme.color(c, timeField ? R.color.wear_secondary_dim : R.color.wear_on_surface_variant);
        invalidTint = (WearTheme.color(c, R.color.wear_on_surface) & 0xffffff) | 0x61000000;
        new WearMotion(this, value -> {
            reduced = value;
            if (value && snap != null) snap.end();
        });
        boolean large = getResources().getConfiguration().screenWidthDp >= 225;
        textSize = timeField && !large ? 30 : 40;
        spacing = timeField ? Ui.dp(c, large ? 6 : 4) : 0;
        pitch = Ui.dp(c, timeField && !large ? 36 : 46) + spacing;
        setVerticalScrollBarEnabled(false);
        setDivider(null);
        setSelector(new ColorDrawable(0));
        setOverScrollMode(OVER_SCROLL_NEVER);
        setClipToPadding(false);
        setAdapter(numbers);
        setOnItemClickListener((list, view, index, id) ->
                smoothScrollBy(view.getTop() - getPaddingTop(), 170));
        setOnScrollListener(new OnScrollListener() {
            @Override public void onScroll(android.widget.AbsListView l, int f, int n, int total) {
                if (pending || n == 0) return;
                int value = getValue();
                if (value == lastValue) return;
                moved = true;
                lastValue = value;
                if (listener != null) listener.onValueChanged(value);
            }
            @Override public void onScrollStateChanged(android.widget.AbsListView l, int state) {
                scrolling = state != SCROLL_STATE_IDLE;
                if (scrolling) moved = true;
                if (!scrolling && !stopping) {
                    rotaryTarget = -1;
                    // ListView still has to finish its fling bookkeeping during this callback.
                    scheduleSettle();
                }
            }
        });
    }

    private void cancelSettle() {
        removeCallbacks(settle);
        if (snap != null) {
            snap.cancel();
            snap = null;
        }
    }

    private void scheduleSettle() {
        removeCallbacks(settle);
        if (active && !touching && !scrolling) Compat.nextFrame(this, settle);
    }

    private void settleIfIdle() {
        if (!active || touching || scrolling || pending || getChildCount() == 0) return;
        int error = centerError();
        // Do not center an invalid row and then launch a second correction.
        // Empty ranges belong to a dependent field awaiting its parent.
        int steps = moved && validMin <= validMax && validMin >= min && validMax <= max
                ? stepsTo(nearestValidValue()) : 0;
        if (error != 0 || steps != 0) {
            if (reduced) {
                if (steps != 0) correctImmediately(nearestValidValue());
                else alignNow();
                notifySettled();
            } else snapTo(steps);
            return;
        }
        if (repeat && (centerIndex() < options() || centerIndex() >= REPEATED_COUNT - options())) {
            setValue(getValue());
        }
        notifySettled();
    }

    private void alignNow() {
        if (pending || getChildCount() == 0) return;
        int error = centerError();
        if (error != 0) Compat.scroll(this, error);
        if (centerError() != 0) setSelectionFromTop(centerIndex(), 0);
    }

    void stopAndAlign() {
        stopMotion();
        alignNow();
        notifySettled();
    }

    private void stopMotion() {
        cancelSettle();
        touching = false;
        rotary.reset();
        rotaryTarget = -1;
        stopping = true;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 19) cancelPendingInputEvents();
            // A zero-distance scroll ends AbsListView's current fling synchronously.
            if (getChildCount() > 0) super.smoothScrollBy(0, 0);
            scrolling = false;
        } finally { stopping = false; }
    }

    @Override protected void onDetachedFromWindow() {
        stopAndAlign();
        super.onDetachedFromWindow();
        cancelSettle();
    }

    void setActive(boolean selected) {
        if (selected == active) return;
        active = selected;
        if (!active) stopAndAlign();
        invalidate();
    }

    private int options() { return max - min + 1; }

    public void setRepeatOptions(boolean enabled) {
        if (repeat == enabled) return;
        if (enabled && options() > REPEATED_COUNT / 3) throw new IllegalArgumentException("Too many options");
        int value = getValue();
        repeat = enabled;
        numbers.notifyDataSetChanged();
        setValue(value);
    }

    public void setRange(int low, int high) {
        long size = (long) high - low + 1;
        if (size < 1 || size > (repeat ? REPEATED_COUNT / 3 : Integer.MAX_VALUE)) {
            throw new IllegalArgumentException("Invalid range");
        }
        int value = getValue();
        min = low;
        max = high;
        numbers.notifyDataSetChanged();
        setValue(value);
    }

    public void setValue(int value) {
        stopMotion();
        moved = false;
        pendingIndex = Math.max(min, Math.min(max, value)) - min;
        pending = true;
        lastValue = min + pendingIndex;
        if (repeat) pendingIndex += (REPEATED_COUNT / 2 / options()) * options();
        requestLayout();
    }

    private int centerIndex() {
        if (pending || getChildCount() == 0) return pendingIndex;
        int nearest = 0;
        for (int i = 1; i < getChildCount(); i++) {
            if (Math.abs(getChildAt(i).getTop() - getPaddingTop()) >
                    Math.abs(getChildAt(nearest).getTop() - getPaddingTop())) break;
            nearest = i;
        }
        return Math.min(numbers.getCount() - 1, getFirstVisiblePosition() + nearest);
    }

    int centerError() {
        if (pending || getChildCount() == 0) return 0;
        View row = getChildAt(centerIndex() - getFirstVisiblePosition());
        return row == null ? 0 : row.getTop() - getPaddingTop();
    }

    public int getValue() { return min + centerIndex() % options(); }

    @Override protected void layoutChildren() {
        // Measurement can restore the previous first row after a programmatic value change.
        if (pending) setSelectionFromTop(pendingIndex, 0);
        super.layoutChildren();
        if (getChildCount() > 0) pending = false;
    }

    @Override public boolean onGenericMotionEvent(MotionEvent event) {
        if (active && !touching && isEnabled() && getChildCount() > 0 && RotaryInput.matches(event)) {
            int steps = rotary.steps(event, pitch, false);
            if (steps != 0) {
                int from = rotaryTarget < 0 ? centerIndex() : rotaryTarget;
                int target = Math.max(0, Math.min(numbers.getCount() - 1, from + steps));
                rotary.feedback(target == from);
                if (target != from) {
                    cancelSettle();
                    smoothScrollBy(centerError() + (target - centerIndex()) * pitch, 140);
                    rotaryTarget = target;
                }
            }
            return true;
        }
        return super.onGenericMotionEvent(event);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (!active && action != MotionEvent.ACTION_CANCEL) return false;
        if (action == MotionEvent.ACTION_DOWN) {
            cancelSettle();
            touching = true;
            rotaryTarget = -1;
            rotary.reset();
        }
        boolean handled = super.dispatchTouchEvent(event);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL || !handled) {
            touching = false;
            scheduleSettle();
        }
        return handled;
    }

    @Override protected void onMeasure(int width, int height) {
        int h = resolveSize(3 * pitch, height);
        int edge = Math.max(0, timeField ? h / 2 - pitch / 2 : (h - pitch) / 2);
        setPadding(0, edge, 0, Math.max(0, h - pitch - edge));
        super.onMeasure(width, MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        int index = centerIndex();
        super.onSizeChanged(w, h, oldw, oldh);
        setSelectionFromTop(index, 0);
        int color = WearTheme.color(getContext(), R.color.wear_background);
        if (h > 0) fade.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{color, color & 0xffffff, color & 0xffffff, color},
                new float[]{0, .33f, .67f, 1}, Shader.TileMode.CLAMP));
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        int center = centerIndex() - getFirstVisiblePosition();
        if (center >= 0 && center < getChildCount()) {
            float shift = 0;
            for (int i = center; i >= 0; i--) shift = transform(i, shift, true, i == center);
            shift = 0;
            for (int i = center + 1; i < getChildCount(); i++) shift = transform(i, shift, false, false);
        }
        super.dispatchDraw(canvas);
        canvas.drawRect(0, 0, getWidth(), getHeight(), fade);
    }

    private float transform(int index, float shift, boolean above, boolean selected) {
        TextView v = (TextView) getChildAt(index);
        float inset = spacing * .5f;
        float distance = Math.min(getHeight() - v.getTop(), v.getBottom()) - inset + shift;
        float t = Ui.clamp(1 - distance / (getHeight() * .45f));
        float scale = 1 - .55f * easing.getInterpolation(t);
        v.setPivotX(v.getWidth() / 2f);
        v.setPivotY(above ? v.getHeight() - inset : inset);
        float offset = above ? shift : -shift;
        int baseline = sharedBaseline == 0 ? -1 : v.getBaseline();
        if (baseline >= 0) {
            offset += scale * (sharedBaseline - baseline);
        } else if (timeField && formatter != null) {
            // A fallback font can have a different baseline from the numeric font.
            float correction = ((OptionRow) v).correction();
            // Preserve normal ascenders and descenders (e.g. Aug) on a common baseline.
            if (Math.abs(correction) > pitch * .08f)
                offset += scale * correction;
        }
        v.setTranslationY(offset);
        v.setScaleX(scale);
        v.setScaleY(scale);
        if (timeField) v.setAlpha(active || selected ? 1 : 0);
        int color = (timeField ? active : selected) ? activeTint : inactiveColor;
        if (validMin != Integer.MIN_VALUE || validMax != Integer.MAX_VALUE) {
            int value = min + (getFirstVisiblePosition() + index) % options();
            if (value < validMin || value > validMax)
                color = invalidTint;
        }
        if (v.getCurrentTextColor() != color) v.setTextColor(color);
        float shrink = (pitch - spacing) * (1 - scale);
        return shift + (timeField ? Math.round(shrink) : shrink);
    }
}
