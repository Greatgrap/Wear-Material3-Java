// Adapted from AndroidX Wear Compose Material 3, Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;

/** Coordinates page transforms, an external indicator and the active page's shared clock. */
public final class WearPagerScaffold extends FrameLayout {
    private final WearPager pager;
    private final WearPageIndicator dots;
    private float last = Float.NaN;
    private boolean autoHide = true, clock = true, busy;
    private final ViewTreeObserver.OnPreDrawListener track = this::update;
    private final Runnable idle = this::hide;

    public WearPagerScaffold(Context c) { this(c, null); }
    public WearPagerScaffold(Context c, AttributeSet attrs) {
        super(c, attrs);
        pager = new WearPager(c);
        dots = new WearPageIndicator(c);
        addView(pager, -1, -1);
        addView(dots, -1, -1);
        pager.setPageIndicator(dots);
    }

    public WearPager getPager() { return pager; }
    public WearPageIndicator getPageIndicator() { return dots; }
    public void setClockVisible(boolean value) { clock = value; invalidate(); }
    boolean wantsClock() { return clock; }

    public void setAutoHide(boolean value) {
        autoHide = value;
        last = Float.NaN;
        invalidate();
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (RotaryInput.matches(event)) return pager.dispatchGenericMotionEvent(event);
        return super.dispatchGenericMotionEvent(event);
    }

    private boolean update() {
        if (!isShown()) { last = Float.NaN; return true; }
        float pos = pager.getPagePosition();
        boolean active = pager.paging() || pager.showingGesture();
        if (busy != active || Float.isNaN(last) || (!active && last != pos)) {
            busy = active;
            dots.animate().cancel();
            dots.setAlpha(1);
            removeCallbacks(idle);
            if (autoHide && !active) postDelayed(idle, ScrollIndicator.IDLE_MS);
        }
        last = pos;
        return true;
    }

    private void hide() {
        if (!autoHide || pager.paging() || pager.showingGesture()) return;
        if (WearMotion.reduced(getContext())) dots.setAlpha(0);
        else dots.animate().alpha(0).setDuration(200).start();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(track);
    }

    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(track);
        removeCallbacks(idle);
        dots.animate().cancel();
        last = Float.NaN;
        super.onDetachedFromWindow();
    }
}
