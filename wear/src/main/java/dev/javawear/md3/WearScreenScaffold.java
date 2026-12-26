// Adapted from AndroidX Wear Compose Material 3, Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ScrollView;

/** Full-screen content with optional native scrolling, trailing action and position indicator. */
public final class WearScreenScaffold extends FrameLayout {
    private final ScrollView scroll;
    private final FrameLayout body;
    private final WearScrollIndicator bar;
    private final RotaryInput rotary = new RotaryInput(this);
    private float remainder;
    private boolean dragging, wasDragging;
    private EdgeButton edge;
    private int spacing, bottom, lastY = -1, pendingOffset = -1;
    private boolean scrolling = true, clock = true, showIndicator = true;
    private final ViewTreeObserver.OnPreDrawListener update = this::sync;
    private final Runnable hide = () -> hideBar();

    public WearScreenScaffold(Context c) { this(c, null); }
    public WearScreenScaffold(Context c, AttributeSet attrs) {
        super(c, attrs);
        setBackgroundColor(WearTheme.color(c, R.color.wear_background));
        spacing = Ui.dp(c, 13);
        bottom = Ui.dp(c, 36);
        body = new FrameLayout(c);
        scroll = new ScrollView(c) {
            @Override public boolean dispatchTouchEvent(MotionEvent event) {
                int before = getScrollY();
                boolean handled = super.dispatchTouchEvent(event);
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_MOVE:
                        if (getScrollY() != before) dragging = true;
                        break;
                    case MotionEvent.ACTION_DOWN:
                    case MotionEvent.ACTION_CANCEL:
                    case MotionEvent.ACTION_UP:
                        if (dragging) {
                            dragging = false;
                            invalidate();
                        }
                        break;
                }
                return handled;
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(body, -1, -2);
        addView(scroll, -1, -1);
        bar = new WearScrollIndicator(c);
        addView(bar, -1, -1);
        bar.bind(scroll);
        int horizontal = Math.round(getResources().getDisplayMetrics().widthPixels * .052f);
        setContentPadding(horizontal, Ui.dp(c, 36), horizontal, bottom);
    }

    public void setContent(View content) {
        pendingOffset = -1;
        body.removeAllViews();
        body.addView(content, -1, scrolling ? -2 : -1);
        scroll.scrollTo(0, 0);
        lastY = -1;
    }

    /** Keep a custom viewport fixed instead of nesting it in a second scroll container. */
    public void setScrollable(boolean enabled) {
        if (scrolling == enabled) return;
        dragging = false;
        scrolling = enabled;
        View child = body.getChildAt(0);
        if (child != null) body.removeView(child);
        scroll.removeAllViews();
        removeView(scrolling ? body : scroll);
        if (scrolling) {
            scroll.addView(body, -1, -2);
            addView(scroll, 0, new LayoutParams(-1, -1));
        } else addView(body, 0, new LayoutParams(-1, -1));
        if (child != null) setContent(child);
        bar.bind(scrolling ? scroll : null);
        lastY = -1;
    }

    public ScrollView getScrollView() { return scroll; }
    public WearScrollIndicator getScrollIndicator() { return bar; }
    public void setIndicatorVisible(boolean value) {
        showIndicator = value;
        lastY = -1;
        bar.setVisibility(value ? VISIBLE : INVISIBLE);
    }
    public void setClockVisible(boolean value) { clock = value; invalidate(); }
    boolean wantsClock() { return clock; }
    boolean isDragging() { return dragging; }
    int offset() { return scrolling ? scroll.getScrollY() : 0; }

    int savedOffset() { return pendingOffset >= 0 ? pendingOffset : offset(); }

    void restoreOffset(int y) {
        pendingOffset = Math.max(0, y);
        requestLayout();
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (pendingOffset >= 0 && scrolling && body.getChildCount() > 0 && scroll.getHeight() > 0) {
            scroll.scrollTo(0, pendingOffset);
            pendingOffset = -1;
        }
    }

    public void setContentPadding(int left, int top, int right, int bottom) {
        this.bottom = bottom;
        body.setPadding(left, top, right, bottom);
        reserve();
    }

    public void setEdgeSpacingPx(int pixels) { spacing = Math.max(0, pixels); reserve(); }

    public void setEdgeButton(EdgeButton button) {
        if (edge == button) return;
        if (edge != null) removeView(edge);
        edge = button;
        if (edge != null) addView(edge, new LayoutParams(-1, -2, Gravity.BOTTOM));
        reserve();
    }

    private void reserve() {
        body.setPadding(body.getPaddingLeft(), body.getPaddingTop(), body.getPaddingRight(),
                edge == null ? bottom : spacing + edge.preferredHeight());
    }

    @Override protected void onMeasure(int w, int h) {
        reserve();
        super.onMeasure(w, h);
    }

    @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event) {
        if (!RotaryInput.matches(event) || !isEnabled()) return super.dispatchGenericMotionEvent(event);
        if (!scrolling) return body.getChildCount() > 0 && body.getChildAt(0).dispatchGenericMotionEvent(event);
        remainder += rotary.pixels(event);
        int pixels = (int) remainder;
        remainder -= pixels;
        int before = offset();
        scroll.scrollBy(0, pixels);
        if (pixels != 0 && offset() == before) rotary.feedback(true);
        return true;
    }

    private void hideBar() {
        if (WearMotion.reduced(getContext())) bar.setAlpha(0);
        else bar.animate().alpha(0).setDuration(300).start();
    }

    private boolean sync() {
        if (!isShown()) { lastY = -1; return true; }
        int y = offset();
        if (edge != null) {
            int remaining = scrolling ? Math.max(0, body.getHeight() - y - scroll.getHeight()) : 0;
            edge.fitBottom(edge.preferredHeight() - remaining, dragging || y != lastY);
        }
        if ((dragging != wasDragging || (!dragging && y != lastY)) && showIndicator && scrolling) {
            bar.animate().cancel();
            bar.setAlpha(1);
            removeCallbacks(hide);
            if (!dragging) postDelayed(hide, ScrollIndicator.IDLE_MS);
        }
        wasDragging = dragging;
        lastY = y;
        return true;
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(update);
    }
    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(update);
        removeCallbacks(hide);
        bar.animate().cancel();
        dragging = wasDragging = false;
        remainder = 0;
        rotary.reset();
        lastY = -1;
        super.onDetachedFromWindow();
    }
}
