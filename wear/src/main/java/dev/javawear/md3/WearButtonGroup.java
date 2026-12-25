// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 ButtonGroup.kt for Android Views.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;

import java.util.ArrayList;
import java.util.HashMap;

/** Weighted horizontal buttons that expand into their immediate neighbors on press. */
public final class WearButtonGroup extends ViewGroup {
    public static final class LayoutParams extends ViewGroup.LayoutParams {
        private final float weight;
        private final int minimum;

        /** Minimum width is in pixels. Use addButton for dp units. */
        public LayoutParams(float weight, int minimum) {
            super(MATCH_PARENT, WRAP_CONTENT);
            validate(weight, minimum);
            this.weight = weight;
            this.minimum = minimum;
        }

        private LayoutParams(Context c, AttributeSet attrs) {
            super(c, attrs);
            TypedArray a = c.obtainStyledAttributes(attrs, R.styleable.WearButtonGroup_Layout);
            try {
                weight = a.getFloat(R.styleable.WearButtonGroup_Layout_android_layout_weight, 1);
                minimum = a.getDimensionPixelSize(R.styleable.WearButtonGroup_Layout_wearGroupMinWidth, Ui.dp(c, 48));
                validate(weight, minimum);
            } finally { a.recycle(); }
        }

        private static void validate(float weight, int minimum) {
            if (!(weight >= 0) || Float.isInfinite(weight) || minimum <= 0)
                throw new IllegalArgumentException("Expected non-negative weight and positive minimum width");
        }
    }

    private final HashMap<View, Motion> motions = new HashMap<>();
    private final ArrayList<View> items = new ArrayList<>();
    private int[] widths = new int[0];
    private boolean[] fixed = new boolean[0];
    private int spacing, gap;
    private float expansion;
    private boolean reduced, systemReduced;

    public WearButtonGroup(Context c) { this(c, null); }
    public WearButtonGroup(Context c, AttributeSet attrs) {
        super(c, attrs);
        // Compose rounds each child's width independently. Keep the last fractional
        // pixel visible inside the outer inset while still clipping to our bounds.
        setClipToPadding(false);
        int side = Ui.dp(c, getResources().getConfiguration().screenWidthDp * .052f);
        TypedArray a = c.obtainStyledAttributes(attrs, R.styleable.WearButtonGroup);
        try {
            if (!a.hasValue(R.styleable.WearButtonGroup_android_padding)
                    && !(android.os.Build.VERSION.SDK_INT >= 17 && isPaddingRelative()) && getPaddingLeft() == 0 && getPaddingRight() == 0)
                setPadding(side, getPaddingTop(), side, getPaddingBottom());
            spacing = Math.max(0, a.getDimensionPixelSize(R.styleable.WearButtonGroup_wearGroupSpacing, Ui.dp(c, 4)));
            expansion = Math.max(0, a.getDimension(R.styleable.WearButtonGroup_wearGroupExpansion,
                    24 * getResources().getDisplayMetrics().density));
        } finally { a.recycle(); }
        new WearMotion(this, value -> {
            systemReduced = value;
            if (value) reset();
        });
    }

    public WearButtonGroup addButton(View child, float weight, float minWidthDp) {
        addView(child, new LayoutParams(weight, Ui.dp(getContext(), minWidthDp)));
        return this;
    }

    public void setSpacingDp(float dp) {
        spacing = Math.round(dimension(dp));
        requestLayout();
    }

    public void setExpansionWidthDp(float dp) {
        expansion = dimension(dp);
        requestLayout();
    }

    private float dimension(float dp) {
        if (!(dp >= 0) || Float.isInfinite(dp)) throw new IllegalArgumentException("Invalid dimension");
        return dp * getResources().getDisplayMetrics().density;
    }

    public void setReduceMotion(boolean value) {
        reduced = value;
        if (value) reset();
    }

    @Override protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(1, Ui.dp(getContext(), 48));
    }
    @Override public LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new LayoutParams(getContext(), attrs);
    }
    @Override protected LayoutParams generateLayoutParams(ViewGroup.LayoutParams source) {
        LayoutParams out = generateDefaultLayoutParams();
        out.height = source.height;
        return out;
    }
    @Override protected boolean checkLayoutParams(ViewGroup.LayoutParams p) { return p instanceof LayoutParams; }

    @Override public void onViewAdded(View child) {
        super.onViewAdded(child);
        motions.put(child, new Motion());
        if (getChildCount() > widths.length) {
            int capacity = Math.max(4, widths.length * 2);
            widths = new int[capacity];
            fixed = new boolean[capacity];
        }
    }

    @Override public void onViewRemoved(View child) {
        Motion motion = motions.remove(child);
        if (motion != null) motion.stop();
        items.remove(child);
        super.onViewRemoved(child);
    }

    private LayoutParams params(int i) { return (LayoutParams) items.get(i).getLayoutParams(); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int horizontal = getPaddingLeft() + getPaddingRight();
        int vertical = getPaddingTop() + getPaddingBottom();
        items.clear();
        int preferred = horizontal;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            preferred += (items.isEmpty() ? 0 : spacing) + ((LayoutParams) child.getLayoutParams()).minimum;
            items.add(child);
        }
        int n = items.size();
        int width = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED
                ? preferred : MeasureSpec.getSize(widthSpec);
        int space = Math.max(0, width - horizontal);
        gap = n < 2 ? 0 : Math.min(spacing, space / (n - 1));
        allocate(space - gap * Math.max(0, n - 1));
        int tallest = 0;
        for (int i = 0; i < n; i++) {
            View child = items.get(i);
            child.measure(MeasureSpec.makeMeasureSpec(widths[i], MeasureSpec.EXACTLY),
                    getChildMeasureSpec(heightSpec, vertical, params(i).height));
            tallest = Math.max(tallest, child.getMeasuredHeight());
        }
        setMeasuredDimension(width, resolveSize(Math.max(getSuggestedMinimumHeight(), tallest + vertical), heightSpec));
    }

    // Pin undersized items first and redistribute the remaining space by weight.
    private void allocate(int available) {
        int n = items.size();
        double weight = 0, minima = 0;
        for (int i = 0; i < n; i++) {
            weight += params(i).weight;
            minima += params(i).minimum;
            fixed[i] = false;
        }
        boolean fits = minima <= available;
        if (weight == 0) {
            for (int i = 0; i < n; i++)
                widths[i] = fits ? params(i).minimum : (int) Math.round(available * (params(i).minimum / minima));
        } else {
            boolean changed;
            do {
                changed = false;
                for (int i = 0; i < n; i++) {
                    if (fixed[i]) continue;
                    LayoutParams p = params(i);
                    double share = available * (p.weight / weight);
                    if (fits && share < p.minimum) {
                        fixed[i] = true;
                        widths[i] = p.minimum;
                        available -= p.minimum;
                        weight -= p.weight;
                        changed = true;
                    } else widths[i] = (int) Math.round(share);
                }
            } while (changed && weight > 0);
        }
        for (int i = 0; i < n && n > 1; i++) {
            float delta = motions.get(items.get(i)).fraction * expansion;
            if (i > 0 && i < n - 1) {
                int half = Math.max(-widths[i] / 2,
                        Math.min(Math.round(delta / 2), Math.min(widths[i-1], widths[i+1])));
                widths[i-1] -= half;
                widths[i+1] -= half;
                widths[i] += 2 * half;
            } else {
                int neighbor = i == 0 ? 1 : i - 1;
                int growth = Math.max(-widths[i], Math.min(Math.round(delta), widths[neighbor]));
                widths[i] += growth;
                widths[neighbor] -= growth;
            }
        }
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        boolean rtl = Compat.rtl(this);
        int edge = rtl ? getWidth() - getPaddingRight() : getPaddingLeft();
        int height = getHeight() - getPaddingTop() - getPaddingBottom();
        for (int i = 0; i < items.size(); i++) {
            View child = items.get(i);
            int w = child.getMeasuredWidth(), h = child.getMeasuredHeight();
            int x = rtl ? edge - w : edge;
            int y = getPaddingTop() + Math.round((height - h) / 2f);
            child.layout(x, y, x + w, y + h);
            edge += rtl ? -w - gap : w + gap;
        }
    }

    @Override public boolean shouldDelayChildPressedState() { return false; }

    @Override public void childDrawableStateChanged(View child) {
        super.childDrawableStateChanged(child);
        Motion motion = motions.get(child);
        if (motion == null) return;
        boolean down = child.isPressed() && child.isEnabled();
        if (!child.isEnabled()) { motion.stop(); return; }
        if (motion.down == down) return;
        motion.down = down;
        if (reduced || systemReduced || !child.isShown()) motion.stop();
        else if (down) motion.start(true);
        else if (motion.fraction >= .75f || !motion.animator.isStarted()) motion.start(false);
        // A quick tap finishes the first 75% of expansion before release.
    }

    private void reset() {
        if (motions != null) for (Motion motion : motions.values()) motion.stop();
    }

    @Override protected void onDetachedFromWindow() {
        reset();
        super.onDetachedFromWindow();
    }

    @Override protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (visibility != VISIBLE) reset();
    }

    private final class Motion {
        final ValueAnimator animator = ValueAnimator.ofFloat(0, 1);
        boolean down, growing;
        float fraction, from;
        final Runnable release = () -> {
            if (!down && growing) start(false);
        };

        Motion() {
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                float t = a.getAnimatedFraction();
                float target = growing ? 1 : 0;
                fraction = from + (target - from) * spring(t, growing);
                requestLayout();
                if (growing && !down && fraction >= .75f) {
                    removeCallbacks(release);
                    Compat.nextFrame(WearButtonGroup.this, release);
                }
            });
        }

        void start(boolean press) {
            removeCallbacks(release);
            animator.cancel();
            growing = press;
            from = fraction;
            animator.setDuration(press ? 180 : 600);
            animator.start();
        }

        void stop() {
            animator.cancel();
            removeCallbacks(release);
            down = growing = false;
            if (fraction != 0) {
                fraction = 0;
                requestLayout();
            }
        }
    }

    // Expressive fast spatial at double speed on press, slow spatial on release.
    private static float spring(float fraction, boolean press) {
        if (fraction >= 1) return 1;
        double x = fraction * (press ? .36 * Math.sqrt(800) : .6 * Math.sqrt(200));
        double damping = press ? .7 : .8;
        double w = Math.sqrt(1 - damping * damping);
        return (float) (1 - Math.exp(-damping * x) * (Math.cos(w * x) + damping / w * Math.sin(w * x)));
    }
}
