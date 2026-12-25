// Copyright 2025 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 FadingExpandingLabel.kt.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.text.Layout;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.TextView;

/** A wrap-content label that reveals the new text as its container changes height. */
public final class WearExpandingLabel extends TextView {
    private final ValueAnimator animation = ValueAnimator.ofFloat(0, 1);
    private boolean reduced, systemReduced, pending;
    private int from, target, current;

    public WearExpandingLabel(Context context) { this(context, null); }

    public WearExpandingLabel(Context context, AttributeSet attrs) {
        super(context, attrs);
        setIncludeFontPadding(false);
        setGravity(Gravity.TOP | Gravity.START);
        animation.setDuration(420);
        animation.setInterpolator(f -> {
            if (f >= 1) return 1;
            double t = f * .42 * Math.sqrt(260);
            return (float) (1 - (1 + t) * Math.exp(-t));
        });
        animation.addUpdateListener(a -> {
            current = from + Math.round((target - from) * a.getAnimatedFraction());
            requestLayout();
            invalidate();
        });
        new WearMotion(this, value -> {
            systemReduced = value;
            if (value) finishChange();
        });
    }

    public void setReduceMotion(boolean value) {
        reduced = value;
        if (value) finishChange();
    }

    private void finishChange() {
        pending = false;
        if (animation.isStarted()) animation.end();
    }

    @Override protected void onTextChanged(CharSequence text, int start, int before, int count) {
        super.onTextChanged(text, start, before, count);
        if (animation == null) return; // TextView constructor
        animation.cancel();
        pending = !reduced && !systemReduced && getHeight() > 0 && isShown();
        if (pending) requestLayout();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        int height = getMeasuredHeight();
        if (MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY || getWidth() != getMeasuredWidth()) {
            pending = false;
            animation.cancel();
            return;
        }
        if (pending) {
            pending = false;
            from = current = getHeight();
            target = height;
            if (from != target) animation.start();
        }
        if (animation.isStarted()) {
            if (height != target) animation.cancel();
            else setMeasuredDimension(getMeasuredWidthAndState(), resolveSize(current, heightSpec));
        }
    }

    @SuppressWarnings("deprecation")
    @Override protected void onDraw(Canvas canvas) {
        Layout layout = getLayout();
        int bottom = getHeight() - getCompoundPaddingBottom();
        if (!animation.isStarted() || layout == null || bottom <= getCompoundPaddingTop()) {
            super.onDraw(canvas);
            return;
        }
        int index = layout.getLineForVertical(bottom - getCompoundPaddingTop() - 1);
        int top = getCompoundPaddingTop() + layout.getLineTop(index);
        int end = getCompoundPaddingTop() + layout.getLineBottom(index);
        if (bottom >= end) {
            super.onDraw(canvas);
            return;
        }
        // Only the last partially visible line needs a compositing layer.
        int save = canvas.save();
        canvas.clipRect(0, 0, getWidth(), top);
        super.onDraw(canvas);
        canvas.restoreToCount(save);
        int alpha = Math.round(255 * Ui.clamp(2f * (bottom - top) / (end - top) - 1));
        if (alpha == 0) return;
        save = canvas.save();
        canvas.clipRect(0, top, getWidth(), bottom);
        canvas.saveLayerAlpha(0, top, getWidth(), bottom, alpha, Canvas.ALL_SAVE_FLAG);
        super.onDraw(canvas);
        canvas.restoreToCount(save);
    }

    @Override protected void onDetachedFromWindow() {
        finishChange();
        super.onDetachedFromWindow();
    }
}
