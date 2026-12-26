// System color mappings adapted from Wear Material3 1.8.0-beta01 DynamicColorScheme.
// Copyright 2024 The Android Open Source Project, Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.os.Build;
import android.provider.Settings;
import android.util.SparseIntArray;
import android.widget.TextView;
import java.util.WeakHashMap;

/** UI-thread theme helpers. A dynamic palette belongs to the calling Activity's theme. */
public final class WearTheme {
    private WearTheme() {}
    private static final WeakHashMap<Resources.Theme, SparseIntArray> palettes = new WeakHashMap<>();

    /** Build a local theme before creating the subtree. Unspecified values inherit. */
    public static final class Scope extends android.view.ContextThemeWrapper {
        private final SparseIntArray colors = new SparseIntArray();
        private Typeface font;
        private WearText.Style style;
        private Float corner;
        private boolean reduced;

        public Scope(Context parent) {
            super(parent, 0);
            getTheme().setTo(parent.getTheme());
        }

        public Scope colorOverride(int resource, int argb) {
            colors.put(resource, argb);
            return this;
        }
        public Scope typeface(Typeface value) { font = value; return this; }
        public Scope textStyle(WearText.Style value) { style = value; return this; }
        public Scope cornerLarge(float dp) {
            if (!(dp >= 0) || Float.isInfinite(dp)) throw new IllegalArgumentException("Invalid corner");
            corner = dp;
            return this;
        }
        public Scope reduceMotion(boolean value) { reduced = value; return this; }
    }

    static Typeface typeface(Context c) {
        while (c instanceof Scope) {
            Scope scope = (Scope) c;
            if (scope.font != null) return scope.font;
            c = scope.getBaseContext();
        }
        return null;
    }

    static WearText.Style textStyle(Context c) {
        while (c instanceof Scope) {
            Scope scope = (Scope) c;
            if (scope.style != null) return scope.style;
            c = scope.getBaseContext();
        }
        return WearText.Style.BODY_MEDIUM;
    }

    static boolean reduced(Context c) {
        while (c instanceof Scope) {
            if (((Scope) c).reduced) return true;
            c = ((Scope) c).getBaseContext();
        }
        return false;
    }

    public static float largeCorner(Context c) {
        while (c instanceof Scope) {
            Scope scope = (Scope) c;
            if (scope.corner != null) return Ui.dp(c, scope.corner);
            c = scope.getBaseContext();
        }
        return c.getResources().getDimension(R.dimen.wear_corner_large);
    }

    /** Call before constructing the screen. Recreate the screen when the watch theme changes. */
    public static boolean applyDynamicColorsIfAvailable(Context c) {
        palettes.remove(c.getTheme());
        if (Build.VERSION.SDK_INT < 35 || Settings.Global.getInt(c.getContentResolver(),
                "dynamic_color_theme_enabled", 0) != 1) return false;
        SparseIntArray colors = new SparseIntArray();
        colors.put(R.color.wear_primary, c.getColor(android.R.color.system_primary_fixed));
        colors.put(R.color.wear_primary_dim, c.getColor(android.R.color.system_primary_fixed_dim));
        colors.put(R.color.wear_secondary_dim, c.getColor(android.R.color.system_secondary_fixed_dim));
        colors.put(R.color.wear_on_primary, c.getColor(android.R.color.system_on_primary_fixed));
        colors.put(R.color.wear_primary_container, c.getColor(android.R.color.system_primary_container_dark));
        colors.put(R.color.wear_on_primary_container, c.getColor(android.R.color.system_on_primary_container_dark));
        colors.put(R.color.wear_tertiary, c.getColor(android.R.color.system_tertiary_fixed));
        colors.put(R.color.wear_on_tertiary, c.getColor(android.R.color.system_on_tertiary_fixed));
        colors.put(R.color.wear_surface_container, c.getColor(android.R.color.system_surface_container_dark));
        colors.put(R.color.wear_surface_container_high, c.getColor(android.R.color.system_surface_container_high_dark));
        colors.put(R.color.wear_on_surface, c.getColor(android.R.color.system_on_surface_dark));
        colors.put(R.color.wear_on_surface_variant, c.getColor(android.R.color.system_on_surface_variant_dark));
        colors.put(R.color.wear_outline, c.getColor(android.R.color.system_outline_dark));
        colors.put(R.color.wear_outline_variant, c.getColor(android.R.color.system_outline_variant_dark));
        colors.put(R.color.wear_background, c.getColor(android.R.color.system_background_dark));
        colors.put(R.color.wear_on_background, c.getColor(android.R.color.system_on_background_dark));
        colors.put(R.color.wear_on_error, c.getColor(android.R.color.system_on_error_dark));
        colors.put(R.color.wear_error, c.getColor(android.R.color.system_error_dark));
        colors.put(R.color.wear_error_dim, c.getColor(android.R.color.system_error_dark));
        palettes.put(c.getTheme(), colors);
        return true;
    }

    public static int color(Context c, int resource) {
        while (c instanceof Scope) {
            Scope scope = (Scope) c;
            int index = scope.colors.indexOfKey(resource);
            if (index >= 0) return scope.colors.valueAt(index);
            c = scope.getBaseContext();
        }
        if (Build.VERSION.SDK_INT >= 35) {
            SparseIntArray palette = palettes.get(c.getTheme());
            if (palette != null) {
                int index = palette.indexOfKey(resource);
                if (index >= 0) return palette.valueAt(index);
            }
        }
        return android.os.Build.VERSION.SDK_INT >= 23 ? c.getColor(resource) : c.getResources().getColor(resource);
    }

    /** Cached font instances; glyphs outside the subset use Android's fallback chain. */
    public enum Font {
        LABEL(500, 110), TITLE(550, 110), BODY(450, 110),
        ARC(599, 100), NUMERAL(580, 100), NUMERAL_SMALL(550, 100);

        private final int weight, width;
        private Typeface face;

        Font(int weight, int width) {
            this.weight = weight;
            this.width = width;
        }

        public void apply(TextView text) {
            if (face == null && Build.VERSION.SDK_INT >= 26) {
                face = new Typeface.Builder(text.getContext().getAssets(), "javawear/wear_flex.ttf")
                        .setFontVariationSettings("'wght' " + weight + ", 'wdth' " + width)
                        .setFallback("sans-serif").build();
            }
            if (face == null) face = Typeface.create(weight < 500 ? "sans-serif" : "sans-serif-medium", Typeface.NORMAL);
            Typeface override = WearTheme.typeface(text.getContext());
            text.setTypeface(override == null ? face : override);
            if (Build.VERSION.SDK_INT >= 21 && (this == NUMERAL || this == NUMERAL_SMALL)) text.setLetterSpacing(0);
        }
    }
}
