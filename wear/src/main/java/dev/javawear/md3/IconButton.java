package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.AttributeSet;
import android.widget.ImageButton;

/** Circular action with a 52dp default container. Set a content description. */
public class IconButton extends ImageButton {
    public enum Variant { FILLED, TONAL, OUTLINED, PLAIN, FILLED_VARIANT }
    public enum Size {
        EXTRA_SMALL(32, 24), SMALL(48, 24), DEFAULT(52, 26), LARGE(60, 32);
        final int diameter, icon;
        Size(int diameter, int icon) { this.diameter = diameter; this.icon = icon; }
    }
    private final GradientDrawable background = new GradientDrawable();
    private final float smallRadius;
    private ValueAnimator corners;
    private float radius;
    private boolean animated = true;
    private boolean stepper;
    private Variant variant = Variant.FILLED;
    private int inset;

    public IconButton(Context c) { this(c, null); }
    public IconButton(Context c, AttributeSet attrs) {
        super(c, attrs);
        setScaleType(ScaleType.FIT_CENTER);
        smallRadius = Ui.dp(c, 8);
        setSize(Size.DEFAULT);
        setTonal(false);
    }

    public void setSize(Size size) {
        int target = Math.max(48, size.diameter);
        int extent = Ui.dp(getContext(), target);
        inset = Ui.dp(getContext(), (target - size.diameter) / 2f);
        setMinimumHeight(extent);
        setMinimumWidth(extent);
        setRadius(extent / 2f - inset);
        RippleDrawable ripple = new RippleDrawable(ColorStateList.valueOf(0x44ffffff), background, null);
        setBackground(inset == 0 ? ripple : new android.graphics.drawable.InsetDrawable(ripple, inset));
        int pad = Ui.dp(getContext(), (target - size.icon) / 2f);
        setPadding(pad, pad, pad, pad);
        requestLayout();
    }

    public void setTonal(boolean tonal) {
        setVariant(tonal ? Variant.TONAL : Variant.FILLED);
    }

    public void setVariant(Variant style) {
        variant = style;
        refreshColors();
    }

    void useStepperStyle() {
        stepper = true;
        int padding = Ui.dp(getContext(), 12);
        setPadding(padding, padding, padding, padding);
        setBackground(background);
        refreshColors();
    }

    private void refreshColors() {
        int disabled = WearTheme.color(getContext(), R.color.wear_on_surface) & 0xffffff;
        boolean clear = variant == Variant.PLAIN || variant == Variant.OUTLINED;
        int fill = stepper || variant == Variant.FILLED_VARIANT ? R.color.wear_primary_container
                : variant == Variant.TONAL ? R.color.wear_surface_container : R.color.wear_primary;
        int icon = stepper || clear || variant == Variant.TONAL ? R.color.wear_primary
                : variant == Variant.FILLED_VARIANT ? R.color.wear_on_primary_container : R.color.wear_on_primary;
        background.setColor(clear ? 0 : !isEnabled() ? disabled | 0x1f000000 : WearTheme.color(getContext(), fill));
        background.setStroke(variant == Variant.OUTLINED ? Ui.dp(getContext(), 1) : 0,
                isEnabled() ? WearTheme.color(getContext(), R.color.wear_outline) : disabled | 0x33000000);
        setColorFilter(!isEnabled() ? disabled | 0x61000000 : WearTheme.color(getContext(), icon));
    }

    public void setShapeAnimationEnabled(boolean enabled) {
        animated = enabled;
        resetShape();
    }

    private void setRadius(float value) {
        radius = value;
        background.setCornerRadius(value);
    }

    private float fullRadius() { return Math.max(0, Math.min(getWidth(), getHeight()) / 2f - inset); }

    private void resetShape() {
        if (corners != null) corners.cancel();
        setRadius(animated && isPressed() ? smallRadius : fullRadius());
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        resetShape();
    }

    @Override public void setPressed(boolean pressed) {
        boolean changed = pressed != isPressed();
        super.setPressed(pressed);
        if (!changed || !animated || !isLaidOut()) return;
        if (corners != null) corners.cancel();
        corners = ValueAnimator.ofFloat(radius, pressed ? smallRadius : fullRadius());
        corners.setDuration(300);
        corners.setInterpolator(IconButton::fastSpatial);
        corners.addUpdateListener(a -> setRadius((float) a.getAnimatedValue()));
        corners.start();
    }

    // Unit-mass damped spring, Wear Expressive fast spatial: k=800, damping ratio=.7.
    private static float fastSpatial(float fraction) {
        if (fraction >= 1) return 1;
        double time = fraction * .3;
        double decay = .7 * Math.sqrt(800);
        double angular = Math.sqrt(800 - decay * decay);
        return (float) (1 - Math.exp(-decay * time) * (Math.cos(angular * time)
                + decay / angular * Math.sin(angular * time)));
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        resetShape();
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (background != null) refreshColors();
    }
}
