// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Picker group geometry adapted from Wear Compose Material 3.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.text.TextUtils;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;

/** Shared heading, active wheel, rotary routing and bottom confirmation. */
public class WearPickerGroup extends LinearLayout {
    protected final EdgeButton confirm;
    protected final boolean large;
    private final TextView heading;
    private ValueAnimator labelFade;
    private CharSequence nextHeading;
    private final LinearLayout fields;
    private final ArrayList<WearPicker> wheels = new ArrayList<>();
    private WearPicker active;
    private boolean autoCenter;
    private boolean systemReduced;
    private WearPicker touchedActive;
    private int primaryPointer = -1;
    private boolean ignoreRemaining;
    private final MotionEvent.PointerProperties[] properties = {new MotionEvent.PointerProperties()};
    private final MotionEvent.PointerCoords[] coordinates = {new MotionEvent.PointerCoords()};

    public WearPickerGroup(Context c) { this(c, null); }
    public WearPickerGroup(Context c, AttributeSet attrs) {
        super(c, attrs);
        new WearMotion(this, reduced -> {
            systemReduced = reduced;
            if (reduced) {
                if (labelFade != null && labelFade.isStarted()) labelFade.end();
                centerWheel(false);
            }
        });
        setOrientation(VERTICAL);
        setMotionEventSplittingEnabled(false);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setBackgroundColor(WearTheme.color(c, R.color.wear_background));
        large = getResources().getConfiguration().screenWidthDp >= 225;
        heading = Ui.text(c, large ? 18 : 16, R.color.wear_primary);
        WearTheme.Font.TITLE.apply(heading);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, Ui.dp(c, 14), 0, Ui.dp(c, 5));
        if (android.os.Build.VERSION.SDK_INT >= 19) heading.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        addView(heading, -1, Ui.dp(c, 38));
        fields = new LinearLayout(c);
        fields.setMotionEventSplittingEnabled(false);
        fields.setBaselineAligned(false);
        fields.setGravity(Gravity.CENTER);
        if (android.os.Build.VERSION.SDK_INT >= 17) fields.setLayoutDirection(LAYOUT_DIRECTION_LTR);
        LayoutParams bounds = new LayoutParams(-1, 0, 1);
        bounds.topMargin = bounds.bottomMargin = Ui.dp(c, large ? 6 : 4);
        addView(fields, bounds);
        confirm = new EdgeButton(c);
        confirm.setCheckIcon(24);
        confirm.setBackgroundColor(WearTheme.color(c, R.color.wear_primary_dim));
        addView(confirm, -1, -2);
    }

    public void setOnConfirmListener(OnClickListener listener) {
        confirm.setOnClickListener(listener == null ? null : v -> {
            if (active != null) active.stopAndAlign();
            listener.onClick(v);
        });
    }

    public WearPicker addWheel(CharSequence label, int low, int high, boolean repeat, int widthDp) {
        return addWheelPixels(label, low, high, repeat, Ui.dp(getContext(), widthDp));
    }

    final WearPicker addWheelPixels(CharSequence label, int low, int high, boolean repeat, int width) {
        WearPicker picker = new WearPicker(getContext(), null, true);
        picker.setRange(low, high);
        picker.setRepeatOptions(repeat);
        picker.setContentDescription(label);
        picker.onActivate = () -> select(picker);
        picker.onAdvance = this::advance;
        picker.setOnItemClickListener((parent, item, position, id) -> {
            if (active != picker) return;
            if (touchedActive == picker || !isInTouchMode()) advance();
        });
        picker.setOnFocusChangeListener((v, focused) -> {
            if (focused) select(picker);
        });
        wheels.add(picker);
        fields.addView(picker, new LayoutParams(width, -1, width));
        // Only distribute negative remaining space on compact displays.
        resizeFields();
        if (active == null) select(picker);
        else picker.setActive(false);
        return picker;
    }

    // Measure all symbols together. CJK fallback fonts can be taller than the numeral font.
    final void alignTextRows(String sample) {
        if (android.os.Build.VERSION.SDK_INT < 28) return;
        android.text.TextPaint paint = WearPicker.optionText(getContext(), large ? 40 : 30, true).getPaint();
        String text = "0123456789" + sample;
        android.text.StaticLayout line = android.text.StaticLayout.Builder
                .obtain(text, 0, text.length(), paint, (int) Math.ceil(paint.measureText(text)) + 1)
                .setMaxLines(1).setIncludePad(false).setUseLineSpacingFromFallbacks(true).build();
        int minHeight = Ui.dp(getContext(), large ? 46 : 36);
        int measured = Math.max(minHeight, line.getHeight());
        int height = Math.min(measured, Ui.dp(getContext(), large ? 58 : 48));
        int row = height + Ui.dp(getContext(), large ? 6 : 4);
        // Center the line inside the option before adding the leading half-gap.
        int baseline = line.getLineBaseline(0) + (height - line.getHeight()) / 2 + (row - height) / 2;
        for (WearPicker wheel : wheels) wheel.setRowMetrics(row, baseline);
        for (int i = 0; i < fields.getChildCount(); i++) {
            if (fields.getChildAt(i) instanceof TextView) {
                TextView separator = (TextView) fields.getChildAt(i);
                separator.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                        separator.setTranslationY((b - t) / 2 - row / 2 + baseline - separator.getBaseline()));
            }
        }
    }

    private int desiredWidth;

    protected void setAutoCenter(boolean value) {
        autoCenter = value;
        requestLayout();
    }

    protected void addSpace(int dp) {
        fields.addView(new android.widget.Space(getContext()), Ui.dp(getContext(), dp), 1);
        resizeFields();
    }

    protected int activeIndex() { return wheels.indexOf(active); }

    // Calendar and period columns can change order after a locale change.
    String keyFor(WearPicker wheel) { return Integer.toString(wheels.indexOf(wheel)); }

    Bundle saveSelection() {
        Bundle result = new Bundle();
        for (WearPicker wheel : wheels) result.putInt(keyFor(wheel), wheel.getValue());
        if (active != null) result.putString("active", keyFor(active));
        return result;
    }

    void restoreSelection(Bundle state) {
        for (WearPicker wheel : wheels) {
            String key = keyFor(wheel);
            if (state.containsKey(key)) wheel.setValue(state.getInt(key));
        }
        restoreActiveWheel(state);
    }

    final void restoreActiveWheel(Bundle state) {
        for (WearPicker wheel : wheels)
            if (keyFor(wheel).equals(state.getString("active"))) select(wheel);
    }

    final boolean wheelsMoving() {
        for (WearPicker wheel : wheels) if (wheel.isMoving()) return true;
        return false;
    }

    // Only the selected wheel animates. Resolve dependent fields synchronously in order.
    final boolean correctOption(WearPicker wheel) {
        int target = wheel.nearestValidValue();
        if (target == wheel.getValue()) return false;
        if (wheel.animateCorrection(target)) return true;
        wheel.setValue(target);
        return false;
    }

    protected void advance() {
        int next = activeIndex() + 1;
        if (next < wheels.size()) select(wheels.get(next));
        else confirm.requestFocus();
    }

    protected void onSelectionChanged(int index) {}

    private void centerWheel(boolean animate) {
        if (!autoCenter || active == null || fields.getWidth() == 0) return;
        float x = Math.round((getWidth() - active.getWidth()) / 2f) - fields.getLeft() - active.getLeft();
        fields.animate().cancel();
        if (animate && Compat.attached(this) && !systemReduced) fields.animate().translationX(x).setDuration(250)
                .setInterpolator(Compat.curve(.2f, 0, 0, 1)).start();
        else fields.setTranslationX(x);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (changed) centerWheel(false);
    }
    private void resizeFields() {
        desiredWidth = 0;
        for (int i = 0; i < fields.getChildCount(); i++)
            desiredWidth += fields.getChildAt(i).getLayoutParams().width;
        requestLayout();
    }

    @Override protected void onMeasure(int width, int height) {
        if (desiredWidth > 0) fields.getLayoutParams().width =
                autoCenter || MeasureSpec.getMode(width) == MeasureSpec.UNSPECIFIED ? desiredWidth
                        : Math.min(desiredWidth, MeasureSpec.getSize(width));
        super.onMeasure(width, height);
        // Compose centers with nearest-pixel rounding, LinearLayout truncates.
        if (!autoCenter) {
            int space = getMeasuredWidth() - getPaddingLeft() - getPaddingRight() - fields.getMeasuredWidth();
            fields.setTranslationX(Math.round(space / 2f) - space / 2);
        }
    }

    protected WearPicker number(int label, int max) {
        return addWheel(getContext().getText(label), 0, max, true, 48);
    }

    protected void separator(boolean two, String text) {
        separator(two ? (large ? 36 : 28) : (large ? 24 : 16), text);
    }

    final void separator(int width, String text) {
        TextView colon = Ui.text(getContext(), large ? 40 : 30, R.color.wear_on_surface_variant);
        WearTheme.Font.NUMERAL.apply(colon);
        colon.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, large ? 40 : 30);
        colon.setText(text);
        colon.setGravity(Gravity.CENTER);
        // Compose measures the 12dp slot and each padding edge independently.
        int pixels = Ui.dp(getContext(), 12) + 2 * Ui.dp(getContext(), (width - 12) / 2f);
        fields.addView(colon, pixels, -1);
        resizeFields();
    }

    protected CharSequence headingFor(WearPicker wheel) { return wheel.getContentDescription(); }

    // AnimationSpecUtils.FadeLabel: fade through zero and swap the text there.
    // A blank period heading occupies its slot but must never show the old unit.
    protected void refreshHeading() {
        CharSequence text = headingFor(active);
        if (labelFade != null) labelFade.cancel();
        nextHeading = text;
        if (!Compat.attached(this) || heading.getWidth() == 0 || !isShown() || systemReduced
                || TextUtils.isEmpty(text) || TextUtils.isEmpty(heading.getText())
                || TextUtils.equals(text, heading.getText())) {
            heading.setText(text);
            heading.setAlpha(1);
            return;
        }
        if (labelFade == null) {
            labelFade = new ValueAnimator();
            labelFade.setDuration(350);
            labelFade.setInterpolator(t -> {
                double x = Math.sqrt(500) * t * .35;
                return t >= 1 ? 1 : (float) (1 - (1 + x) * Math.exp(-x));
            });
            labelFade.addUpdateListener(animation -> {
                float alpha = (float) animation.getAnimatedValue();
                if (alpha <= 0 && !TextUtils.equals(heading.getText(), nextHeading))
                    heading.setText(nextHeading);
                heading.setAlpha(Math.abs(alpha));
            });
        }
        labelFade.setFloatValues(heading.getAlpha(), -1);
        labelFade.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (labelFade != null && labelFade.isStarted()) labelFade.end();
        super.onDetachedFromWindow();
    }

    @Override protected boolean onRequestFocusInDescendants(int direction, android.graphics.Rect previous) {
        return active != null && active.requestFocus(direction, previous)
                || super.onRequestFocusInDescendants(direction, previous);
    }

    private void select(WearPicker picker) {
        if (active == picker) return;
        if (active != null) active.setActive(false);
        active = picker;
        active.setActive(true);
        refreshHeading();
        centerWheel(true);
        if (wheels.size() > 1) onSelectionChanged(activeIndex());
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            primaryPointer = -1;
            ignoreRemaining = false;
            if (event.getY() < fields.getTop() || event.getY() >= fields.getBottom())
                return super.dispatchTouchEvent(event);
            primaryPointer = event.getPointerId(0);
            touchedActive = active;
            float best = Float.MAX_VALUE;
            WearPicker nearest = null;
            for (WearPicker wheel : wheels) {
                float distance = Math.abs(event.getX() - fields.getX() - wheel.getLeft()
                        - wheel.getWidth() / 2f);
                if (distance < best) {
                    best = distance;
                    nearest = wheel;
                }
            }
            if (nearest != null) select(nearest);
        }
        // Disabling event splitting alone still lets AbsListView hand a drag to another
        // finger. Keep the first pointer's identity even when Android reorders indices.
        if (ignoreRemaining) return true;
        if (primaryPointer < 0) return super.dispatchTouchEvent(event);
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
            primaryPointer = -1;
            return super.dispatchTouchEvent(event);
        }
        if (event.getPointerCount() == 1) return super.dispatchTouchEvent(event);
        int index = event.findPointerIndex(primaryPointer);
        if (index < 0 || action == MotionEvent.ACTION_POINTER_DOWN) return true;
        if (action == MotionEvent.ACTION_POINTER_UP) {
            if (index != event.getActionIndex()) return true;
            // End the drag without turning a stationary first finger into a tap on Next.
            action = MotionEvent.ACTION_CANCEL;
            ignoreRemaining = true;
            primaryPointer = -1;
        }
        event.getPointerProperties(index, properties[0]);
        event.getPointerCoords(index, coordinates[0]);
        MotionEvent single = MotionEvent.obtain(event.getDownTime(), event.getEventTime(), action,
                1, properties, coordinates, event.getMetaState(), event.getButtonState(),
                event.getXPrecision(), event.getYPrecision(), event.getDeviceId(),
                event.getEdgeFlags(), event.getSource(), event.getFlags());
        try { return super.dispatchTouchEvent(single); }
        finally { single.recycle(); }
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (active != null && android.os.Build.VERSION.SDK_INT >= 26 &&
                event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER))
            return active.dispatchGenericMotionEvent(event);
        return super.dispatchGenericMotionEvent(event);
    }
}
