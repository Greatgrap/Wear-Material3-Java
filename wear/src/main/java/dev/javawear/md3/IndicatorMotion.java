// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Position animation from Wear Compose ScrollIndicatorDefaults.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.PathInterpolator;

final class IndicatorMotion {
    private final ValueAnimator animator = ValueAnimator.ofFloat(0, 1);
    private final View owner;
    private float fromStart, fromSize, toStart, toSize;
    private boolean initialized;
    float start, size;

    IndicatorMotion(View owner) {
        this.owner = owner;
        animator.setDuration(500);
        animator.setInterpolator(new PathInterpolator(0, 0, 0, 1));
        animator.addUpdateListener(a -> {
            float progress = a.getAnimatedFraction();
            start = fromStart + progress * (toStart - fromStart);
            size = fromSize + progress * (toSize - fromSize);
            owner.invalidate();
        });
    }

    void move(float position, float fraction, boolean animate) {
        if (initialized && position == toStart && fraction == toSize) return;
        animator.cancel();
        toStart = position;
        toSize = fraction;
        if (!initialized || !animate || !owner.isShown()) {
            start = position;
            size = fraction;
        } else {
            fromStart = start;
            fromSize = size;
            animator.start();
        }
        initialized = true;
    }

    void reset() {
        animator.cancel();
        initialized = false;
    }
}
