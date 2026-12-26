// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 AnimatedText.kt for Android Views.
package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.View;

/** Centered single-line text. Drive the fraction from a slider, animator or scroll position. */
public final class WearAnimatedText extends View {
    private final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final LruCache<Integer, Typeface> fonts = new LruCache<>(5);
    private String text = "";
    private StaticLayout frame;
    private final Paint.FontMetricsInt metrics = new Paint.FontMetricsInt();
    private boolean numeric;
    private int frameWidth, frameHeight;
    private float advance;
    private float startSize = 24, endSize = 40;
    private int startWeight = 350, endWeight = 800, startWidth = 85, endWidth = 115;
    private float fraction;
    private boolean reduced, systemReduced;
    private int maxWidth, maxHeight;

    public WearAnimatedText(Context context) { this(context, null); }

    public WearAnimatedText(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setHinting(Paint.HINTING_OFF);
        paint.setColor(WearTheme.color(context, R.color.wear_on_background));
        paint.density = getResources().getDisplayMetrics().density;
        new WearMotion(this, value -> {
            if (systemReduced != value) {
                systemReduced = value;
                updateFrame();
            }
        });
        if (attrs != null) {
            android.content.res.TypedArray a = context.obtainStyledAttributes(attrs,
                    new int[]{android.R.attr.textColor, android.R.attr.text});
            try {
                setText(a.getText(1));
                setTextColor(a.getColor(0, paint.getColor()));
            } finally { a.recycle(); }
        }
    }

    public void setText(CharSequence value) {
        String next = value == null ? "" : value.toString().replace('\n', ' ').replace('\r', ' ');
        if (next.equals(text)) return;
        text = next;
        // The common clock/counter case has no shaping spans, BiDi runs or line breaks.
        numeric = !text.isEmpty();
        for (int i = 0; i < text.length() && numeric; i++) {
            char ch = text.charAt(i);
            numeric = ch >= '0' && ch <= '9' || ch == ':' || ch == '.' || ch == ',';
        }
        setContentDescription(text);
        measureEndpoints();
    }

    public String getText() { return text; }
    public void setTextColor(int color) { paint.setColor(color); invalidate(); }

    /** Font sizes in sp, followed by the wght and wdth axes of the bundled Flex font. */
    public void setFontRange(float fromSp, float toSp, int fromWeight, int toWeight,
                             int fromWidth, int toWidth) {
        if (!(fromSp > 0 && toSp > 0) || Float.isInfinite(fromSp) || Float.isInfinite(toSp)
                || fromWeight < 100 || fromWeight > 1000 || toWeight < 100 || toWeight > 1000
                || fromWidth < 25 || fromWidth > 151 || toWidth < 25 || toWidth > 151)
            throw new IllegalArgumentException("Invalid size or Flex variation range");
        startSize = fromSp;
        endSize = toSp;
        startWeight = fromWeight;
        endWeight = toWeight;
        startWidth = fromWidth;
        endWidth = toWidth;
        fonts.evictAll();
        measureEndpoints();
    }

    public float getProgressFraction() { return fraction; }
    public boolean isMotionReduced() { return reduced || systemReduced; }

    public void setProgressFraction(float value) {
        if (Float.isNaN(value)) throw new IllegalArgumentException("Invalid fraction");
        float next = Ui.clamp(value);
        if (next == fraction) return;
        fraction = next;
        if (!reduced && !systemReduced) updateFrame();
    }

    public void setReduceMotion(boolean value) {
        reduced = value;
        updateFrame();
    }

    private void measureEndpoints() {
        if (text.isEmpty()) maxWidth = maxHeight = 0;
        else {
            layoutAt(0);
            maxWidth = frameWidth;
            maxHeight = frameHeight;
            layoutAt(1);
            maxWidth = Math.max(maxWidth, frameWidth);
            maxHeight = Math.max(maxHeight, frameHeight);
        }
        updateFrame();
        requestLayout();
    }

    private void updateFrame() {
        if (text.isEmpty()) frame = null;
        else layoutAt(reduced || systemReduced ? 1 : fraction);
        invalidate();
    }

    @SuppressWarnings("deprecation")
    private void layoutAt(float t) {
        float size = startSize + t * (endSize - startSize);
        paint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size,
                getResources().getDisplayMetrics()));
        // Quantize the axes only. Size changes remain continuous between font cache entries.
        int step = t == 1 ? 63 : (int) (t / .016f);
        float f = Math.min(1, step * .016f);
        int weight = Math.round(startWeight + f * (endWeight - startWeight));
        int width = Math.round(startWidth + f * (endWidth - startWidth));
        Typeface face = fonts.get(step);
        if (face == null && Build.VERSION.SDK_INT >= 26) {
            face = new Typeface.Builder(getContext().getAssets(), "javawear/wear_flex.ttf")
                    .setFontVariationSettings("'wght' " + weight + ", 'wdth' " + width)
                    .setFallback("sans-serif").build();
            if (face != null) fonts.put(step, face);
        }
        paint.setTypeface(face != null ? face : weight >= 650 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        paint.setTextScaleX(face == null ? width / 100f : 1);
        if (numeric) {
            frame = null;
            advance = paint.measureText(text);
            frameWidth = (int) Math.ceil(advance) + 2;
            paint.getFontMetricsInt(metrics);
            frameHeight = metrics.descent - metrics.ascent;
        } else {
            frameWidth = (int) Math.ceil(Layout.getDesiredWidth(text, paint)) + 2;
            frame = new StaticLayout(text, paint, frameWidth, Layout.Alignment.ALIGN_CENTER, 1, 0, false);
            frameHeight = frame.getHeight();
        }
    }

    @Override protected void onMeasure(int width, int height) {
        setMeasuredDimension(resolveSize(maxWidth + getPaddingLeft() + getPaddingRight(), width),
                resolveSize(maxHeight + getPaddingTop() + getPaddingBottom(), height));
    }

    @Override protected void onDraw(Canvas c) {
        if (text.isEmpty()) return;
        int w = getWidth() - getPaddingLeft() - getPaddingRight();
        int h = getHeight() - getPaddingTop() - getPaddingBottom();
        if (w <= 0 || h <= 0) return;
        int save = c.save();
        c.translate(getPaddingLeft() + w / 2f, getPaddingTop() + h / 2f);
        float fit = Math.min(1, Math.min(w / (float) frameWidth, h / (float) frameHeight));
        c.scale(fit, fit);
        if (numeric) c.drawText(text, -advance / 2, -(metrics.ascent + metrics.descent) / 2f, paint);
        else {
            c.translate(-frameWidth / 2f, -frameHeight / 2f);
            frame.draw(c);
        }
        c.restoreToCount(save);
    }
}
