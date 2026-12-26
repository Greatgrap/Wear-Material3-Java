// Adapted from AndroidX Wear Compose Material 3 and Material Core Icon.kt, Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.widget.ImageView;

/** A fitted icon. Supply a content description for meaningful icons, null for decoration. */
public final class WearIcon extends ImageView {
    public WearIcon(Context context) { this(context, null); }
    public WearIcon(Context context, AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.FIT_CENTER);
        setTintColor(WearTheme.color(context, R.color.wear_on_background));
    }

    public WearIcon(Context context, int resource, CharSequence description) {
        this(context);
        setImageResource(resource);
        setContentDescription(description);
    }

    /** Call clearColorFilter() to preserve the original colors. */
    public void setTintColor(int color) { setColorFilter(color, PorterDuff.Mode.SRC_IN); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        Drawable d = getDrawable();
        if (d != null && d.getIntrinsicWidth() > 0 && d.getIntrinsicHeight() > 0) return;
        int size = Ui.dp(getContext(), 24);
        setMeasuredDimension(resolveSize(Math.max(getSuggestedMinimumWidth(),
                        size + getPaddingLeft() + getPaddingRight()), widthSpec),
                resolveSize(Math.max(getSuggestedMinimumHeight(),
                        size + getPaddingTop() + getPaddingBottom()), heightSpec));
    }
}
