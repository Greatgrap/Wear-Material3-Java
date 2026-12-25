// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Wear Compose 1.8.0-beta01 ConfirmationDialog proportions and timeout adapted for Canvas.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;

/** Transient result dialog. Can be swiped away before the accessibility-adjusted timeout. */
public final class WearConfirmationDialog extends WearDialog {
    public enum Result { SUCCESS, FAILURE }
    private final Content page;
    private final Runnable timeout = this::dismiss;
    private int duration = 4000;

    public WearConfirmationDialog(Context c, Result result, CharSequence message) {
        this(c, new Content(c, result, message));
    }

    private WearConfirmationDialog(Context c, Content page) {
        super(c, page);
        this.page = page;
        page.setKeepScreenOn(true);
    }

    public WearConfirmationDialog setDurationMillis(int millis) {
        if (millis <= 0) throw new IllegalArgumentException("Duration must be positive");
        duration = millis;
        return this;
    }

    @Override public void setReduceMotion(boolean enabled) {
        super.setReduceMotion(enabled);
        page.reduced = enabled;
        if (enabled && page.animator != null) page.animator.end();
    }

    @Override protected void onStart() {
        super.onStart();
        int delay = duration;
        if (Build.VERSION.SDK_INT >= 29) {
            AccessibilityManager manager = getContext().getSystemService(AccessibilityManager.class);
            delay = manager.getRecommendedTimeoutMillis(duration,
                    AccessibilityManager.FLAG_CONTENT_ICONS | AccessibilityManager.FLAG_CONTENT_TEXT);
        }
        page.postDelayed(timeout, delay);
    }

    @Override protected void onStop() {
        page.removeCallbacks(timeout);
        super.onStop();
    }

    @android.annotation.SuppressLint("ViewConstructor") // Internal, programmatic dialog content.
    static final class Content extends View {
        private final boolean success, round;
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Path arc = new Path();
        private final Path check = new Path();
        private final android.graphics.PathMeasure checkMeasure = new android.graphics.PathMeasure();
        private final android.view.animation.Interpolator checkTiming =
                Compat.curve(.2f, 0, 0, 1);
        private static final int MOTION_MS = 470, CHECK_MS = 267;
        private final int container, foreground;
        private final CharSequence label;
        private float motion = 1, offset;
        private String displayed = "";
        private ValueAnimator animator;
        private boolean reduced;

        Content(Context c, Result result, CharSequence message) {
            super(c);
            success = result == Result.SUCCESS;
            if (success) {
                // wear_m3c_check_animation.xml uses a 520-unit viewport and one trimmed contour.
                Path contour = new Path();
                contour.moveTo(-147.5f, -20);
                contour.lineTo(-51.5f, 76);
                contour.lineTo(151.5f, -127);
                checkMeasure.setPath(contour, false);
            }
            round = Compat.round(getResources());
            label = message == null ? "" : message;
            setContentDescription(label);
            if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            setBackgroundColor(WearTheme.color(c, R.color.wear_background));
            container = WearTheme.color(c, success ? R.color.wear_on_primary : R.color.wear_on_error);
            foreground = WearTheme.color(c, success ? R.color.wear_primary : R.color.wear_error_dim);
            TextView style = new TextView(c);
            WearTheme.Font.ARC.apply(style);
            text.setTypeface(style.getTypeface());
            text.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 18,
                    getResources().getDisplayMetrics()));
            if (android.os.Build.VERSION.SDK_INT >= 21) text.setLetterSpacing(1.6f / 18);
            text.setColor(WearTheme.color(c, R.color.wear_on_background));
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (Build.VERSION.SDK_INT >= 30) {
                performHapticFeedback(success ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.REJECT);
            }
            if (reduced || WearMotion.reduced(getContext())) {
                motion = 1;
                return;
            }
            motion = 0;
            animator = ValueAnimator.ofFloat(0, 1);
            animator.setStartDelay(100);
            animator.setDuration(MOTION_MS);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                setMotionFraction(a.getAnimatedFraction());
            });
            animator.start();
        }

        void setMotionFraction(float fraction) {
            motion = fraction;
            invalidate();
        }

        @Override protected void onDetachedFromWindow() {
            if (animator != null) animator.cancel();
            super.onDetachedFromWindow();
        }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            float r = Math.max(1, Math.min(w, h) / 2f - text.descent() - Ui.dp(getContext(), 2));
            arc.reset();
            arc.addArc(Compat.rect(w/2f-r, h/2f-r, w/2f+r, h/2f+r), 150, -120);
            float length = round ? (float) (r * Math.PI * 2 / 3) : w * .9f;
            displayed = TextUtils.ellipsize(label, text, length, TextUtils.TruncateAt.END).toString();
            offset = (length - text.measureText(displayed)) / 2;
        }

        @Override protected void onDraw(Canvas c) {
            float size = Math.min(getWidth(), getHeight());
            float density = getResources().getDisplayMetrics().density;
            float half = Ui.dp(getContext(), (float) Math.ceil(size * .537 / density)) / 2f;
            float t = 1 - (float) Math.pow(1 - motion, 3);
            int save = c.save();
            c.translate(getWidth()/2f, getHeight()/2f);
            pen.setColor(container);
            pen.setStyle(Paint.Style.FILL);
            if (success) {
                float target = Ui.dp(getContext(), (float) Math.ceil(size * .648 / density)) / 2f;
                float height = half + (target - half) * t;
                c.rotate(45);
                c.drawRoundRect(Compat.rect(-half, -height, half, height), half, half, pen);
                c.rotate(-45);
            } else {
                float radius = half + (Math.min(half, Ui.dp(getContext(), 36)) - half) * t;
                c.translate((float) (-15 * Math.sin(4 * Math.PI * motion) * (1 - motion)), 0);
                pen.setAlpha(204);
                c.drawRoundRect(Compat.rect(-half, -half, half, half), radius, radius, pen);
            }
            pen.setStyle(Paint.Style.STROKE);
            pen.setColor(foreground);
            float u = Math.min(getResources().getDisplayMetrics().density, size / 130f);
            if (success) {
                pen.setStrokeCap(Paint.Cap.ROUND);
                pen.setStrokeWidth(34);
                pen.setStrokeJoin(Paint.Join.ROUND);
                float fraction = checkTiming.getInterpolation(Math.min(1f, motion * MOTION_MS / CHECK_MS));
                check.rewind();
                if (checkMeasure.getSegment(0, fraction * checkMeasure.getLength(), check, true)) {
                    // On KitKat and earlier getSegment alone may not invalidate the
                    // hardware renderer's path cache. Preserve the single contour.
                    if (Build.VERSION.SDK_INT < 21) check.rLineTo(0, 0);
                    c.scale(u / 10, u / 10);
                    c.translate(-8, 34);
                    c.scale(1.05507f, 1.05556f);
                    c.drawPath(check, pen);
                }
            } else {
                pen.setStrokeWidth(4.3f*u);
                c.drawCircle(0, 0, 19.5f*u, pen);
                c.drawLine(0, -11*u, 0, 2*u, pen);
                pen.setStyle(Paint.Style.FILL);
                c.drawCircle(0, 8.5f*u, 2.15f*u, pen);
            }
            c.restoreToCount(save);
            text.setAlpha(Math.round(255 * t));
            if (round) c.drawTextOnPath(displayed, arc, offset, 0, text);
            else c.drawText(displayed, getWidth() * .05f + offset, getHeight() - text.descent()
                    - Ui.dp(getContext(), 6), text);
        }
    }
}
