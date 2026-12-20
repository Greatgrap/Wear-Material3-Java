/*
 * Copyright 2025 The Android Open Source Project
 * Licensed under the Apache License, Version 2.0 (see LICENSE).
 * Adapted from Wear Material3 ResponsiveTransformationSpec and TransitionAreaProgress
 * for View properties and a recycled ListView viewport.
 */
package dev.javawear.md3;

import android.view.View;
import android.view.animation.PathInterpolator;

final class ResponsiveTransform {
    private final PathInterpolator easing = new PathInterpolator(.3f, 0, .7f, 1);
    private final float minHeight, heightRange, minZone, shrink;

    ResponsiveTransform(int widthDp) {
        float large = Ui.clamp((widthDp - 192) / 48f);
        minHeight = .2f - .05f * large;
        heightRange = .4f - .1f * large;
        minZone = .35f + .05f * large;
        shrink = .3f + .1f * large;
    }

    // Each row is anchored on the side nearest the center. Carry the recovered
    // height outward so adjacent transformed rows retain the original divider.
    float apply(View row, float viewport, float distance, float shift, boolean above) {
        float relativeHeight = row.getHeight() / viewport;
        float ratio = Ui.clamp((relativeHeight - minHeight) / heightRange);
        float zone = Math.min(minZone + .2f * ratio, (1 + relativeHeight) / 2);
        float progress = easing.getInterpolation(Ui.clamp((distance + shift) / (viewport * zone)));
        float scale = 1 - shrink * (1 - progress);
        row.setPivotX(row.getWidth() * .5f);
        row.setPivotY(above ? row.getHeight() : 0);
        row.setTranslationY(above ? shift : -shift);
        row.setScaleX(scale);
        row.setScaleY(scale);
        row.setAlpha(.5f + .5f * progress);
        int height = (int) Math.ceil(row.getHeight() * scale);
        return shift + row.getHeight() - height;
    }
}
