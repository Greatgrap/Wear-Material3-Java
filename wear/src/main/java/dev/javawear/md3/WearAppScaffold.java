// Adapted from AndroidX Wear Compose Material 3, Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;

/** One time overlay for the active navigator destination and pager page. */
public final class WearAppScaffold extends FrameLayout {
    private final TimeText time;
    private View content, active;
    private int lastY;
    private boolean wasDragging;
    private boolean enabled = true, reduced;
    private final ViewTreeObserver.OnPreDrawListener track = this::update;
    private final Runnable idle = () -> showTime(0, true);

    public WearAppScaffold(Context c) { this(c, null); }
    public WearAppScaffold(Context c, AttributeSet attrs) {
        super(c, attrs);
        setBackgroundColor(WearTheme.color(c, R.color.wear_background));
        time = new TimeText(c);
        addView(time, -1, Ui.dp(c, 26));
        new WearMotion(this, value -> {
            reduced = value;
            active = null;
            invalidate();
        });
    }

    public TimeText getClock() { return time; }
    public View getContent() { return content; }

    public void setContent(View view) {
        if (content == view) return;
        if (content != null) removeView(content);
        content = view;
        if (view != null) addView(view, 0, new LayoutParams(-1, -1));
        active = null;
    }

    public void setClockVisible(boolean visible) { enabled = visible; invalidate(); }

    @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event) {
        if (content != null && RotaryInput.matches(event)) return content.dispatchGenericMotionEvent(event);
        return super.dispatchGenericMotionEvent(event);
    }

    private boolean update() {
        View v = content;
        boolean visible = enabled;
        while (v != null) {
            if (v instanceof WearNavigator) v = ((WearNavigator) v).activePage();
            else if (v instanceof WearPagerScaffold) {
                WearPagerScaffold pages = (WearPagerScaffold) v;
                visible &= pages.wantsClock();
                v = pages.getPager();
            } else if (v instanceof WearPager) {
                WearPager pager = (WearPager) v;
                v = pager.getChildAt(pager.getCurrentPage());
            } else break;
        }
        // Existing list screens and nested app scaffolds already own their clock.
        visible &= v != null && !(v instanceof WearScreen) && !(v instanceof WearAppScaffold);
        boolean dragging = false;
        int y = 0;
        if (v instanceof WearScreenScaffold) {
            WearScreenScaffold screen = (WearScreenScaffold) v;
            visible &= screen.wantsClock();
            dragging = screen.isDragging();
            y = screen.offset();
        }
        if (!visible || !isShown()) {
            if (time.getVisibility() == VISIBLE) {
                removeCallbacks(idle);
                time.animate().cancel();
                time.setVisibility(INVISIBLE);
            }
            active = null;
        } else if (active != v || lastY != y || dragging != wasDragging) {
            wasDragging = dragging;
            time.setVisibility(VISIBLE);
            active = v;
            lastY = y;
            removeCallbacks(idle);
            float p = Ui.clamp(y / (float) Ui.dp(getContext(), 36));
            showTime(p, false);
            if (!dragging && p > .55f) postDelayed(idle, ScrollIndicator.IDLE_MS);
        }
        return true;
    }

    private void showTime(float progress, boolean animate) {
        time.animate().cancel();
        float scale = reduced ? 1 : 1 - .5f * progress;
        time.setScaleX(scale);
        time.setScaleY(scale);
        time.setTranslationY(reduced ? 0 : -Ui.dp(getContext(), 24) * progress);
        float alpha = progress >= 1 ? 0 : scale;
        if (animate && !reduced) time.animate().alpha(alpha).setDuration(200).start();
        else time.setAlpha(alpha);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(track);
    }

    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(track);
        removeCallbacks(idle);
        time.animate().cancel();
        active = null;
        super.onDetachedFromWindow();
    }
}
