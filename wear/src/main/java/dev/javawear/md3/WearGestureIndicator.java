// Copyright 2026 The Android Open Source Project, Apache-2.0.
// Adapted from the Wear Compose Material 3 onehandedgesture indicators.
package dev.javawear.md3;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** A visual cue owned by a button, pager or list. Showing a cue never performs the action. */
public final class WearGestureIndicator implements View.OnAttachStateChangeListener {
    public enum Action { PRIMARY, DISMISS }

    private final View owner;
    private final GestureHand hand = new GestureHand();
    private final Path pointer = new Path();
    private final Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ValueAnimator animator = ValueAnimator.ofFloat(0, 1);
    private final float density;
    private final int tint;
    private boolean rightWrist, compact, reduced, systemReduced, showing;
    private Action action = Action.PRIMARY;
    private int time, exit;

    WearGestureIndicator(View owner) {
        this.owner = owner;
        density = owner.getResources().getDisplayMetrics().density;
        background.setColor(WearTheme.color(owner.getContext(), R.color.wear_tertiary));
        tint = WearTheme.color(owner.getContext(), R.color.wear_on_tertiary);
        pointer.moveTo(24, 0);
        pointer.cubicTo(35.572f, 0, 45.23f, 8.19f, 47.496f, 19.09f);
        pointer.lineTo(53, 22.268f);
        pointer.cubicTo(54.333f, 23.037f, 54.333f, 24.963f, 53, 25.732f);
        pointer.lineTo(47.496f, 28.909f);
        pointer.cubicTo(45.23f, 39.809f, 35.572f, 48, 24, 48);
        pointer.cubicTo(10.745f, 48, 0, 37.255f, 0, 24);
        pointer.cubicTo(0, 10.745f, 10.745f, 0, 24, 0);
        pointer.close();
        animator.setInterpolator(null);
        animator.addUpdateListener(a -> {
            time = Math.round(a.getAnimatedFraction() * a.getDuration());
            owner.invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                showing = false;
                owner.invalidate();
            }
        });
        owner.addOnAttachStateChangeListener(this);
        WearMotion preference = new WearMotion(owner, value -> {
            systemReduced = value;
            owner.invalidate();
        });
        if (Compat.attached(owner)) preference.onViewAttachedToWindow(owner);
    }

    public void setRightWrist(boolean value) { rightWrist = value; owner.invalidate(); }
    public void setCompact(boolean value) { compact = value; owner.invalidate(); }
    public void setReduceMotion(boolean value) { reduced = value; owner.invalidate(); }
    public boolean isShowing() { return showing; }

    /** Replay from the start, or wait for attachment if called while building a page. */
    public void show(Action value) {
        if (value == null) throw new IllegalArgumentException("Missing gesture action");
        cancel();
        action = value;
        exit = 450 + (value == Action.PRIMARY ? 617 : 600) + 200;
        time = 0;
        showing = true;
        if (Compat.attached(owner)) start();
    }

    private void start() {
        animator.setDuration(exit + 500);
        animator.start();
    }

    public void cancel() {
        if (!showing) return;
        showing = false;
        animator.cancel();
        owner.invalidate();
    }

    @Override public void onViewAttachedToWindow(View v) { if (showing) start(); }
    @Override public void onViewDetachedFromWindow(View v) { cancel(); }

    private boolean still() { return reduced || systemReduced; }

    private static float spring(int ms, boolean spatial) {
        if (ms <= 0) return 0;
        double t = ms * Math.sqrt(spatial ? 350 : 500) / 1000;
        if (!spatial) return (float) (1 - Math.exp(-t) * (1 + t));
        double w = Math.sqrt(.75);
        return (float) (1 - Math.exp(-.5 * t) * (Math.cos(w*t) + .5 / w * Math.sin(w*t)));
    }

    private float scale() {
        if (still()) return 1;
        return time < exit ? spring(time, true) : 1 - spring(time - exit, false);
    }

    int contentAlpha() {
        if (still()) return 0;
        float alpha = time < exit ? 1 - spring(time, false) : spring(time - exit, true);
        return Math.round(255 * Ui.clamp(alpha));
    }

    float scrollOffset() {
        return still() ? 0 : .5f * (spring(time - 600, false) - spring(time - 1000, false));
    }

    int scrollColor(int normal) {
        float t = still() ? 1 : time < exit ? spring(time, false) : 1 - spring(time - exit, false);
        int color = background.getColor();
        return android.graphics.Color.argb(Math.round(255 - 51*t),
                mix(normal >> 16, color >> 16, t), mix(normal >> 8, color >> 8, t), mix(normal, color, t));
    }

    private static int mix(int from, int to, float t) {
        return Math.round((from & 255) * (1-t) + (to & 255) * t);
    }

    void drawClick(Canvas canvas, int color) {
        int save = canvas.save();
        canvas.translate(owner.getWidth()/2f, owner.getHeight()/2f);
        float size = Math.min((compact ? 28 : 36) * density, Math.min(owner.getWidth(), owner.getHeight()));
        drawHand(canvas, scale() * size / 36, color);
        canvas.restoreToCount(save);
    }

    // Anchor the pointer tip to the indicator, with 6dp between them.
    void drawPointer(Canvas canvas, boolean bottom, float inset) {
        int save = canvas.save();
        boolean left = !bottom && Compat.rtl(owner);
        float gap = inset + 6 * density;
        canvas.translate(bottom ? owner.getWidth()/2f : left ? gap : owner.getWidth() - gap,
                bottom ? owner.getHeight() - gap : owner.getHeight()/2f);
        float s = scale() * density;
        canvas.scale(s, s);
        canvas.save();
        if (bottom) canvas.rotate(90);
        else if (left) canvas.scale(-1, 1);
        canvas.translate(-54, -24);
        canvas.drawPath(pointer, background);
        canvas.restore();
        canvas.translate(bottom ? 0 : left ? 30 : -30, bottom ? -30 : 0);
        drawHand(canvas, 1, tint);
        canvas.restoreToCount(save);
    }

    private void drawHand(Canvas canvas, float s, int color) {
        canvas.scale(rightWrist ? -s : s, s);
        hand.draw(canvas, action == Action.DISMISS, still() ? 0 : Math.max(0, time - 450), color);
    }
}
