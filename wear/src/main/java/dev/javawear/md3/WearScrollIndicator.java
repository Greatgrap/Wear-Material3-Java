package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.ScrollView;

/** Persistent, non-interactive overlay for a vertical viewport. Use match_parent on both axes. */
public final class WearScrollIndicator extends View {
    private final ScrollIndicator renderer = new ScrollIndicator(this);
    private ScrollView source;
    private boolean reversed;
    private RotaryInput rotary;
    private float remainder;
    private float position, fraction = 1;
    private final ViewTreeObserver.OnPreDrawListener sample = () -> {
        readViewport();
        return true;
    };

    public WearScrollIndicator(Context c) { this(c, null); }
    public WearScrollIndicator(Context c, AttributeSet attrs) {
        super(c, attrs);
        if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Follow a ScrollView in the same window, without taking over its listeners. */
    public void bind(ScrollView view) {
        if (source == view) {
            if (view == null) update(0, 1);
            return;
        }
        resetRotary();
        if (Compat.attached(this)) stopSampling();
        source = view;
        if (view == null) update(0, 1);
        else if (Compat.attached(this)) startSampling();
    }

    /** Forward rotary events from the page without requiring focus on an overlay or its source. */
    public boolean handleRotaryEvent(MotionEvent event) {
        if (source == null || !source.isEnabled() || !RotaryInput.matches(event)) return false;
        if (rotary == null) rotary = new RotaryInput(source);
        float delta = rotary.pixels(event);
        if (delta * remainder < 0) remainder = 0;
        remainder += delta;
        int pixels = (int) remainder;
        remainder -= pixels;
        if (pixels != 0) {
            int before = source.getScrollY();
            source.scrollBy(0, pixels);
            if (source.getScrollY() == before) rotary.feedback(true);
        }
        return true;
    }

    private void resetRotary() {
        rotary = null;
        remainder = 0;
    }

    /** Switch to manual updates. Position spans the scrollable range, fraction is viewport/content. */
    public void setScroll(float position, float fraction) {
        if (Float.isNaN(position) || Float.isNaN(fraction)) throw new IllegalArgumentException("Invalid scroll state");
        if (source != null) bind(null);
        update(Ui.clamp(position), Ui.clamp(fraction));
    }

    private void update(float nextPosition, float nextFraction) {
        if (position == nextPosition && fraction == nextFraction) return;
        position = nextPosition;
        fraction = nextFraction;
        invalidate();
    }

    private void readViewport() {
        if (source == null) return;
        int viewport = source.getHeight() - source.getPaddingTop() - source.getPaddingBottom();
        int content = source.getChildCount() == 0 ? 0 : source.getChildAt(0).getHeight();
        if (viewport <= 0 || content <= viewport || !source.isShown() || source.getWindowToken() != getWindowToken()) update(0, 1);
        else update(Ui.clamp(source.getScrollY() / (float) (content - viewport)), viewport / (float) content);
    }

    private void startSampling() {
        if (source == null) return;
        getViewTreeObserver().addOnPreDrawListener(sample);
        readViewport();
    }

    private void stopSampling() {
        if (source != null && getViewTreeObserver().isAlive())
            getViewTreeObserver().removeOnPreDrawListener(sample);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startSampling();
    }

    @Override protected void onDetachedFromWindow() {
        stopSampling();
        resetRotary();
        super.onDetachedFromWindow();
    }

    public void setReverseDirection(boolean value) { reversed = value; invalidate(); }

    public void setColors(int thumb, int track) {
        renderer.thumbColor = thumb;
        renderer.trackColor = track;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (fraction < 1) renderer.render(canvas, reversed ? 1 - position : position, fraction, null, 1);
    }
}
