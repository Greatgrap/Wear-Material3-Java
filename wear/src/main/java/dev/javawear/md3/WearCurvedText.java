// Adapted from AndroidX Wear Compose Material 3, Apache-2.0.
package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.text.Spanned;
import android.text.SpannedString;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import java.util.ArrayList;

/** Full-screen arc label. Anchors are clockwise degrees from three o'clock. */
public final class WearCurvedText extends View {
    public static final float SCROLLABLE_SWEEP = 70, STATIC_SWEEP = 120;
    private final Path arc = new Path();
    private final ArrayList<Run> runs = new ArrayList<>();
    private final Paint band = new Paint(Paint.ANTI_ALIAS_FLAG);
    private CharSequence text = "";
    private WearText.Style style = WearText.Style.ARC_MEDIUM;
    private int color;
    private boolean clockwise = true, dirty = true;
    private float anchor = -90, sweep = SCROLLABLE_SWEEP, inset;
    private float radius, length, startAngle;

    private static final class Run {
        String value;
        final TextPaint paint;
        float width;
        Run(String s, TextPaint p) {
            paint = p;
            set(s);
        }
        void set(String s) { value = s; width = paint.measureText(s); }
    }

    public WearCurvedText(Context c) { this(c, null); }
    public WearCurvedText(Context c, AttributeSet attrs) {
        super(c, attrs);
        color = WearTheme.color(c, R.color.wear_on_background);
        band.setStyle(Paint.Style.STROKE);
        band.setColor(0);
        inset = Ui.dp(c, 2);
    }

    public void setText(CharSequence value) {
        text = value == null ? "" : value instanceof Spanned ? new SpannedString(value) : value.toString();
        setContentDescription(text);
        refresh();
    }
    public CharSequence getText() { return text; }
    public void setTextStyle(WearText.Style value) { style = value; refresh(); }
    public void setTextColor(int argb) { color = argb; refresh(); }
    public void setArcBackgroundColor(int argb) { band.setColor(argb); invalidate(); }
    public void setAnchorDegrees(float degrees) {
        if (Float.isNaN(degrees) || Float.isInfinite(degrees)) throw new IllegalArgumentException("Invalid anchor");
        anchor = degrees % 360;
        refresh();
    }
    public void setClockwise(boolean value) { clockwise = value; refresh(); }
    public void setMaxSweepDegrees(float degrees) {
        if (!(degrees > 0 && degrees <= 360)) throw new IllegalArgumentException("Expected (0, 360]");
        sweep = degrees;
        refresh();
    }
    public void setInsetPx(int pixels) { inset = Math.max(0, pixels); refresh(); }

    private void refresh() { dirty = true; invalidate(); }
    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) { dirty = true; }

    private void prepare() {
        dirty = false;
        runs.clear();
        arc.rewind();
        length = 0;
        float outer = Math.min(getWidth(), getHeight()) / 2f - inset;
        if (text.length() == 0 || outer <= 0) return;
        Spanned spans = text instanceof Spanned ? (Spanned) text : null;
        float ascent = 0, descent = 0;
        String plain = text.toString();
        for (int i = 0; i < text.length();) {
            int end = spans == null ? text.length() : spans.nextSpanTransition(i, text.length(), CharacterStyle.class);
            TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            p.density = getResources().getDisplayMetrics().density;
            p.setColor(color);
            p.setTypeface(style.face(getContext()));
            p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, style.size,
                    getResources().getDisplayMetrics()));
            if (Build.VERSION.SDK_INT >= 21)
                p.setLetterSpacing((clockwise ? style.tracking : style.bottomTracking) / style.size);
            if (spans != null) for (CharacterStyle span : spans.getSpans(i, end, CharacterStyle.class))
                span.updateDrawState(p);
            ascent = Math.max(ascent, -p.ascent());
            descent = Math.max(descent, p.descent());
            Run run = new Run(plain.substring(i, end), p);
            runs.add(run);
            length += run.width;
            i = end;
        }
        radius = outer - (clockwise ? ascent : descent);
        if (radius <= 0) { runs.clear(); return; }
        float limit = radius * (float) Math.toRadians(sweep);
        if (length > limit) {
            for (int i = runs.size() - 1; i >= 0; i--) {
                Run run = runs.get(i);
                length -= run.width;
                float available = limit - length;
                if (available >= run.paint.measureText("…")) {
                    run.set(TextUtils.ellipsize(run.value + "…", run.paint, available,
                            TextUtils.TruncateAt.END).toString());
                    length += run.width;
                    break;
                }
                runs.remove(i);
            }
        }
        float extent = (clockwise ? 1 : -1) * (float) Math.toDegrees(length / radius);
        startAngle = anchor - extent / 2;
        float x = getWidth() / 2f, y = getHeight() / 2f;
        arc.addArc(Compat.rect(x-radius, y-radius, x+radius, y+radius), startAngle,
                (clockwise ? 1 : -1) * Math.min(359.99f, Math.abs(extent) + 1));
        band.setStrokeWidth(ascent + descent);
    }

    @Override protected void onDraw(Canvas c) {
        if (dirty) prepare();
        if (runs.isEmpty()) return;
        if (band.getAlpha() != 0) {
            float r = Math.min(getWidth(), getHeight()) / 2f - inset - band.getStrokeWidth()/2;
            float x = getWidth()/2f, y = getHeight()/2f;
            if (r > 0) c.drawArc(Compat.rect(x-r, y-r, x+r, y+r), startAngle,
                    2 * (anchor - startAngle), false, band);
        }
        float offset = 0;
        for (Run run : runs) {
            c.drawTextOnPath(run.value, arc, offset, 0, run.paint);
            offset += run.width;
        }
    }
}
