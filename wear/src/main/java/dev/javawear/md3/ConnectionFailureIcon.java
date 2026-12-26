// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from wear_m3c_failure_animation.xml. Coordinates use a centered 520-unit viewport.
package dev.javawear.md3;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.animation.Interpolator;

final class ConnectionFailureIcon {
    private final Path phone = new Path();
    private final Interpolator easing = Compat.curve(.2f, 0, 0, 1);

    ConnectionFailureIcon() {
        phone.moveTo(-14.49f, 17.77f);
        phone.cubicTo(-14.49f, 17.77f, -14.49f, 19.61f, -14.49f, 19.61f);
        phone.cubicTo(-14.49f, 19.72f, -14.45f, 19.81f, -14.38f, 19.88f);
        phone.cubicTo(-14.31f, 19.95f, -14.22f, 19.99f, -14.11f, 19.99f);
        phone.cubicTo(-14.11f, 19.99f, 7.78f, 19.99f, 7.78f, 19.99f);
        phone.cubicTo(7.88f, 19.99f, 7.97f, 19.95f, 8.05f, 19.88f);
        phone.cubicTo(8.12f, 19.81f, 8.15f, 19.72f, 8.15f, 19.61f);
        phone.cubicTo(8.15f, 19.61f, 8.15f, 17.77f, 8.15f, 17.77f);
        phone.cubicTo(8.15f, 17.77f, -14.49f, 17.77f, -14.49f, 17.77f);
        phone.moveTo(-14.49f, -17.77f);
        phone.cubicTo(-14.49f, -17.77f, 8.15f, -17.77f, 8.15f, -17.77f);
        phone.cubicTo(8.15f, -17.77f, 8.15f, -19.61f, 8.15f, -19.61f);
        phone.cubicTo(8.15f, -19.72f, 8.12f, -19.81f, 8.05f, -19.88f);
        phone.cubicTo(7.97f, -19.95f, 7.88f, -19.99f, 7.78f, -19.99f);
        phone.cubicTo(7.78f, -19.99f, -14.11f, -19.99f, -14.11f, -19.99f);
        phone.cubicTo(-14.22f, -19.99f, -14.31f, -19.95f, -14.38f, -19.88f);
        phone.cubicTo(-14.45f, -19.81f, -14.49f, -19.72f, -14.49f, -19.61f);
        phone.cubicTo(-14.49f, -19.61f, -14.49f, -17.77f, -14.49f, -17.77f);
        phone.moveTo(-14.11f, 23.29f);
        phone.cubicTo(-15.12f, 23.29f, -15.99f, 22.93f, -16.71f, 22.21f);
        phone.cubicTo(-17.43f, 21.49f, -17.79f, 20.62f, -17.79f, 19.61f);
        phone.cubicTo(-17.79f, 19.61f, -17.79f, -19.61f, -17.79f, -19.61f);
        phone.cubicTo(-17.79f, -20.62f, -17.43f, -21.49f, -16.71f, -22.21f);
        phone.cubicTo(-15.99f, -22.93f, -15.12f, -23.29f, -14.11f, -23.29f);
        phone.cubicTo(-14.11f, -23.29f, 7.78f, -23.29f, 7.78f, -23.29f);
        phone.cubicTo(8.79f, -23.29f, 9.65f, -22.93f, 10.38f, -22.21f);
        phone.cubicTo(11.1f, -21.49f, 11.46f, -20.62f, 11.46f, -19.61f);
        phone.cubicTo(11.46f, -19.61f, 11.46f, -13.32f, 11.46f, -13.32f);
        phone.cubicTo(11.46f, -12.86f, 11.3f, -12.46f, 10.97f, -12.13f);
        phone.cubicTo(10.65f, -11.81f, 10.25f, -11.65f, 9.78f, -11.65f);
        phone.cubicTo(9.31f, -11.65f, 8.91f, -11.81f, 8.59f, -12.13f);
        phone.cubicTo(8.3f, -12.46f, 8.15f, -12.86f, 8.15f, -13.32f);
        phone.cubicTo(8.15f, -13.32f, 8.15f, -14.46f, 8.15f, -14.46f);
        phone.cubicTo(8.15f, -14.46f, -14.49f, -14.46f, -14.49f, -14.46f);
        phone.cubicTo(-14.49f, -14.46f, -14.49f, 14.46f, -14.49f, 14.46f);
        phone.cubicTo(-14.49f, 14.46f, 8.15f, 14.46f, 8.15f, 14.46f);
        phone.cubicTo(8.15f, 14.46f, 8.15f, 13.33f, 8.15f, 13.33f);
        phone.cubicTo(8.15f, 12.86f, 8.3f, 12.46f, 8.59f, 12.13f);
        phone.cubicTo(8.91f, 11.81f, 9.31f, 11.65f, 9.78f, 11.65f);
        phone.cubicTo(10.25f, 11.65f, 10.65f, 11.81f, 10.97f, 12.13f);
        phone.cubicTo(11.3f, 12.46f, 11.46f, 12.86f, 11.46f, 13.33f);
        phone.cubicTo(11.46f, 13.33f, 11.46f, 19.61f, 11.46f, 19.61f);
        phone.cubicTo(11.46f, 20.62f, 11.1f, 21.49f, 10.38f, 22.21f);
        phone.cubicTo(9.65f, 22.93f, 8.79f, 23.29f, 7.78f, 23.29f);
        phone.cubicTo(7.78f, 23.29f, -14.11f, 23.29f, -14.11f, 23.29f);
    }

    void draw(Canvas canvas, Paint paint, float density, float millis) {
        int saved = canvas.save();
        canvas.scale(density / 10, density / 10);
        canvas.save();
        canvas.translate(4, 0);
        canvas.scale(10.57f, 10.57f);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawPath(phone, paint);
        canvas.restore();
        canvas.translate(-10, 2);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(35);
        float first = easing.getInterpolation(Ui.clamp(millis / 267));
        if (first > 0) canvas.drawLine(56, -64.5f, 56 + 123.5f * first, -64.5f + 123.5f * first, paint);
        paint.setStrokeWidth(34);
        float second = easing.getInterpolation(Ui.clamp((millis - 100) / 267));
        if (second > 0) canvas.drawLine(55.5f, 59.5f, 55.5f + 124.5f * second, 59.5f - 124 * second, paint);
        canvas.restoreToCount(saved);
    }
}
