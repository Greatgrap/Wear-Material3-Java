// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Layout and repeat timings adapted from Stepper and RepeatableClickable.
package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.HapticFeedbackConstants;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Full-screen vertical integer stepper. */
public class WearStepper extends LinearLayout {
    public interface Listener { void onValueChanged(int value); }
    private final TextView display;
    private final FrameLayout centerContent;
    private final IconButton plus, minus;
    private int min = 0, max = 10, value;
    private Listener listener;
    private WearLevelIndicator indicator;

    public WearStepper(Context c) { this(c, null); }
    public WearStepper(Context c, AttributeSet attrs) {
        super(c, attrs);
        setBackgroundColor(WearTheme.color(c, R.color.wear_background));
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        plus = new RepeatButton(c, 1);
        minus = new RepeatButton(c, -1);
        plus.setImageResource(R.drawable.wear_add);
        minus.setImageResource(R.drawable.wear_remove);
        plus.setContentDescription("+");
        minus.setContentDescription("−");
        display = Ui.text(c, 40, R.color.wear_on_surface);
        WearTheme.Font.NUMERAL.apply(display);
        display.setGravity(Gravity.CENTER);
        if (android.os.Build.VERSION.SDK_INT >= 19) display.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        addButton(plus, Gravity.TOP);
        LayoutParams center = new LayoutParams(LayoutParams.MATCH_PARENT, 0, .3f);
        center.topMargin = center.bottomMargin = Ui.dp(c, 8);
        centerContent = new FrameLayout(c);
        centerContent.addView(display, new FrameLayout.LayoutParams(-1, -1));
        addView(centerContent, center);
        addButton(minus, Gravity.BOTTOM);
        setValue(0);
    }

    /** Replace the numeric readout. Pass null for an empty center. */
    public void setCenterContent(android.view.View content) {
        centerContent.removeAllViews();
        if (content == null) return;
        android.view.ViewGroup.LayoutParams bounds = content.getLayoutParams();
        centerContent.addView(content, new FrameLayout.LayoutParams(
                bounds == null ? LayoutParams.WRAP_CONTENT : bounds.width,
                bounds == null ? LayoutParams.WRAP_CONTENT : bounds.height, Gravity.CENTER));
    }

    public void showNumericValue() {
        centerContent.removeAllViews();
        centerContent.addView(display, new FrameLayout.LayoutParams(-1, -1));
    }

    public void setIcons(int increase, int decrease) {
        plus.setImageResource(increase);
        minus.setImageResource(decrease);
    }

    private void addButton(IconButton button, int edge) {
        Context c = getContext();
        FrameLayout row = new FrameLayout(c);
        row.addView(button, new FrameLayout.LayoutParams(Ui.dp(c, 60), Ui.dp(c, 48),
                Gravity.CENTER_HORIZONTAL | edge));
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, 0, .35f));
    }

    @Override protected void onMeasure(int width, int height) {
        int inset = Math.round(MeasureSpec.getSize(width) * .052f);
        int buttonHeight = Ui.dp(getContext(), 48);
        if (MeasureSpec.getMode(height) != MeasureSpec.UNSPECIFIED) {
            int available = Math.max(0, (int) ((MeasureSpec.getSize(height) - 2 * Ui.dp(getContext(), 8)) * .35f));
            inset = Math.min(inset, Math.max(0, available - buttonHeight));
            buttonHeight = Math.min(buttonHeight, available);
        }
        plus.getLayoutParams().height = minus.getLayoutParams().height = buttonHeight;
        getChildAt(0).setPadding(0, inset, 0, 0);
        getChildAt(2).setPadding(0, 0, 0, inset);
        super.onMeasure(width, height);
    }

    private final class RepeatButton extends IconButton implements Runnable {
        private boolean repeated;
        private final int delta;

        RepeatButton(Context c, int delta) {
            super(c);
            this.delta = delta;
            useStepperStyle();
            setOnClickListener(v -> step());
        }

        private void step() {
            if (!isEnabled()) return;
            setValue(value + delta);
            boolean boundary = value == min || value == max;
            if (android.os.Build.VERSION.SDK_INT >= 34)
                performHapticFeedback(boundary ? HapticFeedbackConstants.GESTURE_END
                        : HapticFeedbackConstants.SEGMENT_FREQUENT_TICK);
            else performHapticFeedback(Compat.tick());
        }

        @Override public void run() {
            if (!isEnabled() || !isPressed() || !isShown()) return;
            repeated = true;
            step();
            if (isEnabled()) postDelayed(this, 60);
        }

        @Override public boolean performClick() {
            return isEnabled() && super.performClick();
        }

        // Ordinary taps stay with ImageButton, including accessibility and keyboard clicks.
        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                repeated = false;
                removeCallbacks(this);
                if (isEnabled()) postDelayed(this, 500);
            } else if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
                removeCallbacks(this);
                if (repeated && action == MotionEvent.ACTION_UP) {
                    MotionEvent cancel = MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                    setPressed(false);
                    return true;
                }
            }
            return super.dispatchTouchEvent(event);
        }

        @Override protected void onDetachedFromWindow() {
            removeCallbacks(this);
            super.onDetachedFromWindow();
        }
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (display == null) return;
        display.setAlpha(enabled ? 1 : .38f);
        setValue(value);
    }

    public void setRange(int low, int high) {
        if (high < low) throw new IllegalArgumentException("Inverted range");
        min = low;
        max = high;
        setValue(value);
    }

    /** Link a sibling gauge without consuming the value listener. Pass null to unlink. */
    public void setLevelIndicator(WearLevelIndicator indicator) {
        this.indicator = indicator;
        updateIndicator();
    }

    private void updateIndicator() {
        if (indicator == null) return;
        indicator.setEnabled(isEnabled());
        indicator.setLevel(min == max ? 0 : (float) ((value - (double) min) / (max - (double) min)));
    }

    public void setListener(Listener listener) { this.listener = listener; }
    public int getValue() { return value; }
    public void setValue(int next) {
        int old = value;
        value = Math.max(min, Math.min(max, next));
        display.setText(String.valueOf(value));
        plus.setEnabled(isEnabled() && value < max);
        minus.setEnabled(isEnabled() && value > min);
        updateIndicator();
        if (old != value && listener != null) listener.onValueChanged(value);
    }
}
