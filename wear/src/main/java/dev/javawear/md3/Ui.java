package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.widget.TextView;

final class Ui {
    static int dp(Context c, float value) {
        return Math.round(c.getResources().getDisplayMetrics().density * value);
    }

    static TextView text(Context c, int size, int color) {
        TextView t = new TextView(c);
        t.setTextSize(size);
        t.setTextColor(WearTheme.color(c, color));
        WearTheme.Font.LABEL.apply(t);
        t.setIncludeFontPadding(false);
        if (android.os.Build.VERSION.SDK_INT >= 21) t.setLetterSpacing(.4f / size);
        return t;
    }

    // Adapted from Wear Compose 1.8.0-beta01 ProgressIndicator.drawIndicatorSegment.
    // Copyright 2024 The Android Open Source Project, Apache-2.0.
    static void arc(Canvas c, Paint paint, float cx, float cy, float radius,
                    float start, float sweep, float gap) {
        if (sweep <= 0) return;
        if (sweep > gap) {
            c.drawArc(Compat.rect(cx-radius, cy-radius, cx+radius, cy+radius),
                    start + gap / 2, sweep - gap, false, paint);
        } else {
            double angle = Math.toRadians(start + sweep / 2);
            int alpha = paint.getAlpha();
            float size = sweep / gap;
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(Math.round(alpha * size));
            c.drawCircle(cx + radius * (float) Math.cos(angle), cy + radius * (float) Math.sin(angle),
                    paint.getStrokeWidth() * size / 2, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setAlpha(alpha);
        }
    }

    static float clamp(float n) { return Math.max(0, Math.min(1, n)); }
}
