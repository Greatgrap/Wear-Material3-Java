// Adapted from AndroidX Wear Material 3 TextButton. Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.Button;

/** Circular short-label action. Use WearButton for long labels. */
public final class WearTextButton extends Button {
    public enum Variant { PLAIN, FILLED, TONAL, OUTLINED, FILLED_VARIANT }
    public enum Size {
        SMALL(48), DEFAULT(52), LARGE(60);
        final int diameter;
        Size(int dp) { diameter = dp; }
    }

    private final RoundButtonStyle round;
    private Variant variant = Variant.PLAIN;
    private int diameter;

    public WearTextButton(Context c) { this(c, null); }

    public WearTextButton(Context c, AttributeSet attrs) {
        super(c, attrs, 0);
        round = new RoundButtonStyle(this);
        setClickable(true);
        setFocusable(true);
        setGravity(Gravity.CENTER);
        setIncludeFontPadding(false);
        setAllCaps(false);
        setSingleLine(true);
        setHorizontallyScrolling(false);
        setEllipsize(android.text.TextUtils.TruncateAt.END);
        WearTheme.Font.LABEL.apply(this);
        getPaint().setSubpixelText(true);
        getPaint().setHinting(android.graphics.Paint.HINTING_OFF);
        setSize(Size.DEFAULT);
        refreshColors();
    }

    public void setSize(Size size) {
        diameter = Ui.dp(getContext(), size.diameter);
        round.size(size.diameter);
        int sp = size == Size.LARGE ? 20 : 15;
        setTextSize(sp);
        if (android.os.Build.VERSION.SDK_INT >= 21) setLetterSpacing(.4f / sp);
        int inset = Ui.dp(getContext(), 4);
        setPadding(inset, 0, inset, 0);
    }

    @Override protected void onMeasure(int width, int height) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(resolveSize(diameter, width), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(resolveSize(diameter, height), MeasureSpec.EXACTLY));
    }

    public void setVariant(Variant style) {
        variant = style;
        refreshColors();
    }

    private void refreshColors() {
        boolean clear = variant == Variant.OUTLINED || variant == Variant.PLAIN;
        int bg = variant == Variant.TONAL ? R.color.wear_surface_container
                : variant == Variant.FILLED_VARIANT ? R.color.wear_primary_container : R.color.wear_primary;
        int fg = variant == Variant.FILLED ? R.color.wear_on_primary
                : variant == Variant.FILLED_VARIANT ? R.color.wear_on_primary_container : R.color.wear_on_surface;
        round.colors(clear ? 0 : isEnabled() ? round.color(bg) : round.disabled(31), variant == Variant.OUTLINED);
        setTextColor(isEnabled() ? round.color(fg) : round.disabled(97));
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
