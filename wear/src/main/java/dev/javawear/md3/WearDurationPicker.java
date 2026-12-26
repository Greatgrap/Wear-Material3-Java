// Copyright 2026 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 DurationPickerState.
package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;

/** Duration in whole seconds, default maximum 23:59:59, configurable up to 99:59:59. */
public final class WearDurationPicker extends WearPickerGroup {
    public enum Type { HOURS_MINUTES_SECONDS, HOURS_MINUTES, MINUTES_SECONDS }
    public interface OnDurationPickedListener { void onDurationPicked(int seconds); }
    private final WearPicker hours, minutes, seconds;
    private int min, max, leadingMax = -1;
    private boolean hasScrolled;
    private final Runnable adjust = this::adjustIfIdle;

    public WearDurationPicker(Context c) { this(c, null); }
    public WearDurationPicker(Context c, AttributeSet attrs) { this(c, attrs, Type.HOURS_MINUTES_SECONDS); }
    public WearDurationPicker(Context c, AttributeSet attrs, Type type) {
        super(c, attrs);
        boolean two = type != Type.HOURS_MINUTES_SECONDS;
        hours = type == Type.MINUTES_SECONDS ? null : number(R.string.wear_hours, 23);
        if (hours != null) separator(two, ":");
        minutes = number(R.string.wear_minutes, 59);
        if (type != Type.HOURS_MINUTES) {
            separator(two, ":");
            seconds = number(R.string.wear_seconds, 59);
        } else seconds = null;
        alignTextRows("");
        min = seconds == null ? 60 : 1;
        max = hours == null ? 3599 : seconds == null ? 86340 : 86399;
        for (WearPicker wheel : new WearPicker[]{hours, minutes, seconds}) {
            if (wheel == null) continue;
            wheel.setOnValueChangedListener(value -> validate());
            wheel.setOnSettledListener(moved -> {
                hasScrolled |= moved;
                if (hasScrolled) scheduleAdjustment();
            });
        }
        setDuration(min);
    }

    @Override android.os.Bundle saveSelection() {
        android.os.Bundle state = super.saveSelection();
        state.putBoolean("scrolled", hasScrolled);
        state.putInt("leadingMax", leadingMax);
        return state;
    }

    @Override void restoreSelection(android.os.Bundle state) {
        configureLeading(state.getInt("leadingMax", leadingMax));
        super.restoreSelection(state);
        hasScrolled = state.getBoolean("scrolled");
        validate();
        if (hasScrolled && Compat.attached(this)) scheduleAdjustment();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (hasScrolled) scheduleAdjustment();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(adjust);
    }

    private int limit() { return hours == null ? 3599 : seconds == null ? 359940 : 359999; }

    private void configureLeading(int initial) {
        int upper = Math.max(initial, max / (hours == null ? 60 : 3600));
        if (leadingMax == upper) return;
        leadingMax = upper;
        WearPicker leading = hours == null ? minutes : hours;
        leading.setRange(0, upper);
        leading.setRepeatOptions(upper >= 2);
    }

    /** Inclusive bounds in seconds. Minute-only displays round the bounds inward. */
    public void setRange(int low, int high) {
        if (low < 0 || low > high) throw new IllegalArgumentException("Invalid duration range");
        int unit = seconds == null ? 60 : 1;
        long first = ((long) low + unit - 1) / unit * unit;
        int last = high / unit * unit;
        if (first > last || last > limit()) throw new IllegalArgumentException("No representable duration range");
        min = (int) first;
        max = last;
        setInitialDuration(getDuration());
    }

    public int getDuration() {
        return (hours == null ? 0 : hours.getValue() * 3600) + minutes.getValue() * 60
                + (seconds == null ? 0 : seconds.getValue());
    }

    private void validate() {
        int h = hours == null ? 0 : hours.getValue();
        if (hours != null) hours.setValidOptions(min / 3600, max / 3600);
        // An option is valid when its prefix can still form a duration inside the bounds.
        minutes.setValidOptions(Math.max(0, min / 60 - h * 60), Math.min(59, max / 60 - h * 60));
        if (seconds != null) {
            int prefix = h * 3600 + minutes.getValue() * 60;
            seconds.setValidOptions(Math.max(0, min - prefix), Math.min(59, max - prefix));
        }
        confirm.setEnabled(isDurationValid());
    }

    public boolean isDurationValid() {
        int value = getDuration();
        return value >= min && value <= max;
    }

    private void scheduleAdjustment() {
        removeCallbacks(adjust);
        if (!isDurationValid()) Compat.nextFrame(this, adjust);
    }

    private void adjustIfIdle() {
        if (!Compat.attached(this) || !hasScrolled || isDurationValid() || wheelsMoving()) return;
        // Resolve higher units first. Only the active wheel may animate.
        for (WearPicker wheel : new WearPicker[]{hours, minutes, seconds}) {
            if (wheel == null) continue;
            if (correctOption(wheel)) return;
            validate();
        }
    }

    public void setDuration(int value) {
        if (value < min || value > max || (seconds == null && value % 60 != 0))
            throw new IllegalArgumentException("Duration outside range or precision");
        setInitialDuration(value);
    }

    /** Allows an initially invalid duration. Correction waits for the first scroll. */
    public void setInitialDuration(int value) {
        if (value < 0) throw new IllegalArgumentException("Negative duration");
        if (seconds == null) value -= value % 60;
        if (value > limit()) throw new IllegalArgumentException("Duration exceeds display limit");
        removeCallbacks(adjust);
        hasScrolled = false;
        configureLeading(value / (hours == null ? 60 : 3600));
        if (hours != null) hours.setValue(value / 3600);
        minutes.setValue(value / 60 % 60);
        if (seconds != null) seconds.setValue(value % 60);
        validate();
    }

    public void setOnDurationPickedListener(OnDurationPickedListener listener) {
        setOnConfirmListener(listener == null ? null : v -> {
            validate();
            if (confirm.isEnabled()) listener.onDurationPicked(getDuration());
        });
    }
}
