// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 TextToggleButton.kt and IconToggleButton.kt.
package dev.javawear.md3;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.CompoundButton;

/** A checkable short label or icon. Give icon-only controls a content description. */
public final class WearToggleButton extends CompoundButton {
    public enum Shape { STATIC, ANIMATED, VARIANT }
    public enum Size {
        SMALL(48, 24), DEFAULT(52, 26), LARGE(60, 32), EXTRA_LARGE(72, 36);
        final int diameter, icon;
        Size(int diameter, int icon) { this.diameter = diameter; this.icon = icon; }
    }

    private final RoundButtonStyle round;
    private Shape shape = Shape.STATIC;
    private Size size;
    private Drawable icon;
    private int diameter, iconSize;
    private int fill, ink;
    private ValueAnimator colors;

    public WearToggleButton(Context c) { this(c, null); }
    public WearToggleButton(Context c, AttributeSet attrs) {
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
        round.toggle(shape, isChecked());
        updateColors(false);
    }

    public void setSize(Size value) {
        size = value;
        diameter = Ui.dp(getContext(), size.diameter);
        round.size(size.diameter);
        setIconSizeDp(size.icon);
        int sp = size == Size.EXTRA_LARGE ? 20 : 15;
        setTextSize(sp);
        if (android.os.Build.VERSION.SDK_INT >= 21) setLetterSpacing(.4f / sp);
        int inset = Ui.dp(getContext(), 4);
        setPadding(inset, 0, inset, 0);
    }

    /** Pass zero to show the text again. */
    public void setIcon(int resource) {
        icon = resource == 0 ? null : Compat.drawable(getContext(), resource).mutate();
        if (icon != null) Compat.tint(icon, ink);
        invalidate();
    }

    public void setIconSizeDp(int dp) {
        if (dp <= 0 || dp > size.diameter) throw new IllegalArgumentException("Invalid icon size");
        iconSize = Ui.dp(getContext(), dp);
        invalidate();
    }

    public void setShape(Shape value) {
        shape = value;
        round.toggle(shape, isChecked());
    }

    public void setInsetFocusRing(boolean enabled) { round.focus(enabled); updateFill(); }
    public void setFocusRingColor(int color) { round.focusColor(color); }
    public void setReduceMotion(boolean enabled) {
        round.reduceMotion(enabled);
        if (enabled) updateColors(false);
    }

    @Override public boolean performClick() {
        if (!isEnabled()) return false;
        boolean before = isChecked();
        boolean handled = super.performClick();
        if (before != isChecked()) WearHaptics.toggle(this, isChecked());
        return handled;
    }

    @Override public void setChecked(boolean checked) {
        if (isChecked() == checked) return;
        super.setChecked(checked);
        if (round == null) return;
        round.toggle(shape, isChecked());
        updateColors(isEnabled() && round.shouldAnimate());
    }

    private void updateColors(boolean animate) {
        if (colors != null) colors.cancel();
        int bg = isEnabled() ? round.color(isChecked() ? R.color.wear_primary : R.color.wear_surface_container)
                : round.disabled(31);
        int fg = isEnabled() ? round.color(isChecked() ? R.color.wear_on_primary : R.color.wear_on_surface_variant)
                : round.disabled(97);
        if (!animate || (fill == bg && ink == fg)) {
            paint(bg, fg);
            return;
        }
        int startBg = fill, startFg = ink;
        ArgbEvaluator blend = new ArgbEvaluator();
        colors = ValueAnimator.ofFloat(0, 1).setDuration(200);
        colors.addUpdateListener(a -> {
            float f = a.getAnimatedFraction();
            paint((int) blend.evaluate(f, startBg, bg), (int) blend.evaluate(f, startFg, fg));
        });
        colors.start();
    }

    private void paint(int bg, int fg) {
        fill = bg;
        ink = fg;
        updateFill();
        setTextColor(fg);
        if (icon != null) Compat.tint(icon, fg);
        invalidate();
    }

    private void updateFill() {
        int color = fill;
        if (round.focused() && isPressed()) {
            int r = (9 * android.graphics.Color.red(fill) + android.graphics.Color.red(ink)) / 10;
            int g = (9 * android.graphics.Color.green(fill) + android.graphics.Color.green(ink)) / 10;
            int b = (9 * android.graphics.Color.blue(fill) + android.graphics.Color.blue(ink)) / 10;
            color = android.graphics.Color.rgb(r, g, b);
        }
        round.colors(color, false);
    }

    @Override protected void onMeasure(int width, int height) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(resolveSize(diameter, width), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(resolveSize(diameter, height), MeasureSpec.EXACTLY));
    }

    @Override protected void onDraw(Canvas canvas) {
        if (icon == null) super.onDraw(canvas);
        else {
            int side = Math.min(iconSize, Math.min(getWidth(), getHeight()));
            int x = (getWidth() - side + 1) / 2, y = (getHeight() - side + 1) / 2;
            icon.setBounds(x, y, x + side, y + side);
            icon.draw(canvas);
        }
        round.drawFocus(canvas);
    }

    @Override protected void onFocusChanged(boolean focused, int direction, Rect rect) {
        super.onFocusChanged(focused, direction, rect);
        if (round != null) {
            round.focusChanged();
            updateFill();
        }
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        round.reset();
    }

    @Override public void setPressed(boolean pressed) {
        boolean changed = pressed != isPressed();
        super.setPressed(pressed);
        if (round != null && changed) {
            round.pressed();
            updateFill();
        }
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (round != null) {
            round.focusChanged();
            round.reset();
            updateColors(false);
        }
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        round.reset();
        updateColors(false);
    }
}
