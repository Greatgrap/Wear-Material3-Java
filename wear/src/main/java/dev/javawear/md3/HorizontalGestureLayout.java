package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

/** Resolves the drag axis once, leaving ordinary taps and vertical scrolling to children. */
abstract class HorizontalGestureLayout extends FrameLayout {
    private final int slop;
    private float x, y;
    private boolean dragging, rejected;
    private VelocityTracker velocity;

    HorizontalGestureLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    abstract void beginDrag();
    abstract void drag(float dx);
    abstract void release(float speed, boolean cancel);
    boolean verticalGesture() { return false; }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            x = e.getX();
            y = e.getY();
            dragging = rejected = false;
            if (velocity == null) velocity = VelocityTracker.obtain();
            velocity.clear();
        }
        if (velocity != null) velocity.addMovement(e);
        if (action == MotionEvent.ACTION_MOVE && !dragging && !rejected) {
            float dx = verticalGesture() ? e.getY() - y : e.getX() - x;
            float dy = Math.abs(verticalGesture() ? e.getX() - x : e.getY() - y);
            if (dy > slop && dy >= Math.abs(dx)) rejected = true;
            else if (Math.abs(dx) > slop && Math.abs(dx) > dy * 1.2f) {
                int direction = dx < 0 ? 1 : -1;
                if (verticalGesture() ? canScrollVertically(direction) : canScrollHorizontally(direction)) {
                    dragging = true;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    beginDrag();
                } else rejected = true;
            }
        }
        if (dragging && action == MotionEvent.ACTION_MOVE)
            drag(verticalGesture() ? e.getY() - y : e.getX() - x);
        boolean handled = super.dispatchTouchEvent(e);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (dragging && velocity != null) {
                velocity.computeCurrentVelocity(1000);
                release(verticalGesture() ? velocity.getYVelocity() : velocity.getXVelocity(),
                        action == MotionEvent.ACTION_CANCEL);
            }
            recycle();
        }
        return handled;
    }

    private void recycle() {
        dragging = false;
        if (velocity != null) velocity.recycle();
        velocity = null;
    }

    @Override protected void onDetachedFromWindow() {
        recycle();
        super.onDetachedFromWindow();
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) { return dragging; }

    @android.annotation.SuppressLint("ClickableViewAccessibility") // Accept drags on empty space too.
    @Override public boolean onTouchEvent(MotionEvent event) { return true; }
}
