package dev.javawear.md3;

import android.content.Context;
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
    private final RoundButtonStyle round;
    private Variant variant = Variant.FILLED;
    private Size size;
    private Integer tint;

    public IconButton(Context c) { this(c, null); }
    public IconButton(Context c, AttributeSet attrs) {
        super(c, attrs);
        round = new RoundButtonStyle(this);
        setScaleType(ScaleType.FIT_CENTER);
        setSize(Size.DEFAULT);
        refreshColors();
    }

    public void setSize(Size size) {
        this.size = size;
        round.size(size.diameter);
        setIconSizeDp(size.icon);
    }

    public void setIconSizeDp(int dp) {
        if (dp <= 0 || dp > size.diameter) throw new IllegalArgumentException("Invalid icon size");
        int room = Ui.dp(getContext(), Math.max(48, size.diameter)) - Ui.dp(getContext(), dp);
        int pad = (room + 1) / 2;
        setPadding(pad, pad, room - pad, room - pad);
    }

    public void setIconColor(Integer color) {
        tint = color;
        refreshColors();
    }

    public void setTonal(boolean tonal) { setVariant(tonal ? Variant.TONAL : Variant.FILLED); }

    public void setVariant(Variant style) {
        variant = style;
        refreshColors();
    }

    void useStepperStyle() {
        // Preserve the 24dp icon when 12dp rounds to a half pixel.
        int space = Ui.dp(getContext(), 48) - Ui.dp(getContext(), 24);
        int end = space / 2;
        setPadding(space - end, space - end, end, end);
        setVariant(Variant.FILLED_VARIANT);
        setIconColor(round.color(R.color.wear_primary));
    }

    private void refreshColors() {
        boolean clear = variant == Variant.PLAIN || variant == Variant.OUTLINED;
        int fill = variant == Variant.FILLED_VARIANT ? R.color.wear_primary_container
                : variant == Variant.TONAL ? R.color.wear_surface_container : R.color.wear_primary;
        int icon = variant == Variant.FILLED_VARIANT ? R.color.wear_on_primary_container
                : clear || variant == Variant.TONAL ? R.color.wear_primary : R.color.wear_on_primary;
        round.colors(clear ? 0 : !isEnabled() ? round.disabled(31) : round.color(fill), variant == Variant.OUTLINED);
        setColorFilter(!isEnabled() ? round.disabled(97) : tint == null ? round.color(icon) : tint,
                android.graphics.PorterDuff.Mode.SRC_IN);
    }

    public void setShapeAnimationEnabled(boolean enabled) { round.animate(enabled); }
    public void setReduceMotion(boolean enabled) { round.reduceMotion(enabled); }
    public void setInsetFocusRing(boolean enabled) {
        round.focus(enabled);
        refreshColors();
    }
    public void setFocusRingColor(int color) { round.focusColor(color); }

    @Override protected void onFocusChanged(boolean focused, int direction, android.graphics.Rect rect) {
        super.onFocusChanged(focused, direction, rect);
        if (round != null) {
            round.focusChanged();
            refreshColors();
        }
    }

    @Override protected void onDraw(android.graphics.Canvas canvas) {
        super.onDraw(canvas);
        round.drawFocus(canvas);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        round.reset();
    }

    @Override public void setPressed(boolean pressed) {
        boolean changed = pressed != isPressed();
        super.setPressed(pressed);
        if (round != null && changed) round.pressed();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        round.reset();
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (round != null) {
            round.focusChanged();
            round.reset();
            refreshColors();
        }
    }
}
