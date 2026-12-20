package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/** Places small children along a circle, clockwise from twelve o'clock. */
public class CurvedLayout extends ViewGroup {
    private float anchor;
    private int gap;
    public CurvedLayout(Context c) { this(c, null); }
    public CurvedLayout(Context c, AttributeSet attrs) {
        super(c, attrs);
        gap = Ui.dp(c, 4);
    }

    public void setAnchorDegrees(float angle) { anchor = angle; requestLayout(); }
    public void setGapPx(int px) { gap = Math.max(0, px); requestLayout(); }

    @Override protected void onMeasure(int width, int height) {
        int size = getResources().getDisplayMetrics().widthPixels;
        setMeasuredDimension(resolveSize(size, width), resolveSize(size, height));
        measureChildren(width, height);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int count = getChildCount();
        int tallest = 0;
        for (int i = 0; i < count; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() != GONE) tallest = Math.max(tallest, v.getMeasuredHeight());
        }
        float cx = (r-l)/2f, cy = (b-t)/2f;
        double radius = Math.max(1, Math.min(cx, cy) - tallest/2f - getPaddingTop());
        double angle = Math.toRadians(anchor);
        for (int i = 0; i < count; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() != GONE) angle -= sweep(v, radius)/2;
        }
        for (int i = 0; i < count; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            double half = sweep(v, radius)/2;
            angle += half;
            int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
            int left = (int) Math.round(cx + radius*Math.sin(angle) - w/2f);
            int top = (int) Math.round(cy - radius*Math.cos(angle) - h/2f);
            v.layout(left, top, left+w, top+h);
            v.setRotation((float) Math.toDegrees(angle));
            angle += half;
        }
    }

    private double sweep(View v, double radius) {
        return 2 * Math.atan2(v.getMeasuredWidth() + gap, radius * 2);
    }
}
