// Adapted from AndroidX Wear Compose Material 3, Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

/** Two layers using WearNavigator's drag, cancellation and release physics. */
public final class WearSwipeToDismissBox extends WearNavigator {
    private Runnable onDismissed;

    public WearSwipeToDismissBox(Context c) { this(c, null); }
    public WearSwipeToDismissBox(Context c, AttributeSet attrs) { super(c, attrs); }

    /** Install both layers without playing a navigation entrance. */
    public void setLayers(View background, View foreground) {
        if (background == null || foreground == null || foreground == background)
            throw new IllegalArgumentException("Two distinct views required");
        if (getChildCount() != 0) throw new IllegalStateException("Layers already set");
        if (background.getParent() != null || foreground.getParent() != null)
            throw new IllegalArgumentException("Layers already have parents");
        addView(background, -1, -1);
        background.setVisibility(INVISIBLE);
        addView(foreground, -1, -1);
    }

    public void setOnDismissed(Runnable action) { onDismissed = action; }
    public float getProgress() { return dragProgress(); }
    public boolean dismiss() { return pop(); }

    @Override protected void onPageDismissed(View page) {
        if (onDismissed != null) onDismissed.run();
    }

    @Override public boolean canScrollHorizontally(int direction) {
        return direction < 0 && getChildCount() > 1;
    }
}
