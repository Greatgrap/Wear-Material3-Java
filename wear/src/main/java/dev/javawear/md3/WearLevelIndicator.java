// Copyright 2024 The Android Open Source Project, Apache-2.0.
// LevelIndicator and IndicatorImpl adapted for a full-screen overlay.
package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** Non-interactive level overlay. Place over a full-screen stepper or another range control. */
public final class WearLevelIndicator extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final IndicatorMotion motion = new IndicatorMotion(this);
    private final float density;
    private float level;
    private boolean reversed;

    public WearLevelIndicator(Context c) { this(c, null); }
    public WearLevelIndicator(Context c, AttributeSet attrs) {
        super(c, attrs);
        density = getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6 * density);
        paint.setStrokeCap(Paint.Cap.ROUND);
        if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setLevel(float fraction) {
        if (Float.isNaN(fraction)) throw new IllegalArgumentException("Invalid fraction");
        level = Ui.clamp(fraction);
        invalidate();
    }

    public float getLevel() { return level; }
    public void setReverseDirection(boolean value) { reversed = value; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        motion.move(0, level, true);
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float usable = Math.min(cx, cy) - 2 * density;
        float radius = usable - 3 * density;
        if (radius <= 0) return;
        float gap = (float) Math.toDegrees(2 * Math.asin(Math.min(1, 4.5f * density / usable)));
        float sweep = gap + (float) Math.toDegrees(2 * Math.asin(Math.sin(Math.toRadians(36)) * radius / usable));
        float unfilled = sweep * (1 - motion.size);
        int save = c.save();
        c.scale(Compat.rtl(this) ? 1 : -1, reversed ? -1 : 1, cx, cy);
        int surface = WearTheme.color(getContext(), R.color.wear_on_surface) & 0xffffff;
        paint.setColor(isEnabled() ? WearTheme.color(getContext(), R.color.wear_surface_container)
                : surface | 0x1f000000);
        Ui.arc(c, paint, cx, cy, radius, -sweep / 2, unfilled, gap);
        paint.setColor(isEnabled() ? WearTheme.color(getContext(), R.color.wear_secondary_dim)
                : surface | 0x61000000);
        Ui.arc(c, paint, cx, cy, radius, unfilled - sweep / 2, sweep * motion.size, gap);
        c.restoreToCount(save);
    }

    @Override protected void onDetachedFromWindow() {
        motion.reset();
        super.onDetachedFromWindow();
    }
}
