// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 Placeholder.kt and MotionTokens.kt.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;

/** Wrap a content slot to keep its measured size while data loads. Initially loading. */
public final class WearPlaceholder extends FrameLayout {
    private static final Interpolator SWEEP = Compat.curve(.3f, 0, .7f, 1);
    private static final Interpolator REVEAL = Compat.curve(0, .2f, 1, .6f);
    private static final Interpolator IN = Compat.curve(.2f, 0, 0, 1);
    private static final Interpolator OUT = Compat.curve(.3f, 0, 1, 1);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final Matrix matrix = new Matrix();
    private final int[] location = new int[2];
    private final LinearGradient gradient;
    private final int fill;
    private final ValueAnimator transition = ValueAnimator.ofFloat(0, 1);
    private boolean loading = true, reduced, systemReduced, shimmer = true;
    private float mask = 1, content, radius = Float.MAX_VALUE;
    private float initialMask, initialContent;
    private int savedFocus, savedAccessibility;
    private boolean waiting;
    private final Runnable wake = () -> { waiting = false; invalidate(); };

    public WearPlaceholder(Context context) { this(context, null); }

    public WearPlaceholder(Context context, AttributeSet attrs) {
        super(context, attrs);
        int ink = WearTheme.color(context, R.color.wear_on_surface);
        int base = WearTheme.color(context, R.color.wear_surface_container);
        fill = Color.rgb(mix(Color.red(base), Color.red(ink)), mix(Color.green(base), Color.green(ink)),
                mix(Color.blue(base), Color.blue(ink)));
        int transparent = ink & 0xffffff;
        gradient = new LinearGradient(-1, -1, 1, 1, new int[]{transparent, ink, transparent},
                new float[]{.1f, .65f, .9f}, Shader.TileMode.CLAMP);
        blockContent(true);
        transition.setInterpolator(null);
        transition.addUpdateListener(a -> {
            float f = a.getAnimatedFraction();
            if (loading) {
                content = initialContent * OUT.getInterpolation(Ui.clamp(1 - f * 400 / 150));
                float phase = (f * 400 - 150) / 250;
                mask = initialMask + (1 - initialMask) * (phase < 0 ? 0 : IN.getInterpolation(.1f + .9f * phase));
            } else {
                float alpha = REVEAL.getInterpolation(Ui.clamp(f * 300 / 80));
                content = initialContent + (1 - initialContent) * alpha;
                mask = initialMask * (1 - alpha);
            }
            invalidate();
        });
        new WearMotion(this, value -> {
            systemReduced = value;
            if (value) settle();
            else invalidate();
        });
    }

    private static int mix(int base, int ink) { return Math.round(.9f * base + .1f * ink); }

    public boolean isLoading() { return loading; }

    public void setLoading(boolean value) {
        if (loading == value) return;
        loading = value;
        blockContent(value);
        transition.cancel();
        cancelWake();
        if (!isShown() || !Compat.attached(this) || !motionAllowed()) {
            settle();
            return;
        }
        initialMask = mask;
        initialContent = content;
        transition.setDuration(value ? 400 : 80);
        transition.start();
    }

    public void setCornerRadiusDp(float dp) {
        if (!(dp >= 0)) throw new IllegalArgumentException("Negative radius");
        radius = dp * getResources().getDisplayMetrics().density;
        invalidate();
    }

    public void setShimmerEnabled(boolean enabled) {
        shimmer = enabled;
        if (!enabled) cancelWake();
        invalidate();
    }

    public void setReduceMotion(boolean enabled) {
        reduced = enabled;
        if (enabled) settle();
        else invalidate();
    }

    private boolean motionAllowed() {
        return !reduced && !systemReduced
                && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled());
    }

    private void blockContent(boolean block) {
        if (block) {
            savedFocus = getDescendantFocusability();
            setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
            if (getFocusedChild() != null) getFocusedChild().clearFocus();
            if (Build.VERSION.SDK_INT >= 19) {
                savedAccessibility = getImportantForAccessibility();
                setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            }
        } else {
            setDescendantFocusability(savedFocus);
            if (Build.VERSION.SDK_INT >= 19) setImportantForAccessibility(savedAccessibility);
        }
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        return loading || super.onInterceptTouchEvent(event);
    }

    // Loading consumes the gesture without an action. In the ready state
    // View.onTouchEvent handles click detection and calls performClick itself.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent event) {
        return loading || super.onTouchEvent(event);
    }

    @Override public boolean performClick() {
        return !loading && super.performClick();
    }

    @Override public void addChildrenForAccessibility(java.util.ArrayList<View> children) {
        if (!loading && Build.VERSION.SDK_INT >= 16) super.addChildrenForAccessibility(children);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        bounds.set(0, 0, w, h);
    }

    @SuppressWarnings("deprecation")
    @Override protected void dispatchDraw(Canvas canvas) {
        if (mask > 0) {
            float r = Math.min(radius, Math.min(getWidth(), getHeight()) / 2f);
            paint.setColor(fill);
            paint.setAlpha(Math.round(mask * 255));
            canvas.drawRoundRect(bounds, r, r, paint);
            if (loading && shimmer && motionAllowed() && isShown() && getWindowVisibility() == VISIBLE) {
                drawSweep(canvas, r, AnimationUtils.currentAnimationTimeMillis() % 2000);
            }
        }
        if (content >= 1) super.dispatchDraw(canvas);
        else if (content > 0) {
            int save = canvas.saveLayerAlpha(bounds, Math.round(content * 255), Canvas.ALL_SAVE_FLAG);
            super.dispatchDraw(canvas);
            canvas.restoreToCount(save);
        }
    }

    private void drawSweep(Canvas canvas, float r, long phase) {
        if (phase >= 800) {
            if (!waiting) waiting = postDelayed(wake, 2000 - phase);
            return;
        }
        View root = getRootView();
        float dimension = Math.max(root.getWidth(), root.getHeight());
        float f = phase / 800f;
        float center = dimension * (2 * SWEEP.getInterpolation(f) - .5f);
        float half = dimension * 1.41421356f;
        getLocationInWindow(location);
        matrix.setScale(half, half);
        matrix.postTranslate(center - location[0], center - location[1]);
        gradient.setLocalMatrix(matrix);
        paint.setShader(gradient);
        paint.setAlpha(Math.round(255 * mask * Math.min(f, 1 - f)));
        canvas.drawRoundRect(bounds, r, r, paint);
        paint.setShader(null);
        if (Build.VERSION.SDK_INT >= 16) postInvalidateOnAnimation();
        else postInvalidateDelayed(16);
    }

    private void cancelWake() {
        if (waiting) removeCallbacks(wake);
        waiting = false;
    }

    private void settle() {
        cancelWake();
        transition.cancel();
        mask = loading ? 1 : 0;
        content = loading ? 0 : 1;
        invalidate();
    }

    @Override protected void onDetachedFromWindow() {
        settle();
        super.onDetachedFromWindow();
    }
}
