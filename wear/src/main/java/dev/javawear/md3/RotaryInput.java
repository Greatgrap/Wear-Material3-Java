// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Sensitivity and timing adapted from Wear Foundation RotaryScrollable and Haptics.
package dev.javawear.md3;

import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.PathInterpolator;

final class RotaryInput {
    private final PathInterpolator easing = new PathInterpolator(.5f, 0, .5f, 1);
    private final View view;
    private final float factor;
    final boolean lowResolution;
    private float accumulated, speed;
    private long lastEvent = -1, lastFeedback = -100;
    private int device = -1;

    RotaryInput(View owner) {
        view = owner;
        factor = Build.VERSION.SDK_INT >= 26
                ? ViewConfiguration.get(owner.getContext()).getScaledVerticalScrollFactor() : 0;
        lowResolution = owner.getContext().getPackageManager()
                .hasSystemFeature("android.hardware.rotaryencoder.lowres");
    }

    static boolean matches(MotionEvent event) {
        return Build.VERSION.SDK_INT >= 26 && event.getActionMasked() == MotionEvent.ACTION_SCROLL
                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER);
    }

    void reset() {
        accumulated = speed = 0;
        lastEvent = -1;
    }

    float pixels(MotionEvent event) {
        if (Build.VERSION.SDK_INT < 26) return 0;
        long now = event.getEventTime(), elapsed = now - lastEvent;
        float delta = -event.getAxisValue(MotionEvent.AXIS_SCROLL) * factor;
        if (lastEvent < 0 || elapsed > 200 || elapsed < 0 || device != event.getDeviceId()) reset();
        else if (elapsed > 0) speed = .6f * speed + .4f * Math.abs(delta) * 1000 / elapsed;
        device = event.getDeviceId();
        lastEvent = now;
        return delta;
    }

    int steps(MotionEvent event, int pitch, boolean pager) {
        float delta = pixels(event);
        if (delta == 0 || pitch <= 0) return 0;
        if (lowResolution) return delta < 0 ? -1 : 1;
        float t = easing.getInterpolation(Ui.clamp((speed - 300) / 2700));
        float threshold = pitch / ((pager ? 5 : 1) * (1 + .5f * t));
        if (delta * accumulated < 0) accumulated = 0;
        accumulated += delta;
        int steps = Math.max(-2, Math.min(2, (int) (accumulated / threshold)));
        accumulated -= threshold * steps;
        return steps;
    }

    void feedback(boolean edge) {
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastFeedback < 30) return;
        lastFeedback = now;
        if (Build.VERSION.SDK_INT >= 34)
            view.performHapticFeedback(edge ? HapticFeedbackConstants.GESTURE_END
                    : HapticFeedbackConstants.SEGMENT_FREQUENT_TICK);
        else view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }
}
