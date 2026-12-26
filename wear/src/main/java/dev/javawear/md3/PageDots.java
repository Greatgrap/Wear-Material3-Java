// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 PageIndicator.kt.
package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

final class PageDots {
    private final View owner;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int dot, pitch, inset;
    private final boolean round;
    int selectedColor, unselectedColor, background;

    PageDots(View owner) {
        this.owner = owner;
        Context c = owner.getContext();
        dot = Ui.dp(c, 6);
        pitch = dot + Ui.dp(c, 4);
        inset = Ui.dp(c, 8);
        paint.setStrokeCap(Paint.Cap.ROUND);
        round = Compat.round(owner.getResources());
        selectedColor = WearTheme.color(c, R.color.wear_on_background);
        unselectedColor = (selectedColor & 0xffffff) | 0x4d000000;
        background = (WearTheme.color(c, R.color.wear_background) & 0xffffff) | 0xd9000000;
    }

    int innerInset() { return inset + dot; }

    void draw(Canvas canvas, boolean vertical, int count, float position) {
        if (count < 2) return;
        int shown = Math.min(6, count);
        float start = Math.max(0, Math.min(count - shown, position - 2.5f));
        float cx = owner.getWidth() / 2f, cy = owner.getHeight() / 2f;
        int save = canvas.save();
        canvas.translate(cx, cy);
        if (Compat.rtl(owner)) canvas.scale(-1, 1);
        if (vertical) {
            canvas.rotate(-90);
            canvas.scale(-1, 1);
        }
        float radius = Math.max(1, (vertical ? cx : cy) - inset);
        float half = (shown - 1) * pitch * .5f;
        paint.setColor(background);
        bar(canvas, radius, -half, half, dot * 2);
        int selected = Math.min(count - 2, (int) position);
        float offset = position - selected;
        paint.setColor(selectedColor);
        float base = (selected - start) * pitch - half;
        bar(canvas, radius, base + pitch * Math.max(0, 2 * offset - 1),
                base + pitch * Math.min(1, 2 * offset), dot);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(unselectedColor);
        for (int i = (int) start; i <= Math.min(count - 1, Math.ceil(start + shown - 1)); i++) {
            float slot = i - start;
            float dx = (slot - (shown - 1) * .5f) * pitch;
            float shrink = i == selected ? Ui.clamp((.9f - offset) / .3f)
                    : i == selected + 1 ? Ui.clamp((offset - .1f) / .3f) : 0;
            dx += (i == selected ? -1 : 1) * shrink * pitch / 3;
            float x = dx, y = radius;
            if (round) {
                x = radius * (float) Math.sin(dx / radius);
                y = radius * (float) Math.cos(dx / radius);
            }
            float size = 1;
            if (start > 0) size = Math.min(size, Ui.clamp((slot + 1) * .66f));
            if (start < count - shown) size = Math.min(size, Ui.clamp((shown - slot) * .66f));
            size *= 1 - shrink;
            paint.setAlpha(Math.round((unselectedColor >>> 24) * Ui.clamp(2 * size)));
            canvas.drawCircle(x, y, dot * .5f * size, paint);
        }
        canvas.restoreToCount(save);
    }

    private void bar(Canvas c, float radius, float left, float right, float width) {
        paint.setStrokeWidth(width);
        paint.setStyle(Paint.Style.STROKE);
        if (right <= left) right = left + .1f;
        if (round) {
            float degrees = (float) Math.toDegrees(1 / radius);
            c.drawArc(Compat.rect(-radius, -radius, radius, radius), 90 - right * degrees,
                    (right - left) * degrees, false, paint);
        } else c.drawLine(left, radius, right, radius, paint);
    }
}
