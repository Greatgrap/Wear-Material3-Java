// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 TimePicker.
package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import java.text.DateFormatSymbols;

/** All callbacks use 24-hour time even when the display uses AM/PM. */
public final class WearTimePicker extends WearPickerGroup {
    public enum Type { HOURS_MINUTES, HOURS_MINUTES_SECONDS, HOURS_MINUTES_AM_PM }
    public interface OnTimePickedListener { void onTimePicked(int hour, int minute); }
    public interface OnTimeWithSecondsPickedListener { void onTimePicked(int hour, int minute, int second); }

    private final WearPicker hours, minutes, seconds, period;
    private final int firstHour;

    private static String legacyPattern(java.util.Locale locale, boolean twelve) {
        java.text.DateFormat format = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, locale);
        if (format instanceof java.text.SimpleDateFormat) {
            String pattern = ((java.text.SimpleDateFormat) format).toPattern().replaceAll("'[^']*'", "");
            if (twelve && pattern.contains("a") && (pattern.contains("h") || pattern.contains("K")))
                return pattern;
            if (!twelve && (pattern.contains("H") || pattern.contains("k"))) return pattern;
        }
        if (!twelve) return "HH:mm";
        String language = locale.getLanguage();
        return "zh".equals(language) || "ja".equals(language) || "ko".equals(language) ? "a h:mm" : "h:mm a";
    }

    public WearTimePicker(Context c) { this(c, null); }
    public WearTimePicker(Context c, AttributeSet attrs) { this(c, attrs, Type.HOURS_MINUTES); }
    public WearTimePicker(Context c, AttributeSet attrs, Type type) {
        super(c, attrs);
        boolean twelve = type == Type.HOURS_MINUTES_AM_PM;
        java.util.Locale locale = getResources().getConfiguration().locale;
        String pattern = android.os.Build.VERSION.SDK_INT >= 18
                ? android.text.format.DateFormat.getBestDateTimePattern(locale, twelve ? "hm" : "Hm")
                .replaceAll("'[^']*'", "")
                : legacyPattern(locale, twelve);
        firstHour = pattern.contains("K") || pattern.contains("H") ? 0 : 1;
        int hourPosition = Math.max(pattern.indexOf('h'), pattern.indexOf('K'));
        boolean periodFirst = twelve && pattern.indexOf('a') >= 0 && pattern.indexOf('a') < hourPosition;
        int gap = large ? 12 : 16;
        String[] labels = DateFormatSymbols.getInstance(locale).getAmPmStrings();
        int width = 0;
        if (twelve) {
            android.graphics.Paint paint = WearPicker.optionText(c, large ? 40 : 30, true).getPaint();
            float textWidth = Math.max(paint.measureText(labels[0]), paint.measureText(labels[1]));
            float digit = 0;
            for (int i = 0; i < 10; i++) digit = Math.max(digit, paint.measureText(String.valueOf(i)));
            // Use glyph widths for the fallback decision, before expanding touch targets to 48dp.
            float room = Ui.dp(c, getResources().getConfiguration().screenWidthDp - 2 * gap)
                    - 2 * (2 * digit + Ui.dp(c, 1));
            if (labels[0].isEmpty() || labels[1].isEmpty() || textWidth + Ui.dp(c, 1) > room) {
                labels[0] = "AM";
                labels[1] = "PM";
                textWidth = Math.max(paint.measureText(labels[0]), paint.measureText(labels[1]));
            }
            width = Math.max(Ui.dp(c, 48), Math.round(textWidth) + Ui.dp(c, 1));
        }
        WearPicker first = null;
        if (periodFirst) {
            first = addWheelPixels(c.getText(R.string.wear_period), 0, 1, false, width);
            addSpace(gap);
        }
        hours = addWheel(c.getText(R.string.wear_hour), firstHour, firstHour + (twelve ? 11 : 23), true, 48);
        String delimiter = pattern.contains(".") ? "." : ":";
        if (twelve) separator(gap, delimiter);
        else separator(type == Type.HOURS_MINUTES, delimiter);
        minutes = number(R.string.wear_minute, 59);
        if (type == Type.HOURS_MINUTES_SECONDS) {
            separator(false, delimiter);
            seconds = number(R.string.wear_second, 59);
        } else seconds = null;
        if (twelve) {
            if (!periodFirst) addSpace(gap);
            period = periodFirst ? first : addWheelPixels(c.getText(R.string.wear_period), 0, 1, false, width);
            period.setFormatter(value -> labels[value]);
            alignTextRows(labels[0] + labels[1] + "AMPM");
        } else {
            period = null;
            alignTextRows("");
        }
        refreshHeading();
        setTime(0, 0);
    }

    @Override protected CharSequence headingFor(WearPicker wheel) {
        // TimePicker.kt leaves the Period heading blank but keeps the wheel description.
        return wheel == period ? "" : super.headingFor(wheel);
    }

    @Override android.os.Bundle saveSelection() {
        android.os.Bundle state = super.saveSelection();
        state.putInt("hour24", getHour());
        return state;
    }

    @Override void restoreSelection(android.os.Bundle state) {
        if (!state.containsKey("hour24")) {
            super.restoreSelection(state);
            return;
        }
        setTime(state.getInt("hour24"), state.getInt("minute"), seconds == null ? 0 : state.getInt("second"));
        restoreActiveWheel(state);
    }

    @Override String keyFor(WearPicker wheel) {
        return wheel == hours ? "hour" : wheel == minutes ? "minute"
                : wheel == seconds ? "second" : "period";
    }

    public void setLabels(CharSequence hour, CharSequence minute) {
        hours.setContentDescription(hour);
        minutes.setContentDescription(minute);
        refreshHeading();
    }

    public void setTime(int hour, int minute) { setTime(hour, minute, 0); }
    public void setTime(int hour, int minute, int second) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59 || second < 0 || second > 59
                || (seconds == null && second != 0))
            throw new IllegalArgumentException("Invalid time for this picker type");
        int cycle = period == null ? 24 : 12;
        hours.setValue((hour + cycle - firstHour) % cycle + firstHour);
        minutes.setValue(minute);
        if (period != null) period.setValue(hour / 12);
        if (seconds != null) seconds.setValue(second);
    }

    public int getHour() {
        return period == null ? hours.getValue() % 24 : hours.getValue() % 12 + 12 * period.getValue();
    }
    public int getMinute() { return minutes.getValue(); }
    public int getSecond() { return seconds == null ? 0 : seconds.getValue(); }
    public void setOnTimePickedListener(OnTimePickedListener callback) {
        setOnConfirmListener(callback == null ? null : v -> callback.onTimePicked(getHour(), getMinute()));
    }
    public void setOnTimeWithSecondsPickedListener(OnTimeWithSecondsPickedListener callback) {
        setOnConfirmListener(callback == null ? null :
                v -> callback.onTimePicked(getHour(), getMinute(), getSecond()));
    }
}
