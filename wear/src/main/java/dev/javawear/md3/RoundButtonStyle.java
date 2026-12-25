// Adapted from AndroidX Wear Material 3 IconButton, TextButton and MotionScheme.
// Copyright 2024 The Android Open Source Project, Apache-2.0.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.view.View;

/** Shared container. Focus and pressed shapes leave the measured touch area unchanged. */
final class RoundButtonStyle {
    private final View owner;
    private final GradientDrawable shape = new GradientDrawable();
    private final GradientDrawable mask = new GradientDrawable();
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private ValueAnimator corners;
    private float radius;
    private WearToggleButton.Shape toggleShape;
    private boolean checked;

    void toggle(WearToggleButton.Shape mode, boolean selected) {
        toggleShape = mode;
        checked = selected;
        pressed();
    }

    boolean shouldAnimate() {
        return !reduced && !systemReduced && Compat.laidOut(owner) && owner.isShown();
    }
    private int inset, innerInset;
    private boolean animated = true, reduced, systemReduced, showFocus;

    RoundButtonStyle(View v) {
        owner = v;
        density = v.getResources().getDisplayMetrics().density;
        mask.setColor(0xffffffff);
        ring.setColor(0xffeee59a);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth((float) Math.ceil(2 * density));
        new WearMotion(v, enabled -> {
            systemReduced = enabled;
            reset();
        });
    }

    void size(int diameter) {
        int target = Math.max(48, diameter);
        int extent = Math.round(target * density);
        inset = Math.round((target - diameter) * density / 2);
        owner.setMinimumWidth(extent);
        owner.setMinimumHeight(extent);
        updateBackground();
        owner.requestLayout();
    }

    void updateBackground() {
        innerInset = inset + (focused() ? Math.round(4 * density) : 0);
        // A focused toggle uses a uniform pressed layer inside its focus ring.
        android.graphics.drawable.Drawable ripple = toggleShape != null && focused() ? shape
                : Compat.ripple(ColorStateList.valueOf(0x44ffffff), shape, mask);
        int l = owner.getPaddingLeft(), t = owner.getPaddingTop();
        int r = owner.getPaddingRight(), b = owner.getPaddingBottom();
        owner.setBackgroundDrawable(innerInset == 0 ? ripple : new InsetDrawable(ripple, innerInset));
        owner.setPadding(l, t, r, b);
        reset();
    }

    boolean focused() { return showFocus && owner.isFocused() && owner.isEnabled(); }

    void focus(boolean enabled) {
        showFocus = enabled;
        if (android.os.Build.VERSION.SDK_INT >= 26) owner.setDefaultFocusHighlightEnabled(!enabled);
        updateBackground();
    }

    void focusColor(int color) {
        ring.setColor(color);
        owner.invalidate();
    }

    void focusChanged() {
        if (showFocus) updateBackground();
    }

    void drawFocus(Canvas c) {
        if (!focused()) return;
        float edge = inset + ring.getStrokeWidth() / 2;
        float corner = Math.max(0, radius + innerInset - edge);
        c.drawRoundRect(Compat.rect(edge, edge, owner.getWidth()-edge, owner.getHeight()-edge), corner, corner, ring);
    }

    void colors(int fill, boolean outlined) {
        shape.setColor(fill);
        int border = owner.isEnabled() ? color(R.color.wear_outline) : disabled(51);
        shape.setStroke(outlined && !focused() ? Math.max(1, Math.round(density)) : 0, border);
    }

    int disabled(int alpha) { return (color(R.color.wear_on_surface) & 0xffffff) | (alpha << 24); }
    int color(int resource) { return WearTheme.color(owner.getContext(), resource); }

    void animate(boolean enabled) { animated = enabled; reset(); }
    void reduceMotion(boolean enabled) { reduced = enabled; reset(); }

    private void setRadius(float value) {
        radius = Math.max(0, value);
        shape.setCornerRadius(radius);
        mask.setCornerRadius(radius);
        if (focused()) owner.invalidate();
    }

    private float target() {
        float full = Math.max(0, Math.min(owner.getWidth(), owner.getHeight()) / 2f - innerInset);
        if (toggleShape != null) {
            boolean down = owner.isPressed() && owner.isEnabled();
            if (toggleShape == WearToggleButton.Shape.STATIC) return full;
            float outer = full + innerInset;
            if (toggleShape == WearToggleButton.Shape.VARIANT) {
                if (checked) outer = Math.min(outer, 18 * density);
                if (down) outer *= .66f;
            } else if (down) outer = Math.min(outer, 8 * density);
            return Math.max(0, outer - innerInset);
        }
        return animated && owner.isPressed() && owner.isEnabled() ? Math.min(8 * density, full) : full;
    }

    void reset() {
        if (corners != null) corners.cancel();
        setRadius(target());
    }

    void pressed() {
        if (!animated || !shouldAnimate() || radius == target()) {
            reset();
            return;
        }
        if (corners != null) corners.cancel();
        corners = ValueAnimator.ofFloat(radius, target());
        corners.setDuration(300);
        corners.setInterpolator(RoundButtonStyle::fastSpatial);
        corners.addUpdateListener(a -> setRadius((float) a.getAnimatedValue()));
        corners.start();
    }

    private static float fastSpatial(float fraction) {
        if (fraction >= 1) return 1;
        double time = fraction * .3;
        double decay = .7 * Math.sqrt(800);
        double angular = Math.sqrt(800 - decay * decay);
        return (float) (1 - Math.exp(-decay * time) * (Math.cos(angular * time)
                + decay / angular * Math.sin(angular * time)));
    }
}
