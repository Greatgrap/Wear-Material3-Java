// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 OpenOnPhoneDialog.kt.
package dev.javawear.md3;

import android.animation.ArgbEvaluator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.TextView;

/** A timed prompt. The host app is responsible for launching the action on the phone. */
public final class WearOpenOnPhoneDialog extends WearDialog {
    public static final int DEFAULT_DURATION_MILLIS = 4000;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = this::dismiss;
    private final Content page;
    private int duration = DEFAULT_DURATION_MILLIS;

    public WearOpenOnPhoneDialog(Context context) {
        this(context, context.getText(R.string.wear_open_on_phone));
    }

    public WearOpenOnPhoneDialog(Context context, CharSequence message) {
        this(context, new Content(context, message));
    }

    private WearOpenOnPhoneDialog(Context context, Content content) {
        super(context, content);
        page = content;
        page.setKeepScreenOn(true);
    }

    public WearOpenOnPhoneDialog setDurationMillis(int millis) {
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
            int flags = AccessibilityManager.FLAG_CONTENT_ICONS;
            if (!TextUtils.isEmpty(page.message)) flags |= AccessibilityManager.FLAG_CONTENT_TEXT;
            delay = manager.getRecommendedTimeoutMillis(duration, flags);
        }
        page.start(delay);
        handler.removeCallbacks(timeout);
        handler.postDelayed(timeout, delay);
    }

    @Override protected void onStop() {
        handler.removeCallbacks(timeout);
        super.onStop();
    }

    /** Standalone content. Call start to replay it. The owner controls dismissal. */
    @android.annotation.SuppressLint("ViewConstructor")
    public static final class Content extends View {
        private final PhoneIcon icon = new PhoneIcon();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Path arc = new Path();
        private final ArgbEvaluator blend = new ArgbEvaluator();
        private final int ink, fill, active, track;
        private final boolean round;
        private final String message;
        private String caption = "";
        private float offset;
        private boolean reduced, systemReduced;
        private long started;
        private int duration = DEFAULT_DURATION_MILLIS;

        public Content(Context c, CharSequence label) {
            super(c);
            message = label == null ? "" : label.toString();
            setContentDescription(message.isEmpty() ? c.getText(R.string.wear_open_on_phone) : message);
            round = Compat.round(getResources());
            setBackgroundColor(WearTheme.color(c, R.color.wear_background));
            fill = WearTheme.color(c, R.color.wear_primary_container);
            ink = WearTheme.color(c, R.color.wear_on_primary_container);
            active = WearTheme.color(c, R.color.wear_primary);
            track = WearTheme.color(c, R.color.wear_on_primary);
            paint.setStrokeCap(Paint.Cap.ROUND);
            TextView style = new TextView(c);
            WearTheme.Font.ARC.apply(style);
            text.setTypeface(style.getTypeface());
            text.setColor(WearTheme.color(c, R.color.wear_on_background));
            text.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 18,
                    getResources().getDisplayMetrics()));
            if (Build.VERSION.SDK_INT >= 21) text.setLetterSpacing(1.6f / 18);
            new WearMotion(this, value -> { systemReduced = value; invalidate(); });
        }

        public void setReduceMotion(boolean value) { reduced = value; invalidate(); }

        public void start(int millis) {
            if (millis <= 0) throw new IllegalArgumentException("Duration must be positive");
            duration = millis;
            started = SystemClock.uptimeMillis();
            invalidate();
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (started == 0) start(duration);
        }

        @Override protected void onDetachedFromWindow() {
            started = 0;
            super.onDetachedFromWindow();
        }

        @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            float r = Math.max(1, Math.min(w, h)/2f - text.descent() - Ui.dp(getContext(), 2));
            arc.rewind();
            arc.addArc(Compat.rect(w/2f-r, h/2f-r, w/2f+r, h/2f+r), 190, -200);
            float max = round ? (float) Math.toRadians(200) * r : w * .9f;
            caption = TextUtils.ellipsize(message, text, max, TextUtils.TruncateAt.END).toString();
            offset = (max - text.measureText(caption)) / 2;
        }

        @Override protected void onDraw(Canvas canvas) {
            long elapsed = SystemClock.uptimeMillis() - started;
            drawFrame(canvas, elapsed);
            if (elapsed >= duration || !isShown()) return;
            if (reduced || systemReduced) {
                long untilSwap = duration - 500L - elapsed;
                if (untilSwap > 0) postInvalidateDelayed(untilSwap);
            } else if (Build.VERSION.SDK_INT >= 16) postInvalidateOnAnimation();
            else postInvalidateDelayed(16);
        }

        private static float spring(long ms, int stiffness) {
            double t = Math.max(0, ms) * Math.sqrt(stiffness) / 1000;
            return (float) (1 - (1 + t) * Math.exp(-t));
        }

        void drawFrame(Canvas c, long elapsed) {
            boolean still = reduced || systemReduced;
            int progressMs = Math.max(0, duration - 500);
            float progress = progressMs == 0 ? 1 : Ui.clamp(elapsed / (float) progressMs);
            float swap = still ? (elapsed >= progressMs ? 1 : 0) : spring(elapsed - progressMs, 500);
            float side = Math.min(getWidth(), getHeight());
            float density = getResources().getDisplayMetrics().density;
            float radius = side * .324f;
            int save = c.save();
            c.translate(getWidth()/2f, getHeight()/2f - .019f * side);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor((int) blend.evaluate(swap, fill, ink));
            c.drawCircle(0, 0, Math.max(0, radius - 10 * density * (1 - swap)), paint);
            if (!still && swap < .999f) {
                float width = 5 * density * (1 - swap);
                float r = radius - width / 2;
                float gap = (float) Math.toDegrees(2 * Math.asin(Math.min(1, width * 2 / (3 * r))));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(width);
                paint.setColor(track);
                paint.setAlpha(Math.round(255 * (1 - swap)));
                Ui.arc(c, paint, 0, 0, r, -90 + progress*360, (1-progress)*360, gap);
                paint.setColor(active);
                paint.setAlpha(Math.round(255 * (1 - swap)));
                Ui.arc(c, paint, 0, 0, r, -90, progress*360, progress == 1 ? 0 : gap);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor((int) blend.evaluate(swap, ink, fill));
            icon.draw(c, paint, still ? 800 : elapsed - 67, Math.min(52 * density, radius * 1.5f));
            c.restoreToCount(save);
            text.setAlpha(still ? 255 : Math.round(255 * spring(elapsed - 150, 1400)));
            if (round) c.drawTextOnPath(caption, arc, offset, 0, text);
            else c.drawText(caption, getWidth() * .05f + offset,
                    getHeight() - text.descent() - Ui.dp(getContext(), 6), text);
        }
    }
}
