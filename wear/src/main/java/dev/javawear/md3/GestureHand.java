// Copyright 2026 The Android Open Source Project, Apache-2.0.
// Adapted from OneHandedGestureIndicatorCommon.kt. Coordinates are in a 36-unit viewport.
package dev.javawear.md3;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.animation.Interpolator;

final class GestureHand {
    private static final Interpolator FIRST = Compat.curve(.75f, 0, .8f, 1);
    private static final Interpolator RELEASE = Compat.curve(.31f, 0, .833f, 1);
    private static final Interpolator SECOND = Compat.curve(.167f, .167f, .8f, 1);
    private static final Interpolator REST = Compat.curve(.31f, 0, .25f, 1);
    private static final Interpolator TURN = Compat.curve(.4f, 0, .2f, 1);
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float[] points = new float[6];

    GestureHand() {
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(2);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
    }

    void draw(Canvas canvas, boolean dismiss, int ms, int color) {
        pen.setColor(color);
        if (dismiss) {
            float f = ms < 300 ? TURN.getInterpolation(Ui.clamp(ms / 300f))
                    : 1 - TURN.getInterpolation(Ui.clamp((ms - 300) / 300f));
            canvas.translate(-18, -18 - 2.2f * f);
            for (int i = 0; i < WRIST.length; i++) {
                if (i == 3) pen.setAlpha(Math.round(255 * Ui.clamp((.4f - f) * 10)));
                stroke(canvas, WRIST[i][0], WRIST[i][1], f);
                pen.setColor(color);
            }
        } else {
            float f;
            if (ms < 131) f = FIRST.getInterpolation(Ui.clamp(ms / 131f));
            else if (ms < 300) f = 1 + RELEASE.getInterpolation((ms - 131) / 169f);
            else if (ms < 433) f = 2 - SECOND.getInterpolation((ms - 300) / 133f);
            else f = 1 - REST.getInterpolation(Ui.clamp((ms - 433) / 184f));
            int start = f > 1 ? 1 : 0;
            for (float[][] part : PINCH) stroke(canvas, part[start], part[start + 1], f - start);
        }
    }

    private void stroke(Canvas canvas, float[] a, float[] b, float f) {
        path.rewind();
        path.moveTo(a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f);
        for (int i = 2; i < a.length; i += 6) {
            for (int j = 0; j < 6; j++) points[j] = a[i+j] + f * (b[i+j] - a[i+j]);
            path.cubicTo(points[0], points[1], points[2], points[3], points[4], points[5]);
        }
        canvas.drawPath(path, pen);
    }

    // Each contour starts at (x, y), followed by cubic control points and endpoints.
    private static final float[][][] PINCH = {
        { // handBodyPath
            { -2.00f, -4.58f,
              0.96f, -8.38f, 5.49f, -10.17f, 7.00f, -10.45f,
              8.82f, -10.87f, 10.72f, -11.07f, 12.47f, -10.91f,
              13.41f, -10.82f, 14.65f, -10.74f, 15.15f, -9.86f,
              15.66f, -8.98f, 15.67f, -8.28f, 14.92f, -7.60f,
              14.47f, -7.29f, 13.54f, -7.06f, 13.04f, -7.07f,
              11.04f, -7.14f, 7.57f, -6.65f, 5.04f, -4.83f,
              3.65f, -3.84f, 2.02f, -2.15f, 1.74f, -0.40f,
              1.32f, 2.16f, 2.28f, 3.98f, 3.66f, 4.57f,
              5.90f, 5.53f, 10.10f, 2.87f, 12.29f, 3.93f,
              12.64f, 4.10f, 13.11f, 4.57f, 13.23f, 4.99f,
              13.84f, 7.21f, 11.15f, 7.50f, 9.93f, 7.89f,
              8.53f, 8.35f, 6.65f, 9.67f, 4.17f, 10.85f,
              2.19f, 11.78f, -0.20f, 12.60f, -2.69f, 12.71f,
              -4.31f, 12.77f, -5.97f, 12.54f, -7.58f, 11.84f,
            },
            { -1.60f, -4.28f,
              2.27f, -7.65f, 6.02f, -7.65f, 8.38f, -7.17f,
              10.37f, -6.76f, 12.38f, -5.24f, 13.43f, -3.84f,
              14.00f, -3.08f, 14.66f, -1.93f, 14.47f, -0.99f,
              14.32f, -0.24f, 13.69f, 0.32f, 12.62f, 0.20f,
              11.98f, 0.13f, 11.13f, -0.51f, 10.63f, -0.92f,
              8.84f, -2.40f, 7.97f, -3.25f, 4.87f, -2.40f,
              3.22f, -1.96f, 2.15f, -0.88f, 1.54f, 0.00f,
              0.32f, 1.75f, 0.74f, 3.45f, 1.91f, 4.27f,
              5.12f, 6.50f, 8.68f, 1.57f, 11.11f, 1.40f,
              11.50f, 1.37f, 12.14f, 1.54f, 12.45f, 1.85f,
              14.09f, 3.46f, 11.90f, 5.06f, 11.04f, 6.01f,
              10.05f, 7.10f, 6.65f, 9.67f, 4.17f, 10.85f,
              2.19f, 11.78f, 0.22f, 12.39f, -2.27f, 12.50f,
              -3.89f, 12.56f, -5.82f, 12.38f, -7.37f, 11.49f,
            },
            { -1.91f, -4.51f,
              1.26f, -8.21f, 5.61f, -9.59f, 7.31f, -9.70f,
              9.17f, -9.93f, 11.10f, -9.74f, 12.68f, -9.29f,
              13.54f, -9.05f, 14.65f, -8.73f, 15.00f, -7.84f,
              15.36f, -6.99f, 15.21f, -6.32f, 14.40f, -5.82f,
              13.90f, -5.59f, 12.99f, -5.56f, 12.49f, -5.67f,
              10.54f, -6.06f, 7.66f, -5.87f, 5.00f, -4.28f,
              3.55f, -3.41f, 2.05f, -1.86f, 1.69f, -0.31f,
              1.09f, 2.07f, 1.93f, 3.86f, 3.26f, 4.50f,
              5.72f, 5.75f, 9.77f, 2.57f, 12.02f, 3.35f,
              12.38f, 3.48f, 12.89f, 3.88f, 13.05f, 4.27f,
              13.90f, 6.35f, 11.32f, 6.94f, 10.18f, 7.46f,
              8.88f, 8.06f, 6.65f, 9.67f, 4.17f, 10.85f,
              2.19f, 11.78f, -0.11f, 12.55f, -2.59f, 12.66f,
              -4.22f, 12.73f, -5.94f, 12.50f, -7.53f, 11.76f,
            },
        },
        { // knucklePath
            { -5.12f, -7.51f,
              -2.05f, -10.56f, 3.77f, -15.11f, 9.72f, -11.20f,
            },
            { -4.47f, -7.01f,
              0.67f, -11.75f, 7.62f, -12.90f, 9.52f, -7.15f,
            },
            { -4.97f, -7.40f,
              -1.43f, -10.83f, 4.65f, -14.60f, 9.68f, -10.28f,
            },
        },
        { // lowerWristPath
            { 0.99f, -12.01f,
              -1.14f, -12.35f, -3.70f, -13.14f, -7.61f, -10.01f,
              -8.75f, -9.10f, -10.69f, -7.01f, -12.01f, -3.14f,
              -13.33f, 0.73f, -13.74f, 2.77f, -15.15f, 4.67f,
            },
            { 1.89f, -10.86f,
              0.32f, -12.00f, -3.00f, -12.44f, -6.91f, -9.31f,
              -8.05f, -8.40f, -10.36f, -6.29f, -11.68f, -2.42f,
              -13.00f, 1.45f, -13.41f, 2.79f, -14.82f, 4.69f,
            },
            { 1.19f, -11.74f,
              -0.80f, -12.27f, -3.54f, -12.98f, -7.45f, -9.85f,
              -8.59f, -8.93f, -10.61f, -6.85f, -11.93f, -2.98f,
              -13.25f, 0.89f, -13.67f, 2.77f, -15.07f, 4.68f,
            },
        },
    };
    private static final float[][][] WRIST = {
        { // handBodyPath
            { 2.67f, 23.00f,
              3.41f, 24.74f, 4.68f, 26.11f, 6.17f, 27.17f,
              8.69f, 28.98f, 11.83f, 29.89f, 14.00f, 30.18f,
              15.87f, 30.43f, 17.98f, 30.89f, 19.80f, 31.12f,
              22.06f, 31.41f, 23.87f, 31.35f, 24.20f, 30.11f,
              24.68f, 28.33f, 21.60f, 27.14f, 20.60f, 26.95f,
              19.60f, 26.77f, 16.37f, 26.26f, 15.80f, 25.93f,
              14.50f, 25.19f, 15.20f, 23.71f, 16.40f, 23.78f,
              17.60f, 23.85f, 33.20f, 24.72f, 33.20f, 24.72f,
              35.00f, 24.72f, 35.00f, 24.72f, 35.00f, 23.54f,
              35.00f, 21.63f, 32.80f, 20.75f, 31.40f, 20.55f,
              26.60f, 19.96f, 20.00f, 19.36f, 17.60f, 19.95f,
            },
            { 8.35f, 26.51f,
              9.42f, 27.37f, 10.62f, 27.93f, 11.86f, 28.29f,
              13.76f, 28.84f, 15.74f, 28.90f, 17.43f, 28.78f,
              19.55f, 28.64f, 22.15f, 28.22f, 23.30f, 28.27f,
              24.30f, 28.31f, 26.36f, 27.90f, 26.38f, 26.31f,
              26.38f, 26.01f, 26.12f, 25.59f, 25.89f, 25.39f,
              24.47f, 24.15f, 19.84f, 24.87f, 18.36f, 23.69f,
              16.11f, 22.11f, 17.02f, 19.79f, 17.88f, 18.23f,
              19.30f, 15.66f, 24.61f, 15.38f, 29.61f, 17.18f,
              31.80f, 17.97f, 33.37f, 17.51f, 34.06f, 16.64f,
              34.93f, 15.53f, 34.34f, 13.75f, 31.70f, 13.09f,
              25.40f, 11.53f, 22.29f, 10.25f, 17.40f, 9.93f,
            },
        },
        { // upperWristPath
            { 2.67f, 12.00f,
              3.61f, 12.00f, 5.95f, 10.76f, 7.00f, 10.13f,
              9.84f, 8.55f, 13.41f, 8.00f, 16.40f, 8.00f,
            },
            { 2.49f, 18.84f,
              5.58f, 18.09f, 7.32f, 11.78f, 12.62f, 10.24f,
              14.57f, 9.68f, 15.75f, 9.70f, 17.00f, 9.90f,
            },
        },
        { // indexFingerPath
            { 16.40f, 8.00f,
              20.60f, 8.00f, 30.80f, 7.80f, 30.80f, 10.99f,
              30.80f, 12.03f, 29.24f, 12.16f, 26.60f, 12.04f,
            },
            { 15.98f, 9.81f,
              17.18f, 9.86f, 17.49f, 9.90f, 18.21f, 9.96f,
              19.08f, 10.03f, 19.62f, 10.11f, 20.35f, 10.26f,
            },
        },
        { // middleFingerPath
            { 17.60f, 11.59f,
              19.50f, 11.50f, 23.18f, 11.87f, 26.60f, 12.04f,
              29.20f, 12.09f, 33.80f, 12.19f, 33.80f, 14.58f,
              33.80f, 15.45f, 33.18f, 16.41f, 31.40f, 16.50f,
            },
            { 17.47f, 9.96f,
              17.80f, 10.00f, 18.20f, 10.05f, 18.80f, 10.15f,
              19.40f, 10.25f, 19.80f, 10.35f, 19.80f, 11.20f,
              19.60f, 12.00f, 19.20f, 12.20f, 18.80f, 12.40f,
            },
        },
        { // ringFingerPath
            { 18.20f, 15.77f,
              19.50f, 15.50f, 27.20f, 15.95f, 31.40f, 16.50f,
              35.00f, 16.96f, 36.20f, 21.15f, 31.40f, 20.55f,
            },
            { 17.40f, 9.95f,
              20.57f, 10.27f, 24.98f, 11.21f, 29.05f, 12.38f,
              31.77f, 13.18f, 33.19f, 13.38f, 34.06f, 14.51f,
            },
        },
    };
}
