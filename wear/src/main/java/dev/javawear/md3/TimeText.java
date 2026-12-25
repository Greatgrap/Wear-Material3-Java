package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.TextView;
import android.text.format.DateFormat;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;

/** Minute clock for square and round displays, including API 14–16. */
public class TimeText extends TextView {
    private final Path arc = new Path();
    private String display = "";
    private float offset;
    private CharSequence twelve = "h:mm", twentyFour = "HH:mm";
    private String zone;
    private final BroadcastReceiver changes = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent intent) { update(); }
    };

    public void setFormat12Hour(CharSequence format) { twelve = format; update(); }
    public void setFormat24Hour(CharSequence format) { twentyFour = format; update(); }
    public CharSequence getFormat12Hour() { return twelve; }
    public CharSequence getFormat24Hour() { return twentyFour; }
    public String getTimeZone() { return zone; }
    public void setTimeZone(String name) { zone = name; update(); }
    public boolean is24HourModeEnabled() { return DateFormat.is24HourFormat(getContext()); }

    private void update() {
        boolean full = is24HourModeEnabled();
        CharSequence pattern = full ? twentyFour : twelve;
        if (pattern == null) pattern = full ? "HH:mm" : "h:mm";
        java.util.Calendar cal = zone == null ? java.util.Calendar.getInstance()
                : java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(zone));
        // Android 4.0–4.2 DateFormat.format does not implement the 'H' field.
        if (android.os.Build.VERSION.SDK_INT < 18) {
            java.text.SimpleDateFormat format = new java.text.SimpleDateFormat(
                    pattern.toString(), getResources().getConfiguration().locale);
            format.setTimeZone(cal.getTimeZone());
            setText(format.format(cal.getTime()));
        } else setText(DateFormat.format(pattern, cal));
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        IntentFilter filter = new IntentFilter(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        getContext().registerReceiver(changes, filter);
        update();
    }

    @Override protected void onDetachedFromWindow() {
        getContext().unregisterReceiver(changes);
        super.onDetachedFromWindow();
    }

    public TimeText(Context c) { this(c, null); }
    public TimeText(Context c, AttributeSet attrs) {
        super(c, attrs);
        setTextSize(15);
        WearTheme.Font.ARC.apply(this);
        setTextColor(WearTheme.color(c, R.color.wear_neutral_80));
        setGravity(Gravity.CENTER);
        update();
        if (android.os.Build.VERSION.SDK_INT >= 21) setLetterSpacing(.04f);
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
        arc.addArc(Compat.rect(center-r, center-r, center+r, center+r), 235, 70);
        offset = (float) Math.toRadians(35) * r - getPaint().measureText(display) / 2;
    }

    @Override protected void onDraw(Canvas c) {
        if (!Compat.round(getResources())) { super.onDraw(c); return; }
        TextPaint paint = getPaint();
        paint.setColor(getCurrentTextColor());
        c.drawTextOnPath(display, arc, offset, 0, paint);
    }
}
