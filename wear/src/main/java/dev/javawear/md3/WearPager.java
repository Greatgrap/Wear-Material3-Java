// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Transforms and indicator geometry adapted from PagerScaffold and PageIndicator.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/** Horizontal or vertical pager for a small set of full-screen child Views. */
public class WearPager extends HorizontalGestureLayout {

    private WearGestureIndicator gesture;

    public WearGestureIndicator getGestureIndicator() {
        if (gesture == null) {
            gesture = new WearGestureIndicator(this);
            gesture.setReduceMotion(reduceMotion);
        }
        return gesture;
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final PageDots dots;
    private WearPageIndicator externalIndicator;
    private final boolean round;
    private int page;
    private float snapThreshold = .5f;

    /** Fraction of one page needed for a slow drag. Material 3 spring paging uses 0.35. */
    public void setSnapPositionalThreshold(float fraction) {
        if (!(fraction > 0 && fraction <= 1)) throw new IllegalArgumentException("Expected (0, 1]");
        snapThreshold = fraction;
    }

    boolean paging() { return isDragging() || (motion != null && motion.isRunning()); }
    private float position, origin;
    private ValueAnimator motion;
    private boolean vertical, reduceMotion, systemReduced;
    private final Path clip = new Path();
    private final RotaryInput rotary = new RotaryInput(this);
    private Boolean rotaryEnabled;

    /** Vertical pages accept rotary input by default. Horizontal pages opt in. */
    public void setRotaryEnabled(boolean enabled) {
        rotaryEnabled = enabled;
        rotary.reset();
    }

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event) {
        if (gesture != null && event.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) gesture.cancel();
        return super.dispatchTouchEvent(event);
    }

    @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event) {
        if (isEnabled() && (rotaryEnabled == null ? vertical : rotaryEnabled)
                && RotaryInput.matches(event) && getChildCount() > 0) {
            if (gesture != null) gesture.cancel();
            int steps = rotary.steps(event, extent(), true);
            if (steps != 0) {
                int next = Math.max(0, Math.min(page + steps, getChildCount() - 1));
                rotary.feedback(next == page);
                if (next != page) setCurrentPage(next, true);
            }
            return true;
        }
        if (RotaryInput.matches(event) && getChildAt(page) != null)
            return getChildAt(page).dispatchGenericMotionEvent(event);
        return super.dispatchGenericMotionEvent(event);
    }

    public WearPager(Context c) { this(c, null); }
    public WearPager(Context c, AttributeSet attrs) {
        super(c, attrs);
        setBackgroundColor(WearTheme.color(c, R.color.wear_background));
        if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        dots = new PageDots(this);
        round = Compat.round(getResources());
        new WearMotion(this, reduced -> {
            systemReduced = reduced;
            if (reduced && motion != null && motion.isRunning()) motion.end();
            display(position);
        });
    }

    public WearPager addPage(View child) {
        addView(child, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        return this;
    }

    boolean showingGesture() { return gesture != null && gesture.isShowing(); }

    public float getPagePosition() { return position; }
    public boolean isVertical() { return vertical; }

    public int getCurrentPage() { return page; }

    public void setVertical(boolean enabled) {
        vertical = enabled;
        display(position);
    }

    public void setReduceMotion(boolean enabled) {
        reduceMotion = enabled;
        if (enabled && motion != null && motion.isRunning()) motion.end();
        if (gesture != null) gesture.setReduceMotion(enabled);
        display(position);
    }

    @Override boolean verticalGesture() { return vertical; }
    private int direction() { return !vertical && Compat.rtl(this) ? -1 : 1; }
    private int extent() { return Math.max(1, vertical ? getHeight() : getWidth()); }

    public void setCurrentPage(int index, boolean animated) {
        if (index < 0 || index >= getChildCount()) throw new IndexOutOfBoundsException("Page " + index);
        if (motion != null) motion.cancel();
        boolean changed = index != page;
        page = index;
        if (animated && !reduceMotion && !systemReduced && Compat.laidOut(this) && position != index) {
            motion = ValueAnimator.ofFloat(position, index);
            motion.setInterpolator(Compat.curve(.2f, 0, 0, 1));
            motion.setDuration(280);
            motion.addUpdateListener(a -> display((float) a.getAnimatedValue()));
            motion.start();
        } else display(index);
        if (changed) sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SCROLLED);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (page >= getChildCount()) setCurrentPageAfterRemoval();
        display(position);
    }

    private void setCurrentPageAfterRemoval() {
        if (motion != null) motion.cancel();
        page = Math.max(0, getChildCount() - 1);
        position = page;
    }

    private void display(float value) {
        position = value;
        syncIndicator();
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            float dx = i - value;
            boolean visible = Math.abs(dx) < 1;
            child.setVisibility(visible ? VISIBLE : INVISIBLE);
            if (!visible) continue;
            if (android.os.Build.VERSION.SDK_INT >= 16) child.setImportantForAccessibility(i == page ? IMPORTANT_FOR_ACCESSIBILITY_AUTO
                    : android.os.Build.VERSION.SDK_INT >= 19 ? IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    : IMPORTANT_FOR_ACCESSIBILITY_NO);
            dx *= direction();
            float scale = reduceMotion || systemReduced ? 1 : 1 - .45f * Math.abs(dx);
            child.setPivotX(child.getWidth() * (vertical ? .5f : dx < 0 ? 1 : 0));
            child.setPivotY(child.getHeight() * (!vertical ? .5f : dx < 0 ? 1 : 0));
            child.setScaleX(scale);
            child.setScaleY(scale);
            child.setTranslationX(vertical ? 0 : dx * getWidth());
            child.setTranslationY(vertical ? dx * getHeight() : 0);
        }
        invalidate();
    }

    @Override public boolean canScrollHorizontally(int direction) {
        return !vertical && canMove(direction * direction());
    }

    @Override public boolean canScrollVertically(int direction) { return vertical && canMove(direction); }

    private boolean canMove(int direction) {
        return direction < 0 ? position > 0 : position < getChildCount() - 1;
    }

    @Override void beginDrag() {
        rotary.reset();
        if (motion != null) motion.cancel();
        origin = position;
    }

    @Override void drag(float dx) {
        float next = origin - dx * direction() / extent();
        display(Math.max(0, Math.min(getChildCount() - 1, next)));
    }

    @Override void release(float speed, boolean cancel) {
        int start = Math.round(origin);
        int target = start;
        if (Math.abs(position - start) >= snapThreshold)
            target += position > start ? 1 : -1;
        if (Math.abs(speed) > extent() && Math.abs(position - origin) > .035f) {
            target = start + (speed * direction() > 0 ? -1 : 1);
        }
        setCurrentPage(cancel ? page : Math.max(0, Math.min(getChildCount() - 1, target)), true);
    }

    @Override protected boolean drawChild(Canvas c, View child, long time) {
        float distance = Math.abs(indexOfChild(child) - position);
        if (distance == 0) return super.drawChild(c, child, time);
        int save = c.save();
        float w = child.getWidth() * child.getScaleX(), h = child.getHeight() * child.getScaleY();
        float x = child.getX() + child.getPivotX() * (1 - child.getScaleX());
        float y = child.getY() + child.getPivotY() * (1 - child.getScaleY());
        if (round) {
            clip.reset();
            clip.addCircle(x + w/2, y + h/2, Math.min(w,h)/2, Path.Direction.CW);
            c.clipPath(clip);
        } else c.clipRect(x, y, x+w, y+h);
        boolean more = super.drawChild(c, child, time);
        paint.setColor(WearTheme.color(getContext(), R.color.wear_background));
        paint.setAlpha(Math.round(127.5f * Ui.clamp(distance)));
        paint.setStyle(Paint.Style.FILL);
        c.drawRect(x, y, x+w, y+h, paint);
        c.restoreToCount(save);
        return more;
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        int count = getChildCount();
        if (externalIndicator == null) dots.draw(canvas, vertical, count, position);
        if (count > 1 && gesture != null && gesture.isShowing())
            gesture.drawPointer(canvas, !vertical, dots.innerInset());
    }

    /** Route the page position to a sibling overlay. Pass null to restore built-in dots. */
    public void setPageIndicator(WearPageIndicator indicator) {
        externalIndicator = indicator;
        syncIndicator();
        invalidate();
    }

    private void syncIndicator() {
        if (externalIndicator == null) return;
        externalIndicator.setVertical(vertical);
        externalIndicator.setPages(getChildCount(), position);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setScrollable(getChildCount() > 1);
        if (android.os.Build.VERSION.SDK_INT < 16) return;
        if (page > 0) info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
        if (page + 1 < getChildCount()) info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
    }

    @Override public boolean performAccessibilityAction(int action, Bundle args) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD && page + 1 < getChildCount()) {
            setCurrentPage(page + 1, true);
        } else if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD && page > 0) {
            setCurrentPage(page - 1, true);
        } else return android.os.Build.VERSION.SDK_INT >= 16 && super.performAccessibilityAction(action, args);
        return true;
    }

    @Override protected void onDetachedFromWindow() {
        rotary.reset();
        if (motion != null) motion.cancel();
        position = page;
        syncIndicator();
        super.onDetachedFromWindow();
    }
}
