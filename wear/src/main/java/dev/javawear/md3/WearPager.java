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
    private final int dot, pitch, inset;
    private final boolean round;
    private int page;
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
        return super.dispatchGenericMotionEvent(event);
    }

    public WearPager(Context c) { this(c, null); }
    public WearPager(Context c, AttributeSet attrs) {
        super(c, attrs);
        setBackgroundColor(WearTheme.color(c, R.color.wear_background));
        if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        dot = Ui.dp(c, 6);
        pitch = dot + Ui.dp(c, 4);
        inset = Ui.dp(c, 8);
        paint.setStrokeCap(Paint.Cap.ROUND);
        round = Compat.round(getResources());
        new WearMotion(this, reduced -> {
            systemReduced = reduced;
            display(position);
        });
    }

    public WearPager addPage(View child) {
        addView(child, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        return this;
    }

    public int getCurrentPage() { return page; }

    public void setVertical(boolean enabled) {
        vertical = enabled;
        display(position);
    }

    public void setReduceMotion(boolean enabled) {
        reduceMotion = enabled;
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
        if (animated && Compat.laidOut(this) && position != index) {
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
        int target = Math.round(position);
        if (Math.abs(speed) > extent() && Math.abs(position - origin) > .035f) {
            target = Math.round(origin) + (speed * direction() > 0 ? -1 : 1);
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
        if (count < 2) return;
        int shown = Math.min(6, count);
        float start = Math.max(0, Math.min(count - shown, position - 2.5f));
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        int save = canvas.save();
        canvas.translate(cx, cy);
        if (Compat.rtl(this)) canvas.scale(-1, 1);
        if (vertical) {
            canvas.rotate(-90);
            canvas.scale(-1, 1);
        }
        float radius = Math.max(1, (vertical ? cx : cy) - inset);
        float half = (shown - 1) * pitch * .5f;
        paint.setColor(WearTheme.color(getContext(), R.color.wear_background));
        paint.setAlpha(217);
        bar(canvas, radius, -half, half, dot * 2);
        int selected = Math.min(count - 2, (int) position);
        float offset = position - selected;
        paint.setColor(WearTheme.color(getContext(), R.color.wear_on_background));
        float base = (selected - start) * pitch - half;
        bar(canvas, radius, base + pitch * Math.max(0, 2 * offset - 1),
                base + pitch * Math.min(1, 2 * offset), dot);
        paint.setStyle(Paint.Style.FILL);
        for (int i = (int) start; i <= Math.min(count - 1, Math.ceil(start + shown - 1)); i++) {
            float slot = i - start;
            float dx = (slot - (shown - 1) * .5f) * pitch;
            float shrink = i == selected ? Ui.clamp((.9f - offset) / .3f)
                    : i == selected + 1 ? Ui.clamp((offset - .1f) / .3f) : 0;
            dx += (i == selected ? -1 : 1) * shrink * pitch / 3;
            float x = dx, y = radius;
            if (round) {
                x = radius * (float) Math.sin(dx / radius);
                y = radius * (float) Math.cos(dx / radius);
            }
            float size = 1;
            if (start > 0) size = Math.min(size, Ui.clamp((slot + 1) * .66f));
            if (start < count - shown) size = Math.min(size, Ui.clamp((shown - slot) * .66f));
            size *= 1 - shrink;
            paint.setAlpha(Math.round(77 * Ui.clamp(2 * size)));
            canvas.drawCircle(x, y, dot * .5f * size, paint);
        }
        canvas.restoreToCount(save);
        if (gesture != null && gesture.isShowing()) gesture.drawPointer(canvas, !vertical, inset + dot);
    }

    private void bar(Canvas c, float radius, float left, float right, float width) {
        paint.setStrokeWidth(width);
        paint.setStyle(Paint.Style.STROKE);
        if (right <= left) right = left + .1f;
        if (round) {
            float degrees = (float) Math.toDegrees(1 / radius);
            c.drawArc(Compat.rect(-radius, -radius, radius, radius), 90 - right * degrees,
                    (right - left) * degrees, false, paint);
        } else c.drawLine(left, radius, right, radius, paint);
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
        super.onDetachedFromWindow();
    }
}
