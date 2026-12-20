package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.TextClock;

/** Uses TextClock's locale, timezone and lifecycle-aware updates. */
public class TimeText extends TextClock {
    private final Path arc = new Path();
    private String display = "";
    private float offset;

    public TimeText(Context c) { this(c, null); }
    public TimeText(Context c, AttributeSet attrs) {
        super(c, attrs);
        setTextSize(15);
        WearTheme.Font.ARC.apply(this);
        setTextColor(c.getColor(R.color.wear_neutral_80));
        setGravity(Gravity.CENTER);
        setFormat12Hour("h:mm");
        setFormat24Hour("HH:mm");
        setLetterSpacing(.04f);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuild();
    }

    @Override protected void onTextChanged(CharSequence s, int start, int before, int count) {
        super.onTextChanged(s, start, before, count);
        if (arc != null) rebuild();
    }

    private void rebuild() {
        display = getText().toString();
        float center = getWidth() / 2f;
        float r = center - Ui.dp(getContext(), 2) + getPaint().ascent();
        arc.reset();
        if (r <= 0) return;
        arc.addArc(center-r, center-r, center+r, center+r, 235, 70);
        offset = (float) Math.toRadians(35) * r - getPaint().measureText(display) / 2;
    }

    @Override protected void onDraw(Canvas c) {
        if (!getResources().getConfiguration().isScreenRound()) { super.onDraw(c); return; }
        TextPaint paint = getPaint();
        paint.setColor(getCurrentTextColor());
        c.drawTextOnPath(display, arc, offset, 0, paint);
    }
}
