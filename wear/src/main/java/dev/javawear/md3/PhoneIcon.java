// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Cubic contours and keyframes adapted from wear_m3c_open_on_phone_animation.xml.
package dev.javawear.md3;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.animation.Interpolator;

final class PhoneIcon {
    private final Path phone = new Path(), shape = new Path();
    private final float[] coords = new float[6];
    private final Interpolator slide = Compat.curve(.167f, .167f, .3f, 1);
    private final Interpolator settle = Compat.curve(.5f, 0, .35f, 1);
    private final Interpolator expand = Compat.curve(.167f, .167f, .833f, 1);

    PhoneIcon() {
        phone.moveTo(-7.44f, 23.29f);
        phone.cubicTo(-8.45f, 23.29f, -9.32f, 22.93f, -10.04f, 22.21f);
        phone.cubicTo(-10.76f, 21.49f, -11.13f, 20.62f, -11.13f, 19.61f);
        phone.cubicTo(-11.13f, 19.61f, -11.13f, 8.18f, -11.13f, 8.18f);
        phone.cubicTo(-11.13f, 7.71f, -10.96f, 7.31f, -10.64f, 6.99f);
        phone.cubicTo(-10.31f, 6.66f, -9.91f, 6.5f, -9.45f, 6.5f);
        phone.cubicTo(-8.98f, 6.5f, -8.6f, 6.66f, -8.31f, 6.99f);
        phone.cubicTo(-7.98f, 7.31f, -7.82f, 7.71f, -7.82f, 8.18f);
        phone.cubicTo(-7.82f, 8.18f, -7.82f, 14.46f, -7.82f, 14.46f);
        phone.cubicTo(-7.82f, 14.46f, 14.82f, 14.46f, 14.82f, 14.46f);
        phone.cubicTo(14.82f, 14.46f, 14.82f, -14.46f, 14.82f, -14.46f);
        phone.cubicTo(14.82f, -14.46f, -7.82f, -14.46f, -7.82f, -14.46f);
        phone.cubicTo(-7.82f, -14.46f, -7.82f, -8.18f, -7.82f, -8.18f);
        phone.cubicTo(-7.82f, -7.71f, -7.98f, -7.31f, -8.31f, -6.99f);
        phone.cubicTo(-8.6f, -6.66f, -8.98f, -6.5f, -9.45f, -6.5f);
        phone.cubicTo(-9.91f, -6.5f, -10.31f, -6.66f, -10.64f, -6.99f);
        phone.cubicTo(-10.96f, -7.31f, -11.13f, -7.71f, -11.13f, -8.18f);
        phone.cubicTo(-11.13f, -8.18f, -11.13f, -19.61f, -11.13f, -19.61f);
        phone.cubicTo(-11.13f, -20.62f, -10.76f, -21.49f, -10.04f, -22.21f);
        phone.cubicTo(-9.32f, -22.93f, -8.45f, -23.29f, -7.44f, -23.29f);
        phone.cubicTo(-7.44f, -23.29f, 14.44f, -23.29f, 14.44f, -23.29f);
        phone.cubicTo(15.45f, -23.29f, 16.32f, -22.93f, 17.04f, -22.21f);
        phone.cubicTo(17.76f, -21.49f, 18.12f, -20.62f, 18.12f, -19.61f);
        phone.cubicTo(18.12f, -19.61f, 18.12f, 19.61f, 18.12f, 19.61f);
        phone.cubicTo(18.12f, 20.62f, 17.76f, 21.49f, 17.04f, 22.21f);
        phone.cubicTo(16.32f, 22.93f, 15.45f, 23.29f, 14.44f, 23.29f);
        phone.cubicTo(14.44f, 23.29f, -7.44f, 23.29f, -7.44f, 23.29f);
        phone.close();
        phone.moveTo(-7.82f, 17.77f);
        phone.cubicTo(-7.82f, 17.77f, -7.82f, 19.61f, -7.82f, 19.61f);
        phone.cubicTo(-7.82f, 19.72f, -7.78f, 19.81f, -7.71f, 19.88f);
        phone.cubicTo(-7.64f, 19.95f, -7.55f, 19.99f, -7.44f, 19.99f);
        phone.cubicTo(-7.44f, 19.99f, 14.44f, 19.99f, 14.44f, 19.99f);
        phone.cubicTo(14.55f, 19.99f, 14.64f, 19.95f, 14.71f, 19.88f);
        phone.cubicTo(14.78f, 19.81f, 14.82f, 19.72f, 14.82f, 19.61f);
        phone.cubicTo(14.82f, 19.61f, 14.82f, 17.77f, 14.82f, 17.77f);
        phone.cubicTo(14.82f, 17.77f, -7.82f, 17.77f, -7.82f, 17.77f);
        phone.close();
        phone.moveTo(-7.82f, -17.77f);
        phone.cubicTo(-7.82f, -17.77f, 14.82f, -17.77f, 14.82f, -17.77f);
        phone.cubicTo(14.82f, -17.77f, 14.82f, -19.61f, 14.82f, -19.61f);
        phone.cubicTo(14.82f, -19.72f, 14.78f, -19.81f, 14.71f, -19.88f);
        phone.cubicTo(14.64f, -19.95f, 14.55f, -19.99f, 14.44f, -19.99f);
        phone.cubicTo(14.44f, -19.99f, -7.44f, -19.99f, -7.44f, -19.99f);
        phone.cubicTo(-7.55f, -19.99f, -7.64f, -19.95f, -7.71f, -19.88f);
        phone.cubicTo(-7.78f, -19.81f, -7.82f, -19.72f, -7.82f, -19.61f);
        phone.cubicTo(-7.82f, -19.61f, -7.82f, -17.77f, -7.82f, -17.77f);
        phone.close();
    }

    private static final float[] arrowStart = {
        -28.25f, -50.87f,
        -32.44f, -45.82f, -32.25f, -34.12f, -24.87f, -27.12f,
        -14.62f, -17.39f, -17.69f, -20.94f, -11.87f, -15.25f,
        -5.87f, -9.37f, -5.19f, -2.07f, -11.87f, 4.5f,
        -19.5f, 12f, -20.19f, 12.69f, -25.94f, 18.44f,
        -31.69f, 24.19f, -31.37f, 37f, -26.37f, 42f,
        -21.37f, 47f, -9.56f, 49.44f, -1.75f, 41.25f,
        6f, 33.13f, 23.88f, 13.5f, 29.88f, 7.5f,
        37.5f, -0.13f, 38f, -10.75f, 30.13f, -19.12f,
        22.38f, -27.37f, 11.21f, -37.59f, -1.25f, -49.62f,
        -12.37f, -60.37f, -23.37f, -56.75f, -28.25f, -50.87f,
    };

    private static final float[] arrowEnd = {
        -48.62f, -71.62f,
        -53.69f, -65.57f, -52.25f, -55.12f, -44.87f, -48.12f,
        -34.62f, -38.39f, -17.69f, -20.94f, -11.87f, -15.25f,
        -5.87f, -9.37f, -5.19f, -2.07f, -11.87f, 4.5f,
        -19.5f, 12f, -41.69f, 33.69f, -47.44f, 39.44f,
        -53.19f, 45.19f, -52.87f, 58f, -47.87f, 63f,
        -42.87f, 68f, -31.06f, 70.44f, -23.25f, 62.25f,
        -15.5f, 54.13f, 23.88f, 13.5f, 29.88f, 7.5f,
        37.5f, -0.13f, 38f, -10.75f, 30.13f, -19.12f,
        22.38f, -27.37f, -8.79f, -58.59f, -21.25f, -70.62f,
        -32.37f, -81.37f, -43.5f, -77.75f, -48.62f, -71.62f,
    };

    private static final float[] dotStart = {
        -169.03f, -4.95f,
        -169.03f, 3.12f, -175.58f, 9.67f, -183.65f, 9.67f,
        -183.65f, 9.67f, -188.85f, 9.67f, -188.85f, 9.67f,
        -196.93f, 9.67f, -203.48f, 3.12f, -203.48f, -4.95f,
        -203.48f, -13.03f, -196.93f, -19.58f, -188.85f, -19.58f,
        -188.85f, -19.58f, -183.65f, -19.58f, -183.65f, -19.58f,
        -175.58f, -19.58f, -169.03f, -13.03f, -169.03f, -4.95f,
    };

    private static final float[] dotEnd = {
        35.97f, -4.95f,
        35.97f, 3.12f, 29.42f, 9.67f, 21.35f, 9.67f,
        21.35f, 9.67f, -188.85f, 9.67f, -188.85f, 9.67f,
        -196.93f, 9.67f, -203.48f, 3.12f, -203.48f, -4.95f,
        -203.48f, -13.03f, -196.93f, -19.58f, -188.85f, -19.58f,
        -188.85f, -19.58f, 21.35f, -19.58f, 21.35f, -19.58f,
        29.42f, -19.58f, 35.97f, -13.03f, 35.97f, -4.95f,
    };

    // Caller centers a 520-unit viewport. The arrow and dot move independently.
    void draw(Canvas canvas, Paint paint, long ms, float size) {
        int save = canvas.save();
        canvas.scale(size / 520, size / 520);
        canvas.translate(-260, -260);
        canvas.save();
        canvas.translate(222.622f, 258.963f);
        canvas.scale(10.34511f, 10.34511f);
        canvas.drawPath(phone, paint);
        canvas.restore();
        if (ms >= 67) {
            float enter = slide.getInterpolation(Ui.clamp((ms - 67) / 267f));
            float back = settle.getInterpolation(Ui.clamp((ms - 333) / 400f));
            if (ms >= 117) {
                morph(canvas, paint, 55.8f + 212.987f * enter - 16.787f * back,
                        arrowStart, arrowEnd, expand.getInterpolation(Ui.clamp((ms - 117) / 117f)));
            }
            morph(canvas, paint, 233.537f + 31.428f * enter - 16.788f * back,
                    dotStart, dotEnd, slide.getInterpolation(Ui.clamp((ms - 67) / 283f)));
        }
        canvas.restoreToCount(save);
    }

    private void morph(Canvas canvas, Paint paint, float x, float[] start, float[] end, float f) {
        shape.rewind();
        shape.moveTo(start[0] + f * (end[0] - start[0]), start[1] + f * (end[1] - start[1]));
        for (int i = 2; i < start.length; i += 6) {
            for (int j = 0; j < 6; j++) coords[j] = start[i+j] + f * (end[i+j] - start[i+j]);
            shape.cubicTo(coords[0], coords[1], coords[2], coords[3], coords[4], coords[5]);
        }
        shape.close();
        canvas.save();
        canvas.translate(x, 261.66f);
        canvas.scale(1.0492f, 1.0492f);
        canvas.drawPath(shape, paint);
        canvas.restore();
    }
}
