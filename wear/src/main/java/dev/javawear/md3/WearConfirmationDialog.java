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
import android.view.Gravity;
import android.widget.FrameLayout;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;

/** Transient result dialog. Can be swiped away before the accessibility-adjusted timeout. */
public final class WearConfirmationDialog extends WearDialog {
    public enum Result { SUCCESS, FAILURE, CONNECTION_FAILURE }
    private final Content page;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable timeout = this::dismiss;
    private int duration = 4000;

    public WearConfirmationDialog(Context c, Result result, CharSequence message) {
        this(c, new Content(c, result, message));
    }

    public WearConfirmationDialog(Content page) {
        this(page.getContext(), page);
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
        page.setReduceMotion(enabled);
    }

    @Override protected void onStart() {
        super.onStart();
        int delay = duration;
        if (Build.VERSION.SDK_INT >= 29) {
            AccessibilityManager manager = getContext().getSystemService(AccessibilityManager.class);
            delay = manager.getRecommendedTimeoutMillis(duration,
                    AccessibilityManager.FLAG_CONTENT_ICONS | (page.label.length() == 0 ? 0 : AccessibilityManager.FLAG_CONTENT_TEXT));
        }
        handler.removeCallbacks(timeout);
        handler.postDelayed(timeout, delay);
    }

    @Override protected void onStop() {
        handler.removeCallbacks(timeout);
        super.onStop();
    }

    @android.annotation.SuppressLint("ViewConstructor")
    public static final class Content extends FrameLayout {
        private final WearIcon icon;
        private final TextView caption;
        private final ConnectionFailureIcon connection;
        private final boolean success, round;
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Path arc = new Path();
        private final Path check = new Path();
        private final android.graphics.PathMeasure checkMeasure = new android.graphics.PathMeasure();
        private final android.view.animation.Interpolator checkTiming =
                Compat.curve(.2f, 0, 0, 1);
        private static final int MOTION_MS = 470, CHECK_MS = 267;
        private int container, foreground;
        private final CharSequence label;
        private float motion = 1, offset;
        private String displayed = "";
        private ValueAnimator animator;
        private boolean reduced, pendingMotion, pendingHaptic;

        public Content(Context c, Result result, CharSequence message) {
            this(c, result, message, null, false);
        }

        /** A custom confirmation with either a three-line caption or a curved label. */
        public Content(Context c, WearIcon icon, CharSequence message, boolean linear) {
            this(c, null, message, icon, linear);
        }

        private Content(Context c, Result result, CharSequence message, WearIcon custom, boolean linear) {
            super(c);
            if (result == null && custom == null) throw new IllegalArgumentException("Missing confirmation icon");
            setWillNotDraw(false);
            icon = custom;
            caption = linear ? Ui.text(c, 16, R.color.wear_on_background) : null;
            connection = result == Result.CONNECTION_FAILURE ? new ConnectionFailureIcon() : null;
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
            if (!linear && label.length() > 0) setContentDescription(label);
            if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            setBackgroundColor(WearTheme.color(c, R.color.wear_background));
            container = WearTheme.color(c, success || icon != null ? R.color.wear_on_primary : R.color.wear_on_error);
            foreground = WearTheme.color(c, success || icon != null ? R.color.wear_primary : R.color.wear_error_dim);
            TextView style = new TextView(c);
            WearTheme.Font.ARC.apply(style);
            text.setTypeface(style.getTypeface());
            text.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 18,
                    getResources().getDisplayMetrics()));
            if (android.os.Build.VERSION.SDK_INT >= 21) text.setLetterSpacing(1.6f / 18);
            text.setColor(WearTheme.color(c, R.color.wear_on_background));
            if (icon != null) {
                int size = Ui.dp(c, linear ? 36 : 52);
                icon.setTintColor(foreground);
                addView(icon, new LayoutParams(size, size, Gravity.CENTER));
            }
            if (caption != null) {
                WearTheme.Font.TITLE.apply(caption);
                caption.setGravity(Gravity.CENTER);
                caption.setMaxLines(3);
                caption.setEllipsize(TextUtils.TruncateAt.END);
                caption.setText(label);
                addView(caption, new LayoutParams(-1, -2));
            }
            new WearMotion(this, value -> {
                if (value && animator != null) animator.end();
            });
        }

        public void setColors(int iconColor, int containerColor, int textColor) {
            foreground = iconColor;
            container = containerColor;
            text.setColor(textColor);
            if (icon != null) icon.setTintColor(iconColor);
            if (caption != null) caption.setTextColor(textColor);
            invalidate();
        }

        public void setReduceMotion(boolean value) {
            reduced = value;
            if (value && animator != null) animator.end();
        }

        private int boxSize, centerY;

        @Override protected void onMeasure(int width, int height) {
            super.onMeasure(width, height);
            centerY = getMeasuredHeight() / 2;
            if (caption == null) return;
            int gap = Ui.dp(getContext(), 8);
            int padding = Math.round(getMeasuredWidth() * .12f);
            int limit = Math.max(0, getMeasuredHeight() - Ui.dp(getContext(), 48) - gap * 2);
            caption.measure(MeasureSpec.makeMeasureSpec(Math.max(0, getMeasuredWidth() - 2 * padding),
                    MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
            int block = label.length() == 0 ? 0 : caption.getMeasuredHeight() + gap * 2;
            boxSize = Math.min(Ui.dp(getContext(), 80), Math.max(0, getMeasuredHeight() - block));
            centerY = (getMeasuredHeight() - block) / 2;
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            if (caption == null) return;
            icon.offsetTopAndBottom(centerY - getHeight() / 2);
            int left = (getWidth() - caption.getMeasuredWidth()) / 2;
            int top = centerY + boxSize / 2 + Ui.dp(getContext(), 8);
            caption.layout(left, top, left + caption.getMeasuredWidth(), top + caption.getMeasuredHeight());
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            pendingHaptic = icon == null;
            pendingMotion = true;
        }

        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (focused && pendingHaptic) invalidate();
        }

        private void startMotion() {
            pendingMotion = false;
            if (reduced || WearMotion.reduced(getContext())) {
                setMotionFraction(1);
                return;
            }
            setMotionFraction(0);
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
            if (caption != null) caption.setAlpha(1 - (float) Math.pow(1 - fraction, 3));
            invalidate();
        }

        @Override protected void onDetachedFromWindow() {
            pendingMotion = pendingHaptic = false;
            if (animator != null) animator.cancel();
            animator = null;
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

        private static float springResidual(float seconds) {
            double t = seconds * Math.sqrt(350);
            double angle = t * Math.sqrt(.75);
            return (float) (Math.exp(-t * .5) * (Math.cos(angle) + Math.sin(angle) / Math.sqrt(3)));
        }

        @Override protected void onDraw(Canvas c) {
            // Start from a visible frame. A newly attached dialog may not yet
            // own window focus and a restored back-stack page may be hidden.
            if (pendingMotion && isShown()) startMotion();
            if (pendingHaptic && hasWindowFocus() && isShown()) {
                pendingHaptic = false;
                WearHaptics.result(this, success);
            }
            float size = Math.min(getWidth(), getHeight());
            float density = getResources().getDisplayMetrics().density;
            float half = Ui.dp(getContext(), (float) Math.ceil(size * .537 / density)) / 2f;
            float t = 1 - (float) Math.pow(1 - motion, 3);
            int save = c.save();
            c.translate(getWidth()/2f, caption == null ? getHeight()/2f : centerY);
            pen.setColor(container);
            pen.setStyle(Paint.Style.FILL);
            if (icon != null) {
                if (caption != null) half = boxSize / 2f;
                float corner = Math.min(half, Ui.dp(getContext(), caption == null ? 36 : 26));
                float radius = half + (corner - half) * t;
                c.rotate(-45 * (1 - t));
                c.drawRoundRect(Compat.rect(-half, -half, half, half), radius, radius, pen);
            } else if (success) {
                float target = Ui.dp(getContext(), (float) Math.ceil(size * .648 / density)) / 2f;
                float height = half + (target - half) * t;
                c.rotate(45);
                c.drawRoundRect(Compat.rect(-half, -height, half, height), half, half, pen);
                c.rotate(-45);
            } else {
                float radius = half + (Math.min(half, Ui.dp(getContext(), 36)) - half) * t;
                // FailureContentTransition starts at -8 px, pulls to -15 and springs back.
                float elapsed = Math.max(0, motion * MOTION_MS - 50);
                float shift = elapsed < 140 ? -8 - 7 * checkTiming.getInterpolation(elapsed / 140)
                        : -15 * springResidual((elapsed - 140) / 1000f);
                c.translate(motion == 1 ? 0 : shift, 0);
                pen.setAlpha(Math.round(pen.getAlpha() * .8f));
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
            } else if (connection != null) {
                connection.draw(c, pen, u, motion * MOTION_MS);
            } else if (icon == null) {
                pen.setStrokeWidth(4.3f*u);
                c.drawCircle(0, 0, 19.5f*u, pen);
                c.drawLine(0, -11*u, 0, 2*u, pen);
                pen.setStyle(Paint.Style.FILL);
                c.drawCircle(0, 8.5f*u, 2.15f*u, pen);
            }
            c.restoreToCount(save);
            if (caption != null) return;
            int alpha = text.getAlpha();
            text.setAlpha(Math.round(alpha * t));
            if (round) c.drawTextOnPath(displayed, arc, offset, 0, text);
            else c.drawText(displayed, getWidth() * .05f + offset, getHeight() - text.descent()
                    - Ui.dp(getContext(), 6), text);
            text.setAlpha(alpha);
        }
    }
}
