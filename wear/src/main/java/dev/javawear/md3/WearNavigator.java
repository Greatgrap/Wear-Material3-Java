// Copyright 2023, 2024 The Android Open Source Project, Apache-2.0.
// Squeeze, slide and scrims adapted from Wear Foundation BasicSwipeToDismissBox.
package dev.javawear.md3;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Bundle;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;

/** Page stack with interactive left-to-right dismissal and cancelled-gesture recovery. */
public class WearNavigator extends FrameLayout {
    private final int slop;
    private final int flingSpeed, backgroundColor;
    private final boolean round;
    private final Path circle = new Path();
    private final Paint scrim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress, slide, flash;
    private boolean reduceMotion, systemReduced;

    public void setReduceMotion(boolean enabled) {
        reduceMotion = enabled;
        if (enabled || systemReduced) {
            completeEntrance();
            if (transition != null) transition.end();
        }
    }
    private ValueAnimator transition;
    private final android.view.animation.Interpolator enterEasing = Compat.curve(.4f, 0, .2f, 1);
    private final Path enterCircle = new Path();
    private final ValueAnimator entrance = ValueAnimator.ofFloat(0, 1);
    private View entering;
    private float downX, downY;
    private int pointer = -1;
    private boolean vertical, settling;
    private VelocityTracker velocity;
    private Runnable onRootDismiss;
    private boolean swipeEnabled = true;
    private int backScrim, frontScrim;

    public void setSwipeEnabled(boolean enabled) {
        swipeEnabled = enabled;
        if (!enabled && velocity != null) finish(false);
    }

    public void setScrimColors(int background, int content) {
        backScrim = background;
        frontScrim = content;
        invalidate();
    }

    protected void onPageDismissed(View page) {}

    float dragProgress() { return progress; }
    View activePage() { return top(); }
    private boolean dismissing;
    private PageFactory factory;

    /** Rebuild views and listeners from a stable name and page-local state. */
    public interface PageFactory { View create(String route, Bundle state); }

    public void setPageFactory(PageFactory factory) { this.factory = factory; }

    public void navigate(String route) { navigate(route, new Bundle()); }

    public void navigate(String route, Bundle arguments) {
        navigate(route, arguments, true);
    }

    /** Choose the entrance for this destination without changing swipe-back behavior. */
    public void navigate(String route, Bundle arguments, boolean animateEntrance) {
        if (settling || velocity != null) return;
        View page = createPage(route, new Bundle(arguments));
        if (page == null) throw new IllegalArgumentException("Unknown page " + route);
        push(page, animateEntrance);
    }

    private View createPage(String route, Bundle state) {
        if (factory == null) throw new IllegalStateException("Call setPageFactory first");
        View page = factory.create(route, state);
        if (page != null) {
            Bundle entry = new Bundle();
            entry.putString("route", route);
            entry.putBundle("state", state);
            page.setTag(R.id.wear_route, entry);
        }
        return page;
    }

    /** Save the named prefix only. Anonymous push(View) pages are transient. */
    public Bundle saveStack() {
        Bundle stack = new Bundle();
        int count = getChildCount() - (dismissing ? 1 : 0);
        for (int i = 0; i < count; i++) {
            View page = getChildAt(i);
            Bundle entry = (Bundle) page.getTag(R.id.wear_route);
            if (entry == null) break;
            Bundle snapshot = new Bundle(entry);
            snapshot.putBundle("state", new Bundle(entry.getBundle("state")));
            saveViewport(page, snapshot);
            if (page instanceof WearPickerGroup)
                snapshot.putBundle("wheels", ((WearPickerGroup) page).saveSelection());
            if (page instanceof WearPicker)
                snapshot.putInt("value", ((WearPicker) page).getValue());
            stack.putBundle(Integer.toString(i), snapshot);
        }
        return stack;
    }

    private static void saveViewport(View page, Bundle state) {
        if (page instanceof WearAppScaffold) page = ((WearAppScaffold) page).getContent();
        if (page instanceof WearPagerScaffold) page = ((WearPagerScaffold) page).getPager();
        if (page instanceof WearScreen) {
            state.putParcelable("list", ((WearScreen) page).getList().onSaveInstanceState());
        } else if (page instanceof WearScreenScaffold) {
            state.putInt("offset", ((WearScreenScaffold) page).savedOffset());
        } else if (page instanceof WearPager) {
            WearPager pager = (WearPager) page;
            state.putInt("page", pager.getCurrentPage());
            for (int i = 0; i < pager.getChildCount(); i++) {
                Bundle child = new Bundle();
                saveViewport(pager.getChildAt(i), child);
                if (!child.isEmpty()) state.putBundle("viewport:" + i, child);
            }
        }
    }

    @SuppressWarnings("deprecation")
    private static void restoreViewport(View page, Bundle state) {
        if (page instanceof WearAppScaffold) page = ((WearAppScaffold) page).getContent();
        if (page instanceof WearPagerScaffold) page = ((WearPagerScaffold) page).getPager();
        if (page instanceof WearScreen && state.containsKey("list")) {
            ((WearScreen) page).getList().onRestoreInstanceState(state.getParcelable("list"));
        } else if (page instanceof WearScreenScaffold && state.containsKey("offset")) {
            ((WearScreenScaffold) page).restoreOffset(state.getInt("offset"));
        } else if (page instanceof WearPager) {
            WearPager pager = (WearPager) page;
            for (int i = 0; i < pager.getChildCount(); i++) {
                Bundle child = state.getBundle("viewport:" + i);
                if (child != null) restoreViewport(pager.getChildAt(i), child);
            }
            if (pager.getChildCount() > 0 && state.containsKey("page"))
                pager.setCurrentPage(Math.max(0, Math.min(state.getInt("page"), pager.getChildCount() - 1)), false);
        }
    }

    /** Restore before the first layout, without replaying navigation or click callbacks. */
    @SuppressWarnings("deprecation")
    public boolean restoreStack(Bundle stack) {
        if (getChildCount() != 0) throw new IllegalStateException("Restore into an empty navigator");
        if (stack == null) return false;
        for (int i = 0; i < stack.size(); i++) {
            Bundle entry = stack.getBundle(Integer.toString(i));
            if (entry == null || entry.getBundle("state") == null || entry.getString("route") == null) break;
            View page = createPage(entry.getString("route"), new Bundle(entry.getBundle("state")));
            if (page == null) break;
            restoreViewport(page, entry);
            if (page instanceof WearPickerGroup && entry.containsKey("wheels"))
                ((WearPickerGroup) page).restoreSelection(entry.getBundle("wheels"));
            if (page instanceof WearPicker && entry.containsKey("value"))
                ((WearPicker) page).setValue(entry.getInt("value"));
            if (top() != null) top().setVisibility(INVISIBLE);
            addView(page, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        }
        if (top() != null) top().requestFocus();
        return getChildCount() > 0;
    }

    public void setOnRootDismiss(Runnable action) { onRootDismiss = action; }

    public WearNavigator(Context c) { this(c, null); }
    public WearNavigator(Context c, AttributeSet attrs) {
        super(c, attrs);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        flingSpeed = Ui.dp(c, 800);
        round = Compat.round(getResources());
        backgroundColor = WearTheme.color(c, R.color.wear_background);
        setBackgroundColor(backgroundColor);
        backScrim = frontScrim = backgroundColor;
        entrance.setDuration(400);
        entrance.setInterpolator(new LinearInterpolator());
        entrance.addUpdateListener(a -> applyEntrance(a.getAnimatedFraction()));
        entrance.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) { finishEntrance(); }
        });
        new WearMotion(this, reduced -> {
            systemReduced = reduced;
            setReduceMotion(reduceMotion);
        });
    }

    private View top() { return getChildAt(getChildCount() - 1); }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (RotaryInput.matches(event) && top() != null)
            return settling || velocity != null || top().dispatchGenericMotionEvent(event);
        return super.dispatchGenericMotionEvent(event);
    }
    private View previous() { return getChildCount() < 2 ? null : getChildAt(getChildCount() - 2); }

    public void push(View page) { push(page, true); }

    private void push(View page, boolean animateEntrance) {
        if (settling || velocity != null) return;
        completeEntrance();
        // Leave the old screen underneath until the incoming page completely covers it.
        addView(page, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        if (getChildCount() > 1) {
            entering = page;
            if (!animateEntrance || reduceMotion || systemReduced || (android.os.Build.VERSION.SDK_INT >= 26
                    && !ValueAnimator.areAnimatorsEnabled())) finishEntrance();
            else applyEntrance(0);
        }
        page.requestFocus();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (entering == null || entrance.isStarted() || !Compat.attached(this)) return;
        // Start only after the new screen has its real bounds, not during construction.
        entrance.start();
    }

    // BasicSwipeToDismissBoxNavHost uses different windows for scale and opacity.
    private void applyEntrance(float fraction) {
        flash = .07f * (1 - enterEasing.getInterpolation(Ui.clamp((fraction - .25f) / .75f)));
        float scale = .75f + .25f * enterEasing.getInterpolation(Ui.clamp(fraction / .75f));
        entering.setScaleX(scale);
        entering.setScaleY(scale);
        entering.setAlpha(.1f + .9f * enterEasing.getInterpolation(Ui.clamp(fraction / .25f)));
        invalidate();
    }

    private void completeEntrance() {
        if (entrance.isStarted()) entrance.cancel();
        finishEntrance();
    }

    private void finishEntrance() {
        if (entering == null) return;
        applyEntrance(1);
        entering = null;
        if (previous() != null) previous().setVisibility(INVISIBLE);
    }

    public boolean pop() {
        if (getChildCount() < 2) return false;
        if (!settling) finish(true);
        return true;
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        circle.reset();
        circle.addCircle(w / 2f, h / 2f, Math.min(w, h) / 2f, Path.Direction.CW);
    }

    @Override protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        if (child == entering) {
            int save = canvas.save();
            float w = getWidth() / 2f, h = getHeight() / 2f, scale = child.getScaleX();
            if (round) {
                enterCircle.reset();
                enterCircle.addCircle(w, h, Math.min(w, h) * scale, Path.Direction.CW);
                canvas.clipPath(enterCircle);
            } else canvas.clipRect(w*(1-scale), h*(1-scale), w*(1+scale), h*(1+scale));
            boolean result = super.drawChild(canvas, child, drawingTime);
            canvas.drawARGB(Math.round(255 * flash * child.getAlpha()), 255, 255, 255);
            canvas.restoreToCount(save);
            return result;
        }
        if (progress <= 0) return super.drawChild(canvas, child, drawingTime);
        if (child != top()) {
            boolean result = super.drawChild(canvas, child, drawingTime);
            if (child == previous()) {
                scrim.setColor(backScrim);
                scrim.setAlpha(Math.round((backScrim >>> 24) * .5f * (1 - progress)));
                canvas.drawRect(0, 0, getWidth(), getHeight(), scrim);
            }
            return result;
        }
        // During the drag the right edge stays pinned. Slide only after committing.
        float scale = 1 - .3f * progress;
        float squeeze = (1 - scale) * getWidth() / 2;
        int save = canvas.save();
        canvas.translate(squeeze + (getWidth() - squeeze) * slide, 0);
        canvas.scale(scale, scale, getWidth() / 2f, getHeight() / 2f);
        if (round) canvas.clipPath(circle);
        scrim.setColor(backgroundColor);
        canvas.drawRect(0, 0, getWidth(), getHeight(), scrim);
        boolean result = super.drawChild(canvas, child, drawingTime);
        scrim.setColor(frontScrim);
        scrim.setAlpha(Math.round((frontScrim >>> 24) * Math.min(.3f, progress / 2)));
        canvas.drawRect(0, 0, getWidth(), getHeight(), scrim);
        canvas.restoreToCount(save);
        return result;
    }

    private void prepare() {
        completeEntrance();
        View page = top();
        page.animate().cancel();
        page.setScaleX(1);
        page.setScaleY(1);
        page.setAlpha(1);
        if (previous() != null) previous().setVisibility(VISIBLE);
    }

    private void finish(boolean dismiss) {
        recycleTracker();
        dismissing = dismiss && previous() != null;
        settling = true;
        prepare();
        View page = top(), back = previous();
        float start = progress;
        // If released beyond 70%, interpolate from the actual squeeze to avoid a jump.
        float slideStart = Math.max(.7f, start);
        transition = ValueAnimator.ofFloat(0, 1);
        transition.setDuration(reduceMotion || systemReduced ? 0 : 200);
        transition.setInterpolator(Compat.curve(0, 0, .2f, 1));
        transition.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            progress = start + ((dismiss ? 1 : 0) - start) * t;
            slide = !dismiss ? 0 : slideStart == 1 ? t
                    : Ui.clamp((progress - slideStart) / (1 - slideStart));
            invalidate();
        });
        transition.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (transition != animation) return;
                transition = null;
                dismissing = false;
                progress = slide = 0;
                settling = false;
                if (dismiss && back == null) {
                    if (onRootDismiss != null) onRootDismiss.run();
                } else if (dismiss) {
                    removeView(page);
                    back.requestFocus();
                    onPageDismissed(page);
                } else if (back != null) back.setVisibility(INVISIBLE);
                invalidate();
            }
        });
        transition.start();
        if ((reduceMotion || systemReduced) && transition != null) transition.end();
    }

    private void recycleTracker() {
        pointer = -1;
        if (velocity != null) velocity.recycle();
        velocity = null;
    }

    @Override protected void onDetachedFromWindow() {
        completeEntrance();
        recycleTracker();
        ValueAnimator pending = transition;
        transition = null;
        if (pending != null) pending.cancel();
        dismissing = false;
        progress = slide = 0;
        settling = false;
        if (previous() != null) previous().setVisibility(INVISIBLE);
        super.onDetachedFromWindow();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        // Track handoff both before and after a child relinquishes the gesture.
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) pointer = -1;
        if (action == MotionEvent.ACTION_POINTER_UP && e.getPointerId(e.getActionIndex()) == pointer) {
            int old = e.getActionIndex();
            int next = old == 0 ? 1 : 0;
            downX += e.getX(next) - e.getX(old);
            downY += e.getY(next) - e.getY(old);
            pointer = e.getPointerId(next);
            if (velocity != null) velocity.clear();
        }
        boolean handled = super.dispatchTouchEvent(e);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) pointer = -1;
        return handled;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (settling) return true;
        if (!swipeEnabled || getChildCount() == 0 || (getChildCount() == 1 && onRootDismiss == null)) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                completeEntrance();
                pointer = e.getPointerId(0);
                downX = e.getX();
                downY = e.getY();
                vertical = downX > getWidth() * .12f && handlesRightDrag(top(), downX, downY);
                break;
            case MotionEvent.ACTION_MOVE:
                int index = e.findPointerIndex(pointer);
                if (index < 0) return false;
                float dx = e.getX(index) - downX, dy = Math.abs(e.getY(index) - downY);
                if (dy > slop && dy > dx) vertical = true;
                if (!vertical && dx > slop && dx > dy * 1.3f) {
                    prepare();
                    velocity = VelocityTracker.obtain();
                    velocity.addMovement(e);
                    progress = Ui.clamp((dx - slop) / Math.max(1, getWidth()));
                    invalidate();
                    return true;
                }
                break;
        }
        return false;
    }

    private boolean handlesRightDrag(View view, float x, float y) {
        if (view instanceof android.widget.SeekBar || view.canScrollHorizontally(-1)) return true;
        if (!(view instanceof android.view.ViewGroup)) return false;
        android.view.ViewGroup group = (android.view.ViewGroup) view;
        x += group.getScrollX();
        y += group.getScrollY();
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != VISIBLE) continue;
            float sx = child.getScaleX(), sy = child.getScaleY();
            if (sx == 0 || sy == 0) continue;
            float localX = x - child.getX(), localY = y - child.getY();
            if (sx != 1) localX = (localX - child.getPivotX()) / sx + child.getPivotX();
            if (sy != 1) localY = (localY - child.getPivotY()) / sy + child.getPivotY();
            if (localX >= 0 && localY >= 0 &&
                    localX < child.getWidth() && localY < child.getHeight() &&
                    handlesRightDrag(child, localX, localY)) return true;
        }
        return false;
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility") // Drag only; taps go to children.
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (settling) return true;
        if (!swipeEnabled) return false;
        if (velocity == null) {
            // A non-clickable page may not have accepted DOWN; track its empty space too.
            if (e.getActionMasked() == MotionEvent.ACTION_MOVE) onInterceptTouchEvent(e);
            return getChildCount() > 1 || onRootDismiss != null;
        }
        velocity.addMovement(e);
        int index = e.findPointerIndex(pointer);
        if (index < 0 || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            finish(false);
            return true;
        }
        float fraction = Ui.clamp((e.getX(index) - downX - slop) / Math.max(1, getWidth()));
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                progress = fraction;
                invalidate();
                break;
            case MotionEvent.ACTION_UP:
                velocity.computeCurrentVelocity(1000);
                float speed = velocity.getXVelocity(pointer);
                finish(speed >= flingSpeed || (fraction >= .5f && speed > -flingSpeed));
                break;
        }
        return true;
    }
}
