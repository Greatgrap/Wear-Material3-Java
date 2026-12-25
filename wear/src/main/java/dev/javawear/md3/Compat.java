package dev.javawear.md3;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.View;
import android.view.animation.Interpolator;
import android.widget.ListView;

/** Android 4.x fallbacks. All drawing and layout calls run on the UI thread. */
@SuppressWarnings("deprecation")
final class Compat {
    private Compat() {}

    private static final RectF bounds = new RectF();
    static RectF rect(float l, float t, float r, float b) {
        bounds.set(l, t, r, b);
        return bounds;
    }

    static int tick() {
        return Build.VERSION.SDK_INT >= 21 ? android.view.HapticFeedbackConstants.CLOCK_TICK
                : android.view.HapticFeedbackConstants.VIRTUAL_KEY;
    }

    static boolean round(Resources res) {
        return Build.VERSION.SDK_INT >= 23 && res.getConfiguration().isScreenRound();
    }

    static boolean rtl(View view) {
        return Build.VERSION.SDK_INT >= 17 && view.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
    }

    static boolean attached(View view) {
        return Build.VERSION.SDK_INT >= 19 ? view.isAttachedToWindow() : view.getWindowToken() != null;
    }

    static boolean laidOut(View view) {
        return Build.VERSION.SDK_INT >= 19 ? view.isLaidOut() : view.getWidth() > 0 && view.getHeight() > 0;
    }

    static void nextFrame(View view, Runnable task) {
        if (Build.VERSION.SDK_INT >= 16) view.postOnAnimation(task);
        else view.postDelayed(task, 16);
    }

    static void scroll(ListView list, int delta) {
        if (Build.VERSION.SDK_INT >= 19) list.scrollListBy(delta);
        else if (list.getChildCount() > 0 && delta != 0) {
            int top = list.getChildAt(0).getTop() - list.getListPaddingTop();
            list.setSelectionFromTop(list.getFirstVisiblePosition(), top - delta);
        }
    }

    static void padding(View v, int start, int top, int end, int bottom) {
        if (Build.VERSION.SDK_INT >= 17) v.setPaddingRelative(start, top, end, bottom);
        else v.setPadding(start, top, end, bottom);
    }

    static Drawable drawable(Context c, int id) {
        return Build.VERSION.SDK_INT >= 21 ? c.getDrawable(id) : c.getResources().getDrawable(id);
    }

    static void tint(Drawable icon, int color) {
        if (Build.VERSION.SDK_INT >= 21) icon.setTint(color);
        else icon.setColorFilter(color, PorterDuff.Mode.SRC_IN);
    }

    static Drawable ripple(ColorStateList colors, Drawable content, Drawable mask) {
        if (Build.VERSION.SDK_INT >= 21) return new android.graphics.drawable.RippleDrawable(colors, content, mask);
        Drawable base = content == null ? new android.graphics.drawable.ColorDrawable(0) : content;
        return new LayerDrawable(new Drawable[]{base}) {
            @Override public boolean isStateful() { return true; }
            @Override protected boolean onStateChange(int[] states) {
                super.onStateChange(states);
                boolean pressed = false;
                for (int value : states) if (value == android.R.attr.state_pressed) pressed = true;
                if (pressed) setColorFilter(colors.getDefaultColor(), PorterDuff.Mode.SRC_ATOP);
                else clearColorFilter();
                invalidateSelf();
                return true;
            }
        };
    }

    static ValueAnimator argb(int from, int to) {
        ValueAnimator a = ValueAnimator.ofInt(from, to);
        a.setEvaluator(new ArgbEvaluator());
        return a;
    }

    static Interpolator curve(float x1, float y1, float x2, float y2) {
        if (Build.VERSION.SDK_INT >= 21) return new android.view.animation.PathInterpolator(x1, y1, x2, y2);
        return input -> {
            if (input <= 0 || input >= 1) return Ui.clamp(input);
            float low = 0, high = 1;
            for (int i = 0; i < 16; i++) {
                float t = (low + high) * .5f;
                if (bezier(t, x1, x2) < input) low = t;
                else high = t;
            }
            return bezier((low + high) * .5f, y1, y2);
        };
    }

    private static float bezier(float t, float a, float b) {
        float u = 1 - t;
        return t * (3 * u * (u * a + t * b) + t * t);
    }
}
