package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.AttributeSet;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ListView;
import android.widget.Space;

/** Recycling vertical list with edge transformations and a transient position indicator. */
public class WearList extends ListView {

    private WearGestureIndicator gesture;
    private android.graphics.Paint percentage;
    private final android.graphics.RectF badge = new android.graphics.RectF();
    private int lastTenths = -1;
    private char[] percentageText;
    private int textStart;

    /** Optional detail for very long lists where moving a row is less than one pixel. */
    public void setScrollPercentageEnabled(boolean enabled) {
        percentage = enabled ? new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) : null;
        if (enabled) {
            if (percentageText == null) percentageText = "000.0%".toCharArray();
            percentage.setTextSize(Ui.dp(getContext(), 13));
            percentage.setTextAlign(android.graphics.Paint.Align.CENTER);
        }
        invalidate();
    }

    public WearGestureIndicator getGestureIndicator() {
        if (gesture == null) {
            gesture = new WearGestureIndicator(this);
        }
        return gesture;
    }

    private final ScrollIndicator indicator = new ScrollIndicator(this);
    private final boolean round;
    private final ResponsiveTransform responsive;
    private final int extra;
    private final View footer;
    private OnScrollListener screenListener, clientListener;
    private final OnScrollListener listeners = new OnScrollListener() {
        @Override public void onScrollStateChanged(android.widget.AbsListView list, int state) {
            indicator.setScrolling(state != SCROLL_STATE_IDLE);
            if (screenListener != null) screenListener.onScrollStateChanged(list, state);
            if (clientListener != null) clientListener.onScrollStateChanged(list, state);
        }

        @Override public void onScroll(android.widget.AbsListView list, int first, int visible, int total) {
            if (screenListener != null) screenListener.onScroll(list, first, visible, total);
            if (clientListener != null) clientListener.onScroll(list, first, visible, total);
        }
    };

    void setScreenListener(OnScrollListener listener) {
        screenListener = listener;
        super.setOnScrollListener(listeners);
    }

    @Override public void setOnScrollListener(OnScrollListener listener) {
        clientListener = listener;
        super.setOnScrollListener(listeners);
    }
    private boolean transform, systemReduced, hasTransformedRows;
    private final RotaryInput rotary = new RotaryInput(this);
    private final ValueAnimator rotation = ValueAnimator.ofFloat(0, 1);
    private float pendingPixels, velocity, initialDistance, initialVelocity, hapticDistance;
    private int applied;

    public WearList(Context c) { this(c, null); }
    public WearList(Context c, AttributeSet attrs) {
        this(c, attrs, 0);
    }

    WearList(Context c, AttributeSet attrs, int overscan) {
        super(c, attrs);
        rotation.setInterpolator(new LinearInterpolator());
        rotation.setDuration(320);
        rotation.addUpdateListener(a -> advanceRotary(a.getAnimatedFraction()));
        new WearMotion(this, reduced -> {
            systemReduced = reduced;
            if (reduced) {
                finishRotary();
                indicator.reset();
            }
            invalidate();
        });
        extra = overscan;
        responsive = new ResponsiveTransform(getResources().getConfiguration().screenWidthDp);
        round = Compat.round(getResources());
        transform = round;
        setVerticalScrollBarEnabled(false);
        setDivider(new ColorDrawable(Color.TRANSPARENT));
        setDividerHeight(Ui.dp(c, 4));
        setSelector(new ColorDrawable(Color.TRANSPARENT));
        setOverScrollMode(OVER_SCROLL_NEVER);
        setItemsCanFocus(true);
        setSmoothScrollbarEnabled(true);
        int side = Ui.dp(c, (float) Math.ceil(getResources().getConfiguration().screenWidthDp * .052f));
        setPadding(side, 0, side, 0);
        addHeaderView(spacer(c, 24), null, false);
        footer = spacer(c, round ? 42 : 16);
        addFooterView(footer, null, false);
        super.setOnScrollListener(listeners);
    }

    void reserveBottom(int pixels) {
        int height = extra + (pixels == 0 ? Ui.dp(getContext(), round ? 42 : 16)
                : Math.max(0, pixels - getDividerHeight()));
        if (footer.getLayoutParams().height == height) return;
        footer.getLayoutParams().height = height;
        footer.requestLayout();
        requestLayout();
    }

    // The final adapter row precedes the footer. Use its transformed bottom,
    // excluding the overscan buffer on both sides of the visible viewport.
    int spaceAfterContent() {
        if (getCount() <= 2) return getHeight() - 2 * extra;
        int index = getCount() - 2 - getFirstVisiblePosition();
        if (index < 0) return getHeight() - 2 * extra;
        if (index >= getChildCount()) return 0;
        View last = getChildAt(index);
        if (!transform || systemReduced) return getHeight() - extra - last.getBottom();
        transformRows();
        float bottom = last.getY() + last.getPivotY() * (1 - last.getScaleY())
                + last.getHeight() * last.getScaleY();
        return Math.round(getHeight() - extra - bottom);
    }

    private View spacer(Context c, int dp) {
        Space space = new Space(c);
        space.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, extra + Ui.dp(c, dp)));
        return space;
    }

    /** Round screens scale edge rows by default. Rectangular screens opt in explicitly. */
    public void setTransformEnabled(boolean enabled) {
        if (transform == enabled) return;
        transform = enabled;
        invalidate();
    }

    @Override public boolean onGenericMotionEvent(MotionEvent e) {
        if (isEnabled() && RotaryInput.matches(e)) {
            if (gesture != null) gesture.cancel();
            float delta = rotary.pixels(e);
            if (delta == 0) return true;
            if (systemReduced) {
                Compat.scroll(this, Math.round(delta));
                return true;
            }
            if (!rotation.isStarted() && Compat.attached(this)) smoothScrollBy(0, 0);
            rotation.cancel();
            if (delta * pendingPixels < 0) pendingPixels = velocity = 0;
            initialDistance = pendingPixels + delta;
            initialVelocity = velocity;
            applied = 0;
            rotation.start();
            return true;
        }
        return super.onGenericMotionEvent(e);
    }

    // Critically damped spring, k=1500. Carry both displacement and speed across events.
    private void advanceRotary(float fraction) {
        double t = .32 * fraction, omega = Math.sqrt(1500);
        double b = omega * initialDistance - initialVelocity;
        double decay = fraction >= 1 ? 0 : Math.exp(-omega * t);
        double remaining = (initialDistance + b * t) * decay;
        velocity = (float) ((omega * remaining) - b * decay);
        int next = Math.round((float) (initialDistance - remaining));
        int delta = next - applied;
        pendingPixels = initialDistance - next;
        applied = next;
        if (delta == 0) return;
        int direction = delta > 0 ? 1 : -1;
        if (canScrollVertically(direction)) Compat.scroll(this, delta);
        if (!canScrollVertically(direction)) {
            rotary.feedback(true);
            stopRotary();
        } else {
            hapticDistance += delta;
            if (Math.abs(hapticDistance) >= 50) {
                rotary.feedback(false);
                hapticDistance %= 50;
            }
        }
    }

    void finishRotary() {
        if (rotation.isStarted()) rotation.end();
    }

    private void stopRotary() {
        rotation.cancel();
        rotary.reset();
        pendingPixels = velocity = hapticDistance = 0;
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            stopRotary();
            if (gesture != null) gesture.cancel();
        }
        return super.dispatchTouchEvent(event);
    }

    @Override protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (rotation != null && visibility != VISIBLE) stopRotary();
    }

    @Override protected void onScrollChanged(int x, int y, int oldX, int oldY) {
        super.onScrollChanged(x, y, oldX, oldY);
        if (indicator != null) indicator.show();
    }

    @Override protected void onDetachedFromWindow() {
        indicator.reset();
        stopRotary();
        super.onDetachedFromWindow();
    }

    @Override protected void dispatchDraw(Canvas c) {
        transformRows();
        super.dispatchDraw(c);
    }

    private void transformRows() {
        // Recycled children can retain transforms after switching modes. A flat list
        // that has never scaled a row needs no property writes or child traversal.
        if (!transform && !hasTransformedRows) return;
        int count = getChildCount();
        float h = getHeight() - 2f * extra;
        if (transform && !systemReduced && h > 0 && count > 0) {
            hasTransformedRows = true;
            int anchor = centerAnchor();
            View center = getChildAt(anchor);
            boolean above = center.getTop() + center.getBottom() < getHeight();
            float distance = Math.min(center.getBottom(), getHeight() - center.getTop()) - extra;
            float saved = responsive.apply(center, h, distance, 0, above);
            float shift = above ? saved : 0;
            for (int i = anchor - 1; i >= 0; i--) {
                View row = getChildAt(i);
                shift = responsive.apply(row, h, row.getBottom() - extra, shift, true);
            }
            shift = above ? 0 : saved;
            for (int i = anchor + 1; i < count; i++) {
                View row = getChildAt(i);
                shift = responsive.apply(row, h, getHeight() - extra - row.getTop(), shift, false);
            }
        } else if (hasTransformedRows) for (int i = 0; i < count; i++) {
            View v = getChildAt(i);
            v.setTranslationY(0);
            v.setScaleX(1);
            v.setScaleY(1);
            v.setAlpha(1);
        }
    }

    // Prefer the row spanning the viewport center, then the closest visual center.
    private int centerAnchor() {
        float center = getHeight() / 2f;
        float nearest = Float.MAX_VALUE;
        int best = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View row = getChildAt(i);
            float top = row.getY() + row.getPivotY() * (1 - row.getScaleY());
            float height = row.getHeight() * row.getScaleY();
            if (top < center && top + height > center) return i;
            float distance = Math.abs(top + height / 2 - center);
            if (distance < nearest) {
                nearest = distance;
                best = i;
            }
        }
        return best;
    }

    @Override public void draw(Canvas c) {
        super.draw(c);
        boolean hint = gesture != null && gesture.isShowing();
        if ((!hint && !indicator.visible()) || getChildCount() == 0) return;
        boolean up = canScrollVertically(-1), down = canScrollVertically(1);
        if (!up && !down) return;
        // Exclude overscan rows. Count partial rows using the same transformed bounds as drawing.
        float first = itemAt(extra), last = itemAt(getHeight() - extra);
        float remaining = Math.max(0, getCount() - last);
        float position = !up ? 0 : !down ? 1
                : first / Math.max(.001f, first + remaining);
        indicator.draw(c, position, (last - first) / Math.max(1, getCount()), hint ? gesture : null);
        // Share the clock slot only after ScrollAway has moved the clock offscreen.
        if (percentage != null && indicator.active() && (getFirstVisiblePosition() > 0
                || getChildAt(0).getTop() <= -Ui.dp(getContext(), 36))) {
            drawPercentage(c, position);
        }
    }

    private void drawPercentage(Canvas c, float position) {
        int tenths = Math.round(position * 1000);
        if (tenths != lastTenths) {
            lastTenths = tenths;
            // Format in place so a fast fling doesn't allocate a string per frame.
            percentageText[4] = (char) ('0' + tenths % 10);
            textStart = 3;
            int whole = tenths / 10;
            do {
                percentageText[--textStart] = (char) ('0' + whole % 10);
                whole /= 10;
            } while (whole > 0);
        }
        float x = getWidth() * .5f, y = extra + Ui.dp(getContext(), round ? 17 : 12);
        float radius = Ui.dp(getContext(), 10), half = Ui.dp(getContext(), 32);
        badge.set(x - half, y - radius, x + half, y + radius);
        percentage.setColor(0xe6000000);
        c.drawRoundRect(badge, radius, radius, percentage);
        percentage.setColor(indicator.thumbColor);
        c.drawText(percentageText, textStart, percentageText.length - textStart, x,
                y - (percentage.ascent() + percentage.descent()) / 2, percentage);
    }

    private float itemAt(float y) {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            float top = child.getY() + child.getPivotY() * (1 - child.getScaleY());
            float height = child.getHeight() * child.getScaleY();
            int index = getFirstVisiblePosition() + i;
            if (index == 0) { top += extra; height -= extra; }
            if (index == getCount() - 1) height -= extra;
            if (y <= top + height)
                return index + Ui.clamp((y - top) / Math.max(1, height));
        }
        return getFirstVisiblePosition() + getChildCount();
    }
}
