package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

/** Non-interactive full-screen page overlay. Position is in pages, starting at zero. */
public final class WearPageIndicator extends View {
    private final PageDots dots;
    private int count;
    private float position;
    private boolean vertical;

    public WearPageIndicator(Context c) { this(c, null); }
    public WearPageIndicator(Context c, AttributeSet attrs) {
        super(c, attrs);
        dots = new PageDots(this);
        if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Supply fractional page positions during a drag, e.g. 1.5 between pages two and three. */
    public void setPages(int count, float position) {
        if (count < 0 || Float.isNaN(position)) throw new IllegalArgumentException("Invalid page state");
        float next = Math.max(0, Math.min(count - 1, position));
        if (this.count == count && this.position == next) return;
        this.count = count;
        this.position = next;
        invalidate();
    }

    public void setVertical(boolean value) {
        if (vertical == value) return;
        vertical = value;
        invalidate();
    }

    public void setColors(int selected, int unselected, int background) {
        dots.selectedColor = selected;
        dots.unselectedColor = unselected;
        dots.background = background;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        dots.draw(canvas, vertical, count, position);
    }
}
