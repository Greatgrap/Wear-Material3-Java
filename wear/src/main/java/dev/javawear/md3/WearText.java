// Adapted from AndroidX Wear Compose Material 3, Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.widget.TextView;

/** TextView with the Wear type scale. Spannable text retains native Android semantics. */
public class WearText extends TextView {
    public enum Style {
        ARC_LARGE(18, 22, 0.4f, 1.6f, 599, 100),
        ARC_MEDIUM(15, 18, 0.6f, 1.4f, 599, 100),
        ARC_SMALL(14, 16, 0.6f, 1.4f, 560, 100),
        BODY_EXTRA_SMALL(10, 12, 0.2f, 0.2f, 500, 104),
        BODY_LARGE(16, 18, 0.4f, 0.4f, 450, 110),
        BODY_MEDIUM(14, 16, 0.4f, 0.4f, 450, 110),
        BODY_SMALL(12, 14, 0.4f, 0.4f, 500, 110),
        DISPLAY_LARGE(40, 44, 0.2f, 0.2f, 500, 110),
        DISPLAY_MEDIUM(30, 34, 0.2f, 0.2f, 520, 110),
        DISPLAY_SMALL(24, 26, 0.2f, 0.2f, 550, 110),
        LABEL_LARGE(20, 22, 0.4f, 0.4f, 500, 110),
        LABEL_MEDIUM(15, 18, 0.4f, 0.4f, 500, 110),
        LABEL_SMALL(13, 16, 0.4f, 0.4f, 500, 110),
        NUMERAL_EXTRA_LARGE(60, 60, 0.0f, 0.0f, 560, 110),
        NUMERAL_EXTRA_SMALL(24, 24, 0.0f, 0.0f, 550, 100),
        NUMERAL_LARGE(50, 50, 0.0f, 0.0f, 580, 110),
        NUMERAL_MEDIUM(40, 40, 0.0f, 0.0f, 580, 100),
        NUMERAL_SMALL(30, 30, 0.0f, 0.0f, 550, 100),
        TITLE_LARGE(18, 20, 0.2f, 0.2f, 500, 110),
        TITLE_MEDIUM(16, 18, 0.4f, 0.4f, 550, 110),
        TITLE_SMALL(14, 16, 0.4f, 0.4f, 550, 110);

        final int size, height, weight, width;
        final float tracking, bottomTracking;
        private Typeface cached;

        Style(int size, int height, float tracking, float bottomTracking, int weight, int width) {
            this.size = size;
            this.height = height;
            this.tracking = tracking;
            this.bottomTracking = bottomTracking;
            this.weight = weight;
            this.width = width;
        }

        Typeface face(Context c) {
            Typeface override = WearTheme.typeface(c);
            if (override != null) return override;
            if (cached == null && Build.VERSION.SDK_INT >= 26)
                cached = new Typeface.Builder(c.getAssets(), "javawear/wear_flex.ttf")
                        .setFontVariationSettings("'wght' " + weight + ", 'wdth' " + width)
                        .setFallback("sans-serif").build();
            if (cached == null) cached = Typeface.create(weight < 500 ? "sans-serif" : "sans-serif-medium", Typeface.NORMAL);
            return cached;
        }
    }

    public WearText(Context c) { this(c, null); }
    public WearText(Context c, AttributeSet attrs) {
        super(c, attrs);
        setIncludeFontPadding(false);
        setTextColor(WearTheme.color(c, R.color.wear_on_background));
        setTextStyle(WearTheme.textStyle(c));
    }

    public WearText(Context c, CharSequence text, Style style) {
        this(c);
        setTextStyle(style);
        setText(text);
    }

    public void setTextStyle(Style style) {
        setTypeface(style.face(getContext()));
        setTextSize(TypedValue.COMPLEX_UNIT_SP, style.size);
        if (Build.VERSION.SDK_INT >= 21) setLetterSpacing(style.tracking / style.size);
        int height = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,
                style.height, getResources().getDisplayMetrics()));
        setLineSpacing(height - getPaint().getFontMetricsInt(null), 1);
    }

    public void setLineLimit(int lines, boolean ellipsis) {
        if (lines < 1) throw new IllegalArgumentException("Expected at least one line");
        setMaxLines(lines);
        setEllipsize(ellipsis ? TextUtils.TruncateAt.END : null);
    }
}
