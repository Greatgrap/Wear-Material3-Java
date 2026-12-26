// Copyright 2024 The Android Open Source Project, Apache-2.0.
// DatePickerState bounds and dependent column adjustments adapted for Java Views.
package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;

/** Gregorian date picker. Months are numbered 1 through 12. */
public final class WearDatePicker extends WearPickerGroup {
    public enum Type {
        YEAR_MONTH_DAY("yMd"), MONTH_DAY_YEAR("Mdy"), DAY_MONTH_YEAR("dMy");
        final String order;
        Type(String order) { this.order = order; }
    }

    public interface OnDatePickedListener { void onDatePicked(int year, int month, int day); }
    private final WearPicker year, month, day;
    private int days = 31;
    private int minDate = 19000101, maxDate = 21001231;
    private final Runnable adjust = this::adjustIfIdle;
    private OnDatePickedListener listener;

    public WearDatePicker(Context c) { this(c, null); }
    public WearDatePicker(Context c, AttributeSet attrs) {
        this(c, attrs, systemType(c));
    }

    private static Type systemType(Context c) {
        char first = android.text.format.DateFormat.getDateFormatOrder(c)[0];
        return first == 'y' ? Type.YEAR_MONTH_DAY : first == 'M' ? Type.MONTH_DAY_YEAR : Type.DAY_MONTH_YEAR;
    }

    public WearDatePicker(Context c, AttributeSet attrs, Type type) {
        super(c, attrs);
        setAutoCenter(true);
        String[] months = java.text.DateFormatSymbols.getInstance(
                getResources().getConfiguration().locale).getShortMonths();
        // Use the same typeface and fallback glyphs as the actual rows. Keep widths stable
        // while scrolling by measuring the widest month and digit up front.
        android.graphics.Paint paint = WearPicker.optionText(c, large ? 40 : 30, true).getPaint();
        float digit = 0, widestMonth = 0;
        for (int i = 0; i < 10; i++) digit = Math.max(digit, paint.measureText(String.valueOf(i)));
        for (int i = 0; i < 12; i++) widestMonth = Math.max(widestMonth, paint.measureText(months[i]));
        int minWidth = Ui.dp(c, 48);
        float buffer = getResources().getDisplayMetrics().density;
        int yearWidth = Math.max(minWidth, Math.round(4 * digit + buffer));
        int monthWidth = Math.max(minWidth, Math.round(widestMonth + buffer));
        int dayWidth = Math.max(minWidth, Math.round(2 * digit + buffer));
        WearPicker y = null, m = null, d = null;
        for (char part : type.order.toCharArray()) {
            if (y != null || m != null || d != null) addSpace(large ? 12 : 8);
            switch (part) {
                case 'y': y = addWheelPixels(c.getText(R.string.wear_year), 1900, 2100, false, yearWidth); break;
                case 'M': m = addWheelPixels(c.getText(R.string.wear_month), 1, 12, true, monthWidth); break;
                case 'd': d = addWheelPixels(c.getText(R.string.wear_day), 1, 31, true, dayWidth); break;
            }
        }
        year = y;
        month = m;
        day = d;
        month.setFormatter(value -> months[value - 1]);
        alignTextRows(android.text.TextUtils.join("", months));
        year.setInactiveColor(R.color.wear_primary_dim);
        month.setInactiveColor(R.color.wear_primary_dim);
        day.setInactiveColor(R.color.wear_primary_dim);
        onSelectionChanged(0);
        setOnConfirmListener(v -> {
            if (activeIndex() < 2) advance();
            else if (isDateValid() && listener != null) listener.onDatePicked(getYear(), getMonth(), getDay());
        });
        for (WearPicker wheel : new WearPicker[]{year, month, day}) {
            wheel.setOnValueChangedListener(value -> validate());
            wheel.setOnSettledListener(moved -> scheduleAdjustment());
        }
        Calendar calendar = new GregorianCalendar(Locale.ROOT);
        setDate(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));
    }

    @Override protected void onSelectionChanged(int index) {
        boolean last = index >= 2;
        // Enabling restores the previous palette. Apply the new action colors afterwards.
        boolean enabled = !last || isDateValid();
        if (enabled) confirm.setEnabled(true);
        confirm.setTextColor(WearTheme.color(getContext(), last ? R.color.wear_on_primary : R.color.wear_primary));
        confirm.setBackgroundColor(WearTheme.color(getContext(),
                last ? R.color.wear_primary_dim : R.color.wear_surface_container));
        if (!enabled) confirm.setEnabled(false);
        if (last) confirm.setCheckIcon(21);
        else {
            confirm.setIcon(R.drawable.wear_next, 21);
            confirm.setContentDescription(getContext().getText(R.string.wear_next));
        }
    }

    @Override String keyFor(WearPicker wheel) {
        return wheel == year ? "year" : wheel == month ? "month" : "day";
    }

    @Override void restoreSelection(android.os.Bundle state) {
        // A saved fling can contain a day which no longer exists in the selected month.
        int y = state.getInt("year", getYear());
        int m = state.getInt("month", getMonth());
        int d = Math.min(state.getInt("day", getDay()), length(y, m));
        setClampedDate(pack(y, m, d));
        restoreActiveWheel(state);
    }

    private static int length(int y, int m) {
        switch (m) {
            case 2: return y % 4 == 0 && (y % 100 != 0 || y % 400 == 0) ? 29 : 28;
            case 4: case 6: case 9: case 11: return 30;
            default: return 31;
        }
    }

    private static int pack(int y, int m, int d) {
        if (y < 1 || y > 9999 || m < 1 || m > 12 || d < 1 || d > length(y, m))
            throw new IllegalArgumentException("Invalid Gregorian date");
        return y * 10000 + m * 100 + d;
    }

    /** Inclusive dates. Installing a new range clamps the current selection to its bounds. */
    public void setRange(int startYear, int startMonth, int startDay,
                         int endYear, int endMonth, int endDay) {
        int first = pack(startYear, startMonth, startDay);
        int last = pack(endYear, endMonth, endDay);
        if (first > last) throw new IllegalArgumentException("Reversed date range");
        int current = pack(getYear(), getMonth(), getDay());
        minDate = first;
        maxDate = last;
        year.setRange(startYear, endYear);
        setClampedDate(current);
    }

    private void setClampedDate(int value) {
        int date = Math.max(minDate, Math.min(maxDate, value));
        setDate(date / 10000, date / 100 % 100, date % 100);
    }

    private void updateDays() {
        int count = length(getYear(), getMonth());
        if (days == count) return;
        days = count;
        day.setRange(1, days);
    }

    private void validate() {
        int y = getYear(), m = getMonth(), ym = y * 100 + m;
        month.setValidOptions(y == minDate / 10000 ? minDate / 100 % 100 : 1,
                y == maxDate / 10000 ? maxDate / 100 % 100 : 12);
        if (ym < minDate / 100 || ym > maxDate / 100) day.setValidOptions(1, 0);
        else day.setValidOptions(ym == minDate / 100 ? minDate % 100 : 1,
                ym == maxDate / 100 ? maxDate % 100 : length(y, m));
        confirm.setEnabled(activeIndex() < 2 || isDateValid());
    }

    public boolean isDateValid() {
        int y = getYear(), m = getMonth(), d = day.getValue();
        int date = y * 10000 + m * 100 + d;
        return d <= length(y, m) && date >= minDate && date <= maxDate;
    }

    private void scheduleAdjustment() {
        removeCallbacks(adjust);
        if (Compat.attached(this) && (!isDateValid() || days != length(getYear(), getMonth())))
            Compat.nextFrame(this, adjust);
    }

    private void adjustIfIdle() {
        if (!Compat.attached(this) || wheelsMoving()) return;
        if (correctOption(month)) return;
        // Keep the original day while traversing shorter months during a single gesture.
        updateDays();
        validate();
        if (!correctOption(day)) validate();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        scheduleAdjustment();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(adjust);
    }

    public void setDate(int y, int m, int d) {
        int date = pack(y, m, d);
        if (date < minDate || date > maxDate) throw new IllegalArgumentException("Date outside range");
        removeCallbacks(adjust);
        year.setValue(y);
        month.setValue(m);
        updateDays();
        day.setValue(d);
        validate();
    }

    public int getYear() { return year.getValue(); }
    public int getMonth() { return month.getValue(); }
    public int getDay() { return Math.min(day.getValue(), length(getYear(), getMonth())); }
    public void setOnDatePickedListener(OnDatePickedListener listener) {
        this.listener = listener;
    }
}
