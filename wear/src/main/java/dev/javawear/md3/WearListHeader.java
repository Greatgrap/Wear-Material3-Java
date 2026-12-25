// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 ListHeader.kt and ListSubHeaderTokens.kt.
package dev.javawear.md3;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.TextView;

/** A centered page heading or start-aligned section heading for a scrolling list. */
public final class WearListHeader extends TextView {
    private Drawable leading;

    public WearListHeader(Context context) { this(context, null); }

    public WearListHeader(Context context, AttributeSet attrs) {
        super(context, attrs);
        setIncludeFontPadding(false);
        setMaxLines(3);
        setEllipsize(TextUtils.TruncateAt.END);
        setMinHeight(Ui.dp(context, 48));
        WearTheme.Font.TITLE.apply(this);
        getPaint().setSubpixelText(true);
        getPaint().setHinting(Paint.HINTING_OFF);
        if (Build.VERSION.SDK_INT >= 28) setAccessibilityHeading(true);
        setSubHeader(false);
    }

    public WearListHeader setSubHeader(boolean section) {
        Context c = getContext();
        int size = section ? 14 : 16;
        float pixels = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
                size, getResources().getDisplayMetrics());
        // Keep whole-pixel glyph metrics without losing the fractional sp advance.
        int rasterSize = Math.max(1, Math.round(pixels));
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, rasterSize);
        setTextScaleX(pixels / rasterSize);
        if (Build.VERSION.SDK_INT >= 21) setLetterSpacing(.4f / size);
        setTextColor(WearTheme.color(c, section ? R.color.wear_on_surface : R.color.wear_on_background));
        if (leading != null) Compat.tint(leading, getCurrentTextColor());
        setGravity(section ? Gravity.START | Gravity.CENTER_VERTICAL : Gravity.CENTER);
        if (Build.VERSION.SDK_INT >= 17)
            setTextAlignment(section ? TEXT_ALIGNMENT_VIEW_START : TEXT_ALIGNMENT_CENTER);
        int side = Ui.dp(c, 14);
        setPadding(side, Ui.dp(c, 16), side, Ui.dp(c, section ? 8 : 12));
        return this;
    }

    @Override protected void onDraw(android.graphics.Canvas canvas) {
        // TextView includes half the tracking before the first glyph. Align the
        // visible label with the content edge, keeping relative icon bounds intact.
        if (Build.VERSION.SDK_INT < 21 || leading != null || Compat.rtl(this)) {
            super.onDraw(canvas);
            return;
        }
        int save = canvas.save();
        canvas.translate(-getLetterSpacing() * getTextSize() / 2, 0);
        super.onDraw(canvas);
        canvas.restoreToCount(save);
    }

    /** The icon follows the layout direction. Pass 0 to remove it and its gap. */
    public WearListHeader setIcon(int resource) {
        Drawable icon = null;
        if (resource != 0) {
            icon = Compat.drawable(getContext(), resource).mutate();
            Compat.tint(icon, getCurrentTextColor());
            int size = Ui.dp(getContext(), 24);
            icon.setBounds(0, 0, size, size);
        }
        leading = icon;
        setCompoundDrawablePadding(icon == null ? 0 : Ui.dp(getContext(), 6));
        if (Build.VERSION.SDK_INT >= 17) setCompoundDrawablesRelative(icon, null, null, null);
        else setCompoundDrawables(icon, null, null, null);
        return this;
    }
}
