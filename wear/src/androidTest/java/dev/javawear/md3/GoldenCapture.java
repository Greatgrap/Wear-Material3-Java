package dev.javawear.md3;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.MotionEvent;
import android.view.InputDevice;
import java.io.FileOutputStream;
import java.io.IOException;

/** Captures real Android Views at the AndroidX golden test density without changing the AVD. */
public final class GoldenCapture extends Instrumentation {
    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        start();
    }

    @Override public void onStart() {
        runOnMainSync(() -> {
            Configuration config = new Configuration(getTargetContext().getResources().getConfiguration());
            config.densityDpi = 420;
            config.fontScale = 1;
            config.setLocale(java.util.Locale.US);
            config.screenLayout = (config.screenLayout & ~Configuration.SCREENLAYOUT_ROUND_MASK)
                    | Configuration.SCREENLAYOUT_ROUND_YES;
            Context context = getTargetContext().createConfigurationContext(config);
            WearButton button = new WearButton(context).setLabel("Base Button");
            WearButton compact = new WearButton(context).setVariant(WearButton.Variant.COMPACT)
                    .setLabel("Compact");
            capture("compact", compact, 320, 126, 0);
            IconButton icon = new IconButton(context);
            icon.setVariant(IconButton.Variant.OUTLINED);
            icon.setSize(IconButton.Size.EXTRA_SMALL);
            icon.setImageResource(R.drawable.wear_add);
            capture("iconSmall", icon, 126, 126, 0);
            capture("button_enabled", button, 307, 137, 0);
            button.setEnabled(false);
            capture("button_disabled", button, 307, 137, 0);
            capture("button_outlined_enabled", new WearButton(context).setVariant(WearButton.Variant.OUTLINED)
                    .setLabel("Outlined Button"), 375, 137, 0);
            ButtonChecks.captureAll(this, context);
            HeaderChecks.captureAll(this, context);
            CardChecks.captureAll(this, context);
            SliderChecks.captureAll(this, context);
            EdgeButton edge = new EdgeButton(context);
            edge.setText("Text");
            capture("edge_button_default", edge, 504, 147, 8);
            capture("edge_button_small_slightly_limited", edge, 504, 89, 8);
            capture("edge_button_small_space_limited", edge, 504, 63, 8);
            capture("edge_button_small_space_very_limited", edge, 504, 10, 8);
            edge.setSize(EdgeButton.Size.EXTRA_SMALL);
            capture("edge_button_xsmall", edge, 504, 121, 8);
            edge.setSize(EdgeButton.Size.MEDIUM);
            capture("edge_button_medium", edge, 504, 184, 8);
            edge.setSize(EdgeButton.Size.LARGE);
            capture("edge_button_large", edge, 504, 252, 8);
            config.screenWidthDp = 192;
            config.screenHeightDp = 192;
            WearTimePicker time = new WearTimePicker(getTargetContext().createConfigurationContext(config));
            time.setLabels("Hour", "Minute");
            time.setTime(0, 23);
            capture("timePicker24h_withoutSeconds_SMALL", time, 504, 504, 0);
            if (time.getHour() != 0 || time.getMinute() != 23) throw new AssertionError("Time drift");
            checkEdge(context);
            capture("alertContent_shortTitle_confirmDismissButtons_SMALL_TLC",
                    new WearAlertDialog.Content(context, "Network error", null, null), 504, 504, 0);
            checkSuccessFrames(context);
            capture("failureConfirmation_generic_icon_text_SMALL",
                    new WearConfirmationDialog.Content(context,
                            WearConfirmationDialog.Result.FAILURE, "Failure"), 504, 504, 0);
            checkButtons(context);
            checkWheel(context);
            checkPickers(time.getContext());
            checkDateBounds(time.getContext());
            checkTimeLayouts(time.getContext());
            GroupChecks.captureAll(this, time.getContext());
            ProgressChecks.captureAll(this, time.getContext());
            checkIndicators(context);
            checkPager(context);
            checkEntrance(context);
            checkRestore(context);
            checkReveal(context);
            checkAmbient(context);
            if (android.os.Build.VERSION.SDK_INT >= 26) checkRotary(context);
        });
        checkWheelHandoff();
        finish(Activity.RESULT_OK, new Bundle());
    }

    @android.annotation.TargetApi(26)
    private MotionEvent turn(float axis, long time) {
        MotionEvent.PointerProperties props = new MotionEvent.PointerProperties();
        props.id = 0;
        MotionEvent.PointerCoords coords = new MotionEvent.PointerCoords();
        coords.setAxisValue(MotionEvent.AXIS_SCROLL, axis);
        return MotionEvent.obtain(time, time, MotionEvent.ACTION_SCROLL, 1,
                new MotionEvent.PointerProperties[]{props}, new MotionEvent.PointerCoords[]{coords},
                0, 0, 1, 1, 0, 0, InputDevice.SOURCE_ROTARY_ENCODER, 0);
    }

    @android.annotation.TargetApi(26)
    private void checkRotary(Context c) {
        WearNavigator nav = new WearNavigator(c);
        WearScreen screen = new WearScreen(c);
        for (int i = 0; i < 16; i++) screen.add(new WearButton(c).setLabel("Row " + i));
        nav.push(screen);
        capture("rotaryStart", nav, 504, 504, 0);
        long time = android.os.SystemClock.uptimeMillis();
        MotionEvent down = turn(-4, time);
        MotionEvent up = turn(4, time + 20);
        if (!nav.dispatchGenericMotionEvent(down)) throw new AssertionError("No list rotary route");
        screen.getList().finishRotary();
        if (!screen.getList().canScrollVertically(-1)) throw new AssertionError("Rotary did not scroll");
        nav.dispatchGenericMotionEvent(up);
        screen.getList().finishRotary();
        if (screen.getList().canScrollVertically(-1)) throw new AssertionError("Rotary did not reverse");
        WearPager pager = new WearPager(c);
        pager.addPage(new View(c)).addPage(new View(c));
        pager.setVertical(true);
        nav.setReduceMotion(true);
        nav.push(pager);
        capture("rotaryPager", nav, 504, 504, 0);
        nav.dispatchGenericMotionEvent(down);
        nav.dispatchGenericMotionEvent(down);
        if (pager.getCurrentPage() != 1) throw new AssertionError("Pager edge");
        nav.dispatchGenericMotionEvent(up);
        if (pager.getCurrentPage() != 0) throw new AssertionError("Pager reverse");
        pager.setCurrentPage(0, false);
        RotaryInput input = new RotaryInput(pager);
        if (!input.lowResolution) {
            int pitch = Math.round(android.view.ViewConfiguration.get(c).getScaledVerticalScrollFactor());
            for (int i = 0; i < 3; i++) {
                MotionEvent small = turn(-.36f, time + 80 * i);
                int step = input.steps(small, pitch, false);
                small.recycle();
                if (step != (i == 2 ? 1 : 0)) throw new AssertionError("Accumulated rotary " + i);
            }
        }
        WearAlertDialog.Content alert = new WearAlertDialog.Content(c, "Details",
                "First\nSecond\nThird\nFourth\nFifth\nSixth\nSeventh\nEighth\nNinth\nTenth\nLast", "OK");
        nav.push(alert);
        capture("rotaryAlert", nav, 504, 504, 0);
        if (!alert.scroll.canScrollVertically(1)) throw new AssertionError("Expected long message");
        for (int i = 0; i < 4; i++) nav.dispatchGenericMotionEvent(down);
        if (alert.scroll.getScrollY() <= 0 || alert.scroll.canScrollVertically(1))
            throw new AssertionError("Crown did not reach the bottom of the dialog");
        for (int i = 0; i < 4; i++) nav.dispatchGenericMotionEvent(up);
        if (alert.scroll.getScrollY() != 0) throw new AssertionError("Crown did not return to title");
        down.recycle();
        up.recycle();
    }

    private void checkAmbient(Context c) {
        WearAmbientLayout layer = new WearAmbientLayout(c);
        View page = new View(c);
        page.setBackgroundColor(Color.RED);
        layer.setContent(page);
        layer.enterAmbient(true, true);
        capture("ambient", layer, 504, 504, 0);
        View clock = layer.getChildAt(1);
        layer.updateAmbient(0);
        float first = clock.getTranslationX();
        layer.updateAmbient(60000);
        if (layer.getChildAt(0).getVisibility() != View.INVISIBLE || clock.getVisibility() != View.VISIBLE
                || first == clock.getTranslationX() || ((android.widget.TextView) clock).getPaint().isAntiAlias())
            throw new AssertionError("Ambient presentation");
        layer.exitAmbient();
        if (layer.isAmbient() || layer.getChildAt(0).getVisibility() != View.VISIBLE ||
                clock.getVisibility() != View.INVISIBLE) throw new AssertionError("Ambient exit");
    }

    private void checkReveal(Context c) {
        int[] value = {0};
        SwipeToReveal row = new SwipeToReveal(c, new WearButton(c).setLabel("Walk"), "Save", v -> value[0]++);
        row.setSecondaryAction("Pin", v -> value[0] += 10);
        row.setUndoAction("Undo save", v -> value[0]--);
        row.setSecondaryUndoAction("Undo pin", v -> value[0] -= 10);
        capture("revealClosed", row, 440, 137, 0);
        row.beginDrag();
        row.drag(-430);
        row.release(-2000, false);
        if (!row.isOpen() || value[0] != 0) throw new AssertionError("Unexpected full swipe");
        capture("revealTwo", row, 440, 137, 0);
        row.performAccessibilityAction(R.id.wear_reveal_secondary, null);
        if (value[0] != 10 || !row.canUndo() || row.performAccessibilityAction(R.id.wear_reveal_action, null))
            throw new AssertionError("Secondary action");
        capture("revealUndo", row, 440, 137, 0);
        if (!row.undoLastAction() || row.undoLastAction() || value[0] != 0)
            throw new AssertionError("Undo was not one-shot");
        row.setFullSwipeEnabled(true);
        row.beginDrag();
        row.drag(-440);
        row.release(-2000, true);
        if (value[0] != 0) throw new AssertionError("Cancelled swipe committed");
        row.beginDrag();
        row.drag(-440);
        row.release(-2000, false);
        if (value[0] != 1 || !row.undoLastAction() || value[0] != 0)
            throw new AssertionError("Full swipe and undo");
    }

    private void checkRestore(Context c) {
        WearNavigator.PageFactory factory = (name, args) -> {
            switch (name) {
                case "list":
                    WearScreen screen = new WearScreen(c);
                    for (int i = 0; i < 24; i++) screen.add(new WearButton(c).setLabel("Row " + i));
                    return screen;
                case "pager": return new WearPager(c).addPage(new View(c)).addPage(new View(c));
                case "date": return new WearDatePicker(c);
                case "time": return new WearTimePicker(c, null, WearTimePicker.Type.HOURS_MINUTES_SECONDS);
                default: return null;
            }
        };
        WearNavigator original = new WearNavigator(c);
        original.setPageFactory(factory);
        original.setReduceMotion(true);
        original.navigate("list");
        WearList list = ((WearScreen) original.getChildAt(0)).getList();
        capture("beforeScroll", original, 504, 504, 0);
        list.setSelectionFromTop(10, -17);
        capture("afterScroll", original, 504, 504, 0);
        int first = list.getFirstVisiblePosition(), top = list.getChildAt(0).getTop();
        if (first == 0) throw new AssertionError("Missing scroll setup");
        original.navigate("pager");
        ((WearPager) original.getChildAt(1)).setCurrentPage(1, false);
        original.navigate("date");
        WearDatePicker date = (WearDatePicker) original.getChildAt(2);
        date.setDate(2028, 2, 29);
        date.advance();
        original.navigate("time");
        WearTimePicker time = (WearTimePicker) original.getChildAt(3);
        time.setTime(21, 17, 42);
        time.advance();
        time.advance();
        original.push(new View(c));
        android.os.Parcel parcel = android.os.Parcel.obtain();
        WearNavigator restored = new WearNavigator(c);
        restored.setPageFactory(factory);
        try {
            parcel.writeBundle(original.saveStack());
            parcel.setDataPosition(0);
            if (!restored.restoreStack(parcel.readBundle(getClass().getClassLoader())))
                throw new AssertionError("Empty stack");
        } finally { parcel.recycle(); }
        capture("restored", restored, 504, 504, 0);
        if (restored.getChildCount() != 4 || restored.getChildAt(2).getVisibility() != View.INVISIBLE)
            throw new AssertionError("Incorrect stack");
        time = (WearTimePicker) restored.getChildAt(3);
        date = (WearDatePicker) restored.getChildAt(2);
        if (time.getHour() != 21 || time.getMinute() != 17 || time.getSecond() != 42 ||
                time.activeIndex() != 2 || date.activeIndex() != 1 || date.getYear() != 2028 ||
                date.getMonth() != 2 || date.getDay() != 29 ||
                ((WearPager) restored.getChildAt(1)).getCurrentPage() != 1)
            throw new AssertionError("Restored " + time.saveSelection() + " " + date.saveSelection()
                    + " page " + ((WearPager) restored.getChildAt(1)).getCurrentPage());
        list = ((WearScreen) restored.getChildAt(0)).getList();
        if (list.getFirstVisiblePosition() != first || list.getChildAt(0).getTop() != top)
            throw new AssertionError("List moved: " + list.getFirstVisiblePosition() + "/" + first);
    }

    private void assertLabelPositions(WearPickerGroup group) {
        android.view.ViewGroup fields = (android.view.ViewGroup) group.getChildAt(1);
        for (int i = 0; i < fields.getChildCount(); i++) {
            if (!(fields.getChildAt(i) instanceof WearPicker)) continue;
            WearPicker wheel = (WearPicker) fields.getChildAt(i);
            boolean centered = false;
            for (int j = 0; j < wheel.getChildCount(); j++) {
                android.widget.TextView row = (android.widget.TextView) wheel.getChildAt(j);
                if (row.getTop() != wheel.getPaddingTop()) continue;
                android.graphics.Rect ink = new android.graphics.Rect();
                String label = row.getText().toString();
                row.getPaint().getTextBounds(label, 0, label.length(), ink);
                float y = wheel.getY() + row.getY() + row.getBaseline() + ink.exactCenterY();
                if (Math.abs(y - fields.getHeight() / 2f) > row.getHeight() * .08f ||
                        row.getAlpha() == 0 || row.getLineCount() != 1)
                    throw new AssertionError("Misaligned " + label + " at " + y);
                centered = true;
            }
            if (!centered) throw new AssertionError("Missing " + wheel.getContentDescription());
        }
    }

    private void checkSuccessFrames(Context c) {
        WearConfirmationDialog.Content page = new WearConfirmationDialog.Content(c,
                WearConfirmationDialog.Result.SUCCESS, "Success");
        capture("successConfirmation_icon_text_SMALL", page, 504, 504, 0);
        Bitmap bitmap = Bitmap.createBitmap(504, 504, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        for (int frame = 0; frame <= 60; frame++) {
            page.setMotionFraction(frame / 60f);
            page.draw(canvas);
            int last = -1;
            for (int x = 190; x < 314; x++) {
                for (int y = 190; y < 314; y++) {
                    if (Color.green(bitmap.getPixel(x, y)) < 125) continue;
                    if (last >= 0 && x > last + 1) throw new AssertionError("Broken check at frame " + frame);
                    last = x;
                    break;
                }
            }
            if ((frame == 0) != (last < 0)) throw new AssertionError("Check visibility " + frame);
            DialogChecks.connected(bitmap, frame);
            if (frame == 2 || frame == 7 || frame == 14 || frame == 30)
                capture("checkFrame" + frame, page, 504, 504, 0);
        }
        bitmap.recycle();
    }

    private void checkTimeLayouts(Context c) {
        Configuration narrow = new Configuration(c.getResources().getConfiguration());
        narrow.setLocale(java.util.Locale.SIMPLIFIED_CHINESE);
        narrow.screenWidthDp = narrow.screenHeightDp = 180;
        WearTimePicker compact = new WearTimePicker(c.createConfigurationContext(narrow), null,
                WearTimePicker.Type.HOURS_MINUTES_AM_PM);
        compact.setTime(14, 23);
        capture("narrowPeriod", compact, 473, 473, 0);
        WearPicker period = wheelAt(compact, 0);
        if (!"下午".equals(((android.widget.TextView) period.getChildAt(period.getChildCount() - 1))
                .getText().toString())) throw new AssertionError("Premature AM/PM fallback");
        assertLabelPositions(compact);
        for (boolean large : new boolean[]{false, true}) {
            Configuration config = new Configuration(c.getResources().getConfiguration());
            config.screenWidthDp = config.screenHeightDp = large ? 228 : 192;
            Context screen = c.createConfigurationContext(config);
            int size = large ? 599 : 504;
            String suffix = large ? "_LARGE" : "_SMALL";
            WearTimePicker am = new WearTimePicker(screen, null, WearTimePicker.Type.HOURS_MINUTES_AM_PM);
            if (large) {
                am.setTime(14, 23);
                capture("timePicker12h_LARGE", am, size, size, 0);
                WearTimePicker hm = new WearTimePicker(screen);
                hm.setTime(0, 23);
                capture("timePicker24h_withoutSeconds_LARGE", hm, size, size, 0);
                WearTimePicker hms = new WearTimePicker(screen, null, WearTimePicker.Type.HOURS_MINUTES_SECONDS);
                hms.setTime(14, 23, 37);
                capture("timePicker24h_withSeconds_LARGE", hms, size, size, 0);
            }
            am.setTime(0, 30);
            capture("timePicker12h_displays12" + suffix, am, size, size, 0);
            for (java.util.Locale locale : new java.util.Locale[]{java.util.Locale.SIMPLIFIED_CHINESE,
                    java.util.Locale.JAPAN}) {
                config.setLocale(locale);
                WearTimePicker localized = new WearTimePicker(c.createConfigurationContext(config), null,
                        WearTimePicker.Type.HOURS_MINUTES_AM_PM);
                boolean ja = locale.equals(java.util.Locale.JAPAN);
                localized.setTime(ja ? 12 : 14, ja ? 59 : 23);
                capture("timePicker12h_" + (ja ? "japanese" : "chinese") + suffix, localized, size, size, 0);
                if (!"period".equals(localized.keyFor(wheelAt(localized, 0))))
                    throw new AssertionError("Period order " + locale);
                for (int h = 0; h < 24; h++) {
                    localized.setTime(h, 59);
                    am.restoreSelection(localized.saveSelection());
                    if (localized.getHour() != h || am.getHour() != h || am.getMinute() != 59 || am.activeIndex() != 2)
                        throw new AssertionError("Locale switch at " + h + " " + locale);
                }
            }
            WearDurationPicker timer = new WearDurationPicker(screen);
            timer.setInitialDuration(0);
            capture("durationPicker_minimumDuration_initialZeroInvalidState" + suffix, timer, size, size, 0);
            timer.setDuration(8130);
            timer.advance();
            capture("durationPicker_hoursMinutesSeconds_minutesFocused" + suffix, timer, size, size, 0);
            timer.advance();
            capture("durationPicker_hoursMinutesSeconds_secondsFocused" + suffix, timer, size, size, 0);
        }
    }

    private void checkDateBounds(Context c) {
        for (boolean large : new boolean[]{false, true}) {
            Configuration config = new Configuration(c.getResources().getConfiguration());
            config.screenWidthDp = config.screenHeightDp = large ? 228 : 192;
            Context screen = c.createConfigurationContext(config);
            int size = large ? 599 : 504;
            String suffix = large ? "_LARGE" : "_SMALL";
            WearDatePicker dmy = new WearDatePicker(screen, null, WearDatePicker.Type.DAY_MONTH_YEAR);
            dmy.setDate(2024, 8, 15);
            capture("datePicker_dayMonthYear" + suffix, dmy, size, size, 0);
            dmy.advance();
            capture("datePicker_dayMonthYear_monthFocused" + suffix, dmy, size, size, 0);
            dmy.advance();
            capture("datePicker_dayMonthYear_yearFocused" + suffix, dmy, size, size, 0);
            WearDatePicker ymd = new WearDatePicker(screen, null, WearDatePicker.Type.YEAR_MONTH_DAY);
            ymd.setDate(2024, 8, 15);
            capture("datePicker_yearMonthDay" + suffix, ymd, size, size, 0);
            if (large) {
                WearDatePicker mdy = new WearDatePicker(screen, null, WearDatePicker.Type.MONTH_DAY_YEAR);
                mdy.setDate(2024, 8, 15);
                capture("datePicker_monthDayYear_LARGE", mdy, size, size, 0);
            }
        }
        WearDatePicker date = new WearDatePicker(c, null, WearDatePicker.Type.DAY_MONTH_YEAR);
        date.setDate(2025, 1, 1);
        date.setRange(1900, 1, 1, 2024, 8, 15);
        capture("datePicker_dayMonthYear_maxDate", date, 504, 504, 0);
        if (date.getYear() != 2024 || date.getMonth() != 8 || date.getDay() != 15)
            throw new AssertionError("Upper date bound");
        date.setRange(2024, 8, 15, 2100, 12, 31);
        capture("datePicker_dayMonthYear_minDate", date, 504, 504, 0);
        date.setRange(2024, 1, 15, 2024, 1, 15);
        capture("datePicker_dayMonthYear_single_day_valid", date, 504, 504, 0);
        try {
            date.setDate(2024, 1, 16);
            throw new AssertionError("Accepted outside date");
        } catch (IllegalArgumentException expected) {}
        try {
            date.setRange(2025, 1, 1, 2024, 12, 31);
            throw new AssertionError("Accepted reversed bounds");
        } catch (IllegalArgumentException expected) {}
        if (date.getDay() != 15 || !date.isDateValid()) throw new AssertionError("Date mutated on rejection");
        WearDatePicker single = new WearDatePicker(c, null, WearDatePicker.Type.YEAR_MONTH_DAY);
        single.setRange(2024, 1, 1, 2024, 12, 31);
        single.setDate(2024, 9, 15);
        capture("datePicker_yearMonthDay_single_year_option", single, 504, 504, 0);
        single.setRange(2024, 11, 1, 2025, 2, 28);
        single.restoreSelection(date.saveSelection());
        if (single.getMonth() != 11 || single.getDay() != 1 || single.activeIndex() != 2)
            throw new AssertionError("Restored out-of-bounds date or wrong field");
    }

    private void checkPickers(Context c) {
        Configuration chinese = new Configuration(c.getResources().getConfiguration());
        chinese.setLocale(java.util.Locale.SIMPLIFIED_CHINESE);
        Context zh = c.createConfigurationContext(chinese);
        WearTimePicker period = new WearTimePicker(zh, null, WearTimePicker.Type.HOURS_MINUTES_AM_PM);
        period.setTime(8, 30);
        capture("cnMorning", period, 504, 504, 0);
        period.setTime(14, 30);
        period.advance();
        capture("cnPeriod", period, 504, 504, 0);
        WearDatePicker month = new WearDatePicker(zh, null, WearDatePicker.Type.YEAR_MONTH_DAY);
        month.setDate(2026, 12, 20);
        capture("cnYear", month, 504, 504, 0);
        month.advance();
        capture("cnMonth", month, 504, 504, 0);
        month.advance();
        capture("cnDay", month, 504, 504, 0);
        assertLabelPositions(period);
        assertLabelPositions(month);
        WearTimePicker am = new WearTimePicker(c, null, WearTimePicker.Type.HOURS_MINUTES_AM_PM);
        for (int h : new int[]{0, 12, 23, 11}) {
            am.setTime(h, 59);
            capture("period" + h, am, 504, 504, 0);
            if (am.getHour() != h || am.getMinute() != 59) throw new AssertionError("AM/PM " + h);
        }
        WearTimePicker time = new WearTimePicker(c, null, WearTimePicker.Type.HOURS_MINUTES_SECONDS);
        am.setTime(14, 23);
        capture("timePicker12h_SMALL", am, 504, 504, 0);
        time.setTime(14, 23, 37);
        capture("timePicker24h_withSeconds_SMALL", time, 504, 504, 0);
        time.setTime(23, 59, 58);
        capture("seconds", time, 504, 504, 0);
        if (time.getSecond() != 58) throw new AssertionError("Second");
        WearDatePicker date = new WearDatePicker(c);
        date.setDate(2024, 8, 15);
        capture("datePicker_monthDayYear_SMALL", date, 504, 504, 0);
        date.setDate(2024, 2, 29);
        capture("leap", date, 504, 504, 0);
        if (date.getDay() != 29 || date.getMonth() != 2 || date.getYear() != 2024)
            throw new AssertionError("Leap date");
        try {
            date.setDate(2100, 2, 29);
            throw new AssertionError("Invalid leap date accepted");
        } catch (IllegalArgumentException expected) {}
        boolean[] confirmed = {false};
        date.setOnDatePickedListener((y,m,d) -> confirmed[0] = y == 2024 && m == 2 && d == 29);
        date.confirm.performClick();
        date.confirm.performClick();
        if (confirmed[0] || date.activeIndex() != 2) throw new AssertionError("Date advance");
        date.confirm.performClick();
        if (!confirmed[0]) throw new AssertionError("Date confirmation");
        WearDurationPicker duration = new WearDurationPicker(c);
        duration.setDuration(8130);
        capture("durationPicker_hoursMinutesSeconds_SMALL", duration, 504, 504, 0);
        WearDurationPicker longTimer = new WearDurationPicker(c);
        longTimer.setRange(0, 359999);
        longTimer.setDuration(359999);
        if (longTimer.getDuration() != 359999) throw new AssertionError("99 hours");
        WearDurationPicker hm = new WearDurationPicker(c, null, WearDurationPicker.Type.HOURS_MINUTES);
        hm.setRange(61, 179);
        hm.setInitialDuration(119);
        if (hm.getDuration() != 60 || hm.isDurationValid()) throw new AssertionError("Rounded minimum");
        hm.setInitialDuration(179);
        if (!hm.isDurationValid() || hm.getDuration() != 120) throw new AssertionError("Rounded maximum");
        WearPicker cycle = new WearPicker(c);
        cycle.setRepeatOptions(true);
        cycle.setValidOptions(10, 30);
        cycle.setValue(59);
        if (cycle.nearestValidValue() != 10) throw new AssertionError("Reverse wrap");
        cycle.setValue(50);
        if (cycle.nearestValidValue() != 30) throw new AssertionError("Equal distance");
        duration.setRange(1, 60);
        if (duration.confirm.isEnabled() || duration.confirm.performClick())
            throw new AssertionError("Invalid duration accepted");
        duration.setDuration(30);
        if (!duration.confirm.isEnabled()) throw new AssertionError("Duration action still disabled");
        for (WearDurationPicker.Type type : WearDurationPicker.Type.values()) {
            WearDurationPicker picker = new WearDurationPicker(c, null, type);
            picker.setDuration(3540);
            capture("duration" + type, picker, 504, 504, 0);
            if (picker.getDuration() != 3540) throw new AssertionError("Duration");
        }
    }

    private void checkIndicators(Context c) {
        WearProgress progress = new WearProgress(c);
        progress.setSegmentCount(8);
        progress.setProgress(53);
        capture("segmented", progress, 252, 252, 0);
        progress.setIndeterminate(true);
        capture("spinner", progress, 64, 64, 0);
        progress.setLoadingArc(true);
        capture("arc", progress, 410, 410, 0);
        progress.setIndeterminate(false);
        if (progress.getProgress() != 53) throw new AssertionError("Lost progress");
        WearStepper stepper = new WearStepper(c);
        stepper.setRange(0, 2);
        capture("stepperStart", stepper, 504, 504, 0);
        View plus = ((android.view.ViewGroup) stepper.getChildAt(0)).getChildAt(0);
        View minus = ((android.view.ViewGroup) stepper.getChildAt(2)).getChildAt(0);
        if (plus.getBottom() > stepper.getChildAt(0).getHeight() || minus.getTop() < 0)
            throw new AssertionError("Stepper clipped by row");
        if (minus.isEnabled()) throw new AssertionError("Below minimum");
        plus.performClick();
        plus.performClick();
        if (stepper.getValue() != 2 || plus.isEnabled()) throw new AssertionError("Above maximum");
        stepper.setEnabled(false);
        if (minus.isEnabled()) throw new AssertionError("Stepper still enabled");
        stepper.setCenterContent(null);
        capture("stepper_disabled_SMALL", stepper, 504, 504, 0);
        stepper.setEnabled(true);
        capture("stepper_with_increase_button_disabled_SMALL", stepper, 504, 504, 0);
        stepper.setValue(0);
        capture("stepper_with_decrease_button_disabled_SMALL", stepper, 504, 504, 0);
        stepper.setValue(1);
        capture("stepper_no_content_SMALL", stepper, 504, 504, 0);
        WearButton demo = new WearButton(c).setVariant(WearButton.Variant.TONAL).setLabel("Demo");
        demo.setLayoutParams(new android.view.ViewGroup.LayoutParams(Ui.dp(c, 146), -2));
        stepper.setCenterContent(demo);
        capture("stepper_with_content_SMALL", stepper, 504, 504, 0);
        WearLevelIndicator gauge = new WearLevelIndicator(c);
        gauge.setLevel(.65f);
        capture("level", gauge, 504, 504, 0);
    }

    private void checkPager(Context c) {
        for (boolean vertical : new boolean[]{false, true}) {
            WearPager pager = new WearPager(c);
            pager.setVertical(vertical);
            for (int color : new int[]{Color.RED, Color.BLUE, Color.GREEN}) {
                View page = new View(c);
                page.setBackgroundColor(color);
                pager.addPage(page);
            }
            capture("pagerStart", pager, 504, 504, 0);
            pager.beginDrag();
            pager.drag(-252);
            capture(vertical ? "pagerVertical" : "pagerHorizontal", pager, 504, 504, 0);
            View first = pager.getChildAt(0);
            if (Math.abs(first.getScaleX() - .775f) > .001f ||
                    (vertical ? first.getPivotY() : first.getPivotX()) != 504)
                throw new AssertionError("Incorrect pager pivot or scale");
            pager.release(0, false);
            if (pager.getCurrentPage() != 1) throw new AssertionError("Page not committed");
            pager.setCurrentPage(1, false);
            pager.beginDrag();
            pager.drag(410);
            pager.release(2000, true);
            if (pager.getCurrentPage() != 1) throw new AssertionError("Cancelled drag changed page");
            pager.setCurrentPage(1, false);
        }
    }

    private void checkEntrance(Context context) {
        // Render the first composite before the animation clock starts.
        WearNavigator stack = new WearNavigator(context);
        View first = new View(context);
        first.setBackgroundColor(Color.RED);
        stack.push(first);
        View second = new View(context);
        second.setBackgroundColor(Color.BLUE);
        stack.push(second);
        int spec = View.MeasureSpec.makeMeasureSpec(504, View.MeasureSpec.EXACTLY);
        stack.measure(spec, spec);
        stack.layout(0, 0, 504, 504);
        Bitmap frame = Bitmap.createBitmap(504, 504, Bitmap.Config.ARGB_8888);
        stack.draw(new Canvas(frame));
        int center = frame.getPixel(252, 252);
        if (Color.red(center) < 200 || Color.blue(center) < 10)
            throw new AssertionError("Blank or missing screen during entrance");
        if (frame.getPixel(80, 80) != Color.RED)
            throw new AssertionError("Incoming page is not clipped to a circle");
        stack.setPageFactory((route, state) -> {
            View next = new View(context);
            next.setBackgroundColor(Color.GREEN);
            return next;
        });
        stack.navigate("direct", new Bundle(), false);
        stack.measure(spec, spec);
        stack.layout(0, 0, 504, 504);
        stack.draw(new Canvas(frame));
        if (frame.getPixel(252, 252) != Color.GREEN || second.getVisibility() == View.VISIBLE)
            throw new AssertionError("Direct entrance still blends pages");
        frame.recycle();
    }

    private void checkEdge(Context context) {
        EdgeButton edge = new EdgeButton(context);
        edge.setLayoutParams(new android.widget.FrameLayout.LayoutParams(-1, -2));
        edge.setText("A long label for the bottom action with enough words to fill more than three lines");
        int width = View.MeasureSpec.makeMeasureSpec(504, View.MeasureSpec.EXACTLY);
        for (EdgeButton.Size size : EdgeButton.Size.values()) {
            edge.setSize(size);
            edge.measure(width, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            edge.layout(0, 0, 504, edge.getMeasuredHeight());
            android.text.Layout layout = edge.getLayout();
            if (edge.getMeasuredHeight() != edge.preferredHeight() || edge.getMaxLines() != size.lines
                    || layout.getLineCount() != size.lines || layout.getEllipsisCount(size.lines - 1) == 0)
                throw new AssertionError("Edge text limit " + size + " lines=" + layout.getLineCount());
        }
        edge.setSize(EdgeButton.Size.SMALL);
        edge.setText("Text");
        int height = edge.preferredHeight();
        edge.measure(View.MeasureSpec.makeMeasureSpec(504, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        edge.layout(0, 0, 504, height);
        Bitmap frame = Bitmap.createBitmap(504, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(frame);
        edge.setOnClickListener(v -> {});
        if (edgeTouch(edge, MotionEvent.ACTION_DOWN, 2, height / 2))
            throw new AssertionError("Transparent corner intercepted a tap");
        if (!edgeTouch(edge, MotionEvent.ACTION_DOWN, 252, height / 2))
            throw new AssertionError("Missing center hit");
        edge.fitBottom(0);
        edge.fitBottom(height);
        if (edge.isPressed() || edgeTouch(edge, MotionEvent.ACTION_UP, 252, height / 2))
            throw new AssertionError("Resurrected edge press");
        edge.setInsetFocusRing(true);
        edge.setFocusRingColor(Color.GREEN);
        edge.setFocusableInTouchMode(true);
        if (!edge.requestFocus()) throw new AssertionError("Missing edge focus");
        edge.draw(canvas);
        int point = Ui.dp(context, 4);
        if (frame.getPixel(252, point) != Color.GREEN) throw new AssertionError("Missing edge focus outline");
        edge.setInsetFocusRing(false);
        edge.clearFocus();
        for (int available : new int[]{0, 79, Ui.dp(context, 38), height, Ui.dp(context, 38), 79, 0}) {
            edge.fitBottom(available);
            frame.eraseColor(Color.BLACK);
            edge.draw(canvas);
            if ((frame.getPixel(252, height - 20) != Color.BLACK) != (available > 0))
                throw new AssertionError("Missing or stale edge background at " + available);
            if (frame.getPixel(252, 20) != Color.BLACK && available != height)
                throw new AssertionError("Edge overlaps content");
            android.view.accessibility.AccessibilityNodeInfo node =
                    android.view.accessibility.AccessibilityNodeInfo.obtain();
            edge.onInitializeAccessibilityNodeInfo(node);
            if (!"android.widget.Button".contentEquals(node.getClassName())
                    || node.isClickable() != (available == height))
                throw new AssertionError("Edge accessibility at " + available);
            node.recycle();
            if (edge.performClick() != (available == height))
                throw new AssertionError("Hidden action still clickable");
        }
    }

    private boolean edgeTouch(EdgeButton edge, int action, int x, int y) {
        long now = android.os.SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(now, now, action, x, y, 0);
        try { return edge.dispatchTouchEvent(e); }
        finally { e.recycle(); }
    }

    // Draw consecutive positions in one UI callback. Waiting for an animation
    // frame between samples would hide a thumb that trails the viewport.
    private void checkScrollTracking(View owner) {
        if (!owner.isShown()) throw new AssertionError("Scrollbar test requires a visible view");
        ScrollIndicator indicator = new ScrollIndicator(owner);
        Bitmap frame = Bitmap.createBitmap(owner.getWidth(), owner.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(frame);
        int[] pixels = new int[frame.getWidth() * frame.getHeight()];
        try {
            float previous = -1;
            float lastPosition = -1;
            for (float position : new float[]{0, .25f, .5f, .75f, 1, .5f, 0}) {
                frame.eraseColor(Color.BLACK);
                indicator.show();
                indicator.draw(canvas, position, .35f);
                long sum = 0;
                int count = 0;
                int width = frame.getWidth();
                frame.getPixels(pixels, 0, width, 0, 0, width, frame.getHeight());
                for (int i = 0; i < pixels.length; i++) {
                    if (Color.red(pixels[i]) > 120) { sum += i / width; count++; }
                }
                if (count == 0) throw new AssertionError("Missing scroll thumb");
                float center = sum / (float) count;
                if ((center - previous) * (position - lastPosition) <= 0
                        || (position == 0 && center >= owner.getHeight()/2f)
                        || (position == 1 && center <= owner.getHeight()/2f))
                    throw new AssertionError("Stale thumb at " + position + ": " + previous + " -> " + center);
                previous = center;
                lastPosition = position;
            }
        } finally {
            indicator.reset();
            frame.recycle();
        }
    }

    private void checkWheelHandoff() {
        PickerTestActivity host = (PickerTestActivity) startActivitySync(
                new android.content.Intent(getTargetContext(), PickerTestActivity.class)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
        waitForIdleSync();
        WearTimePicker time = host.time;
        runOnMainSync(() -> checkScrollTracking(time));
        android.view.ViewGroup fields = (android.view.ViewGroup) time.getChildAt(1);
        WearPicker hour = (WearPicker) fields.getChildAt(0);
        WearPicker minute = (WearPicker) fields.getChildAt(2);
        WearPicker second = (WearPicker) fields.getChildAt(4);
        int[] frozen = new int[2];
        runOnMainSync(() -> hour.fling(3000));
        android.os.SystemClock.sleep(65);
        runOnMainSync(() -> {
            frozen[0] = hour.getValue();
            time.advance();
            assertCentered(hour, frozen[0]);
            minute.fling(-2200);
        });
        android.os.SystemClock.sleep(90);
        runOnMainSync(() -> {
            assertCentered(hour, frozen[0]);
            minute.scrollListBy(minute.centerError() + minute.getChildAt(0).getHeight() / 2);
            frozen[1] = minute.getValue();
            time.advance();
            assertCentered(minute, frozen[1]);
            second.fling(1200);
        });
        android.os.SystemClock.sleep(1400);
        runOnMainSync(() -> {
            assertCentered(hour, frozen[0]);
            assertCentered(minute, frozen[1]);
            assertCentered(second, second.getValue());
            time.setTime(23, 59, 59);
        });
        waitForIdleSync();
        for (int direction : new int[]{1, -1}) {
            runOnMainSync(() -> {
                assertCentered(second, direction > 0 ? 59 : 0);
                int pitch = second.getChildAt(0).getHeight();
                int slop = android.view.ViewConfiguration.get(host).getScaledTouchSlop();
                long now = android.os.SystemClock.uptimeMillis();
                int move = -direction * (slop + pitch * 3 / 4);
                sendTouch(time, second, MotionEvent.ACTION_DOWN, now - 350, now - 350, 0);
                sendTouch(time, second, MotionEvent.ACTION_MOVE, now - 350, now - 250, move);
                sendTouch(time, second, MotionEvent.ACTION_MOVE, now - 350, now - 50, move);
                sendTouch(time, second, MotionEvent.ACTION_UP, now - 350, now, move);
            });
            android.os.SystemClock.sleep(350);
            runOnMainSync(() -> {
                assertCentered(second, direction > 0 ? 0 : 59);
                assertCentered(minute, 59);
                assertCentered(hour, 23);
            });
        }
        runOnMainSync(() -> {
            second.scrollListBy(second.getChildAt(0).getHeight() / 2 + 1);
            touch(time, minute, MotionEvent.ACTION_DOWN);
            assertCentered(second, 0);
            minute.scrollListBy(minute.getChildAt(0).getHeight() / 2 + 1);
            touch(time, minute, MotionEvent.ACTION_CANCEL);
            touch(time, hour, MotionEvent.ACTION_DOWN);
            touch(time, hour, MotionEvent.ACTION_CANCEL);
        });
        android.os.SystemClock.sleep(350);
        runOnMainSync(() -> {
            assertCentered(second, 0);
            assertCentered(minute, 0);
            assertCentered(hour, 23);
        });
        checkBoundedDuration(host);
        checkChineseColumns(host);
        checkMonthTransitions(host);
        SliderChecks.exercise(this, host);
        ProgressChecks.exercise(this, host);
        ButtonChecks.exercise(this, host);
        GroupChecks.exercise(this, host);
        checkExpandingLabel(host);
        checkPlaceholder(host);
        RefreshChecks.exercise(this, host);
        PhoneAndTextChecks.exercise(this, host);
        DialogChecks.exercise(this, host);
        GestureChecks.exercise(this, host);
        runOnMainSync(() -> OverlayChecks.exercise(host));
        ScaffoldChecks.exercise(this, host);
        runOnMainSync(host::finish);
    }

    private void checkPlaceholder(PickerTestActivity host) {
        WearPlaceholder[] ref = new WearPlaceholder[1];
        int[] presses = new int[1];
        runOnMainSync(() -> {
            WearPlaceholder slot = ref[0] = new WearPlaceholder(host);
            View child = new View(host);
            child.setBackgroundColor(Color.RED);
            child.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            child.setOnTouchListener((v, e) -> { presses[0]++; return true; });
            slot.addView(child, 160, 48);
            host.setContentView(slot, new android.view.ViewGroup.LayoutParams(-2, -2));
        });
        waitForIdleSync();
        runOnMainSync(() -> {
            WearPlaceholder slot = ref[0];
            slot.setReduceMotion(true);
            Bitmap frame = Bitmap.createBitmap(160, 48, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(frame);
            slot.draw(canvas);
            int mask = frame.getPixel(80, 24);
            if (mask == Color.RED || Color.alpha(mask) != 255 || Color.alpha(frame.getPixel(0, 0)) != 0)
                throw new AssertionError("Placeholder shape or visibility");
            tapSlot(slot);
            if (presses[0] != 0 || slot.getDescendantFocusability() != android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS)
                throw new AssertionError("Hidden child received input");
            java.util.ArrayList<View> nodes = new java.util.ArrayList<>();
            slot.addChildrenForAccessibility(nodes);
            if (!nodes.isEmpty() || slot.performClick()) throw new AssertionError("Hidden child exposed");
            slot.setLoading(false);
            slot.addChildrenForAccessibility(nodes);
            if (!nodes.contains(slot.getChildAt(0))) throw new AssertionError("Missing ready child");
            slot.draw(canvas);
            tapSlot(slot);
            if (presses[0] != 2 || frame.getPixel(80, 24) != Color.RED)
                throw new AssertionError("Placeholder did not release content");
            slot.setLoading(true);
            slot.draw(canvas);
            if (frame.getPixel(80, 24) != mask) throw new AssertionError("Reduced-motion reset");
            slot.setReduceMotion(false);
            slot.setLoading(false);
            slot.setLoading(true);
            slot.setLoading(false);
        });
        android.os.SystemClock.sleep(500);
        runOnMainSync(() -> {
            WearPlaceholder slot = ref[0];
            Bitmap frame = Bitmap.createBitmap(160, 48, Bitmap.Config.ARGB_8888);
            slot.draw(new Canvas(frame));
            if (slot.isLoading() || slot.getWidth() != 160 || slot.getHeight() != 48
                    || frame.getPixel(0, 0) != Color.RED) throw new AssertionError("Stale loading state");
        });
    }

    private void tapSlot(View slot) {
        long now = android.os.SystemClock.uptimeMillis();
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            MotionEvent event = MotionEvent.obtain(now, now, action, 80, 24, 0);
            try { slot.dispatchTouchEvent(event); }
            finally { event.recycle(); }
        }
    }

    private void checkExpandingLabel(PickerTestActivity host) {
        WearExpandingLabel[] ref = new WearExpandingLabel[1];
        java.util.List<Integer> heights = new java.util.ArrayList<>();
        runOnMainSync(() -> {
            WearExpandingLabel label = ref[0] = new WearExpandingLabel(host);
            label.setText("One");
            label.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> heights.add(b - t));
            host.setContentView(label, new android.view.ViewGroup.LayoutParams(-1, -2));
        });
        waitForIdleSync();
        runOnMainSync(() -> ref[0].setText("One\nTwo\nThree"));
        android.os.SystemClock.sleep(650);
        runOnMainSync(() -> {
            int first = heights.get(0), last = ref[0].getHeight();
            if (last <= first) throw new AssertionError("Label did not expand " + heights);
            boolean intermediate = false;
            for (int h : heights) if (h > first && h < last) intermediate = true;
            if (!WearMotion.reduced(host) && android.os.Build.VERSION.SDK_INT >= 26
                    && android.animation.ValueAnimator.areAnimatorsEnabled()
                    && !intermediate) throw new AssertionError("Missing expansion frames " + heights);
            ref[0].setText("One");
        });
        android.os.SystemClock.sleep(80);
        runOnMainSync(() -> ref[0].setText("One\nTwo"));
        android.os.SystemClock.sleep(600);
        runOnMainSync(() -> {
            if (ref[0].getLineCount() != 2 || ref[0].getHeight() != ref[0].getLayout().getHeight())
                throw new AssertionError("Label reversal " + heights);
            ref[0].setReduceMotion(true);
            ref[0].setText("One");
        });
        waitForIdleSync();
        runOnMainSync(() -> {
            if (ref[0].getHeight() != heights.get(0)) throw new AssertionError("Reduced label " + heights);
        });
    }

    private void checkMonthTransitions(PickerTestActivity host) {
        WearDatePicker[] group = new WearDatePicker[1];
        runOnMainSync(() -> {
            WearDatePicker date = new WearDatePicker(host, null, WearDatePicker.Type.YEAR_MONTH_DAY);
            date.setRange(2024, 1, 1, 2024, 12, 31);
            date.setDate(2024, 1, 31);
            group[0] = date;
            host.setContentView(date);
        });
        waitForIdleSync();
        WearDatePicker date = group[0];
        WearPicker month = wheelAt(date, 2), day = wheelAt(date, 4);
        runOnMainSync(date::advance);
        android.os.SystemClock.sleep(350);
        runOnMainSync(() -> month.smoothScrollBy(2 * month.getChildAt(0).getHeight(), 360));
        android.os.SystemClock.sleep(740);
        runOnMainSync(() -> {
            if (date.getMonth() != 3 || date.getDay() != 31) throw new AssertionError("Lost March 31");
            assertCentered(day, 31);
            date.setRange(2024, 2, 20, 2024, 3, 10);
            date.setDate(2024, 2, 29);
        });
        waitForIdleSync();
        runOnMainSync(() -> month.smoothScrollBy(-month.getChildAt(0).getHeight(), 130));
        android.os.SystemClock.sleep(800);
        runOnMainSync(() -> {
            if (date.getMonth() != 2 || date.getDay() != 29 || !date.isDateValid())
                throw new AssertionError("Month failed to return to February");
            date.advance();
            date.setDate(2024, 3, 10);
        });
        android.os.SystemClock.sleep(350);
        int[] confirmed = new int[1];
        runOnMainSync(() -> {
            date.setOnDatePickedListener((y, m, d) -> confirmed[0] = d);
            saveWindow("boundedMarch", date);
            touch(date, day, MotionEvent.ACTION_DOWN);
            // Release just past halfway to 11. Snapping to 11 before correcting
            // to 10 would move farther down the list on the first frames.
            int pitch = day.getChildAt(0).getHeight();
            day.scrollListBy(pitch * 3 / 5);
            int limit = day.getChildAt(0).getTop();
            int first = day.getFirstVisiblePosition();
            day.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
                @Override public boolean onPreDraw() {
                    int travel = (day.getFirstVisiblePosition() - first) * pitch
                            + limit - day.getChildAt(0).getTop();
                    if (travel > 1) throw new AssertionError("Snapped toward invalid day " + travel);
                    if (day.getValue() == 10 && day.centerError() == 0)
                        day.getViewTreeObserver().removeOnPreDrawListener(this);
                    return true;
                }
            });
            if (date.isDateValid() || date.confirm.isEnabled() || date.confirm.performClick() || confirmed[0] != 0)
                throw new AssertionError("Invalid day confirmed");
            touch(date, day, MotionEvent.ACTION_CANCEL);
        });
        android.os.SystemClock.sleep(740);
        runOnMainSync(() -> {
            assertCentered(day, 10);
            date.confirm.performClick();
            if (confirmed[0] != 10) throw new AssertionError("Corrected date callback");
            WearDatePicker reduced = new WearDatePicker(new WearTheme.Scope(host).reduceMotion(true),
                    null, WearDatePicker.Type.YEAR_MONTH_DAY);
            reduced.setRange(2024, 2, 20, 2024, 3, 10);
            reduced.setDate(2024, 3, 10);
            reduced.advance();
            reduced.advance();
            group[0] = reduced;
            host.setContentView(reduced);
        });
        waitForIdleSync();
        WearPicker reducedDay = wheelAt(group[0], 4);
        runOnMainSync(() -> {
            touch(group[0], reducedDay, MotionEvent.ACTION_DOWN);
            reducedDay.scrollListBy(reducedDay.getChildAt(0).getHeight());
            touch(group[0], reducedDay, MotionEvent.ACTION_CANCEL);
        });
        android.os.SystemClock.sleep(200);
        runOnMainSync(() -> {
            assertCentered(reducedDay, 10);
            if (!group[0].confirm.isEnabled()) throw new AssertionError("Reduced date action disabled");
        });
    }

    private void checkChineseColumns(PickerTestActivity host) {
        Configuration config = new Configuration(host.getResources().getConfiguration());
        config.setLocale(java.util.Locale.SIMPLIFIED_CHINESE);
        Context zh = host.createConfigurationContext(config);
        WearPickerGroup[] group = new WearPickerGroup[1];
        runOnMainSync(() -> {
            WearTimePicker time = new WearTimePicker(zh, null, WearTimePicker.Type.HOURS_MINUTES_AM_PM);
            time.setTime(8, 30);
            group[0] = time;
            host.setContentView(time);
        });
        waitForIdleSync();
        android.os.SystemClock.sleep(120);
        runOnMainSync(() -> {
            assertLabelPositions(group[0]);
            WearPicker period = wheelAt(group[0], 0);
            if (!android.text.TextUtils.isEmpty(((android.widget.TextView) group[0].getChildAt(0)).getText())
                    || !android.text.TextUtils.isEmpty(group[0].headingFor(period))
                    || android.text.TextUtils.isEmpty(period.getContentDescription()))
                throw new AssertionError("Period should have semantics but no visible heading");
            period.smoothScrollBy(period.getChildAt(0).getHeight(), 150);
        });
        android.os.SystemClock.sleep(500);
        runOnMainSync(() -> {
            WearTimePicker time = (WearTimePicker) group[0];
            if (time.getHour() != 20) throw new AssertionError("Period failed to reach PM: " + time.getHour());
            time.advance();
        });
        android.os.SystemClock.sleep(350);
        runOnMainSync(() -> saveWindow("periodAfterSwitch", group[0]));
        for (WearDatePicker.Type order : WearDatePicker.Type.values())
            checkDateOrder(host, zh, order);
    }

    private void checkDateOrder(PickerTestActivity host, Context zh, WearDatePicker.Type order) {
        WearDatePicker[] group = new WearDatePicker[1];
        runOnMainSync(() -> {
            WearDatePicker date = new WearDatePicker(zh, null, order);
            date.setDate(2024, 1, 31);
            group[0] = date;
            host.setContentView(date);
        });
        waitForIdleSync();
        int column = order.order.indexOf('M');
        runOnMainSync(() -> {
            while (group[0].activeIndex() < column) group[0].advance();
        });
        android.os.SystemClock.sleep(400);
        runOnMainSync(() -> {
            WearPicker month = wheelAt(group[0], 2 * column);
            if (!"month".equals(group[0].keyFor(month))) throw new AssertionError("Month order");
            month.smoothScrollBy(month.getChildAt(0).getHeight(), 160);
        });
        android.os.SystemClock.sleep(520);
        runOnMainSync(() -> {
            WearDatePicker date = group[0];
            if (date.getMonth() != 2 || date.getDay() != 29)
                throw new AssertionError("Jan 31 to Feb 29: " + date.getMonth() + "/" + date.getDay());
            saveWindow("monthBeforeSwitch" + order, date);
            date.confirm.performClick();
        });
        android.os.SystemClock.sleep(400);
        runOnMainSync(() -> {
            saveWindow("monthAfterSwitch" + order, group[0]);
            WearPicker month = wheelAt(group[0], 2 * column);
            touch(group[0], month, MotionEvent.ACTION_DOWN);
            touch(group[0], month, MotionEvent.ACTION_CANCEL);
        });
        android.os.SystemClock.sleep(380);
        runOnMainSync(() -> {
            if (group[0].activeIndex() != column) throw new AssertionError("Return to month");
            saveWindow("monthReturn" + order, group[0]);
        });
    }

    private WearPicker wheelAt(WearPickerGroup group, int child) {
        return (WearPicker) ((android.view.ViewGroup) group.getChildAt(1)).getChildAt(child);
    }

    private void saveWindow(String name, WearPickerGroup group) {
        Bitmap bitmap = Bitmap.createBitmap(group.getWidth(), group.getHeight(), Bitmap.Config.ARGB_8888);
        group.draw(new Canvas(bitmap));
        assertLabelPositions(group);
        try (FileOutputStream file = getTargetContext().openFileOutput(name + ".png", Context.MODE_PRIVATE)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, file)) throw new IOException(name);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } finally { bitmap.recycle(); }
    }

    private void checkBoundedDuration(PickerTestActivity host) {
        WearDurationPicker[] view = new WearDurationPicker[1];
        runOnMainSync(() -> {
            WearDurationPicker timer = new WearDurationPicker(host, null, WearDurationPicker.Type.MINUTES_SECONDS);
            timer.setRange(90, 330);
            timer.setInitialDuration(0);
            view[0] = timer;
            host.setContentView(timer);
        });
        waitForIdleSync();
        WearDurationPicker timer = view[0];
        android.view.ViewGroup fields = (android.view.ViewGroup) timer.getChildAt(1);
        WearPicker minute = (WearPicker) fields.getChildAt(0);
        WearPicker second = (WearPicker) fields.getChildAt(2);
        runOnMainSync(() -> {
            if (timer.confirm.isEnabled() || timer.getDuration() != 0) throw new AssertionError("Initial duration");
            timer.advance();
            second.smoothScrollBy(second.getChildAt(0).getHeight(), 120);
        });
        android.os.SystemClock.sleep(950);
        runOnMainSync(() -> {
            assertCentered(minute, 1);
            assertCentered(second, 59); // 01 wraps back two steps to the nearest valid second.
            if (!timer.confirm.isEnabled()) throw new AssertionError("Minimum duration");
            timer.setDuration(330);
        });
        waitForIdleSync();
        runOnMainSync(() -> second.smoothScrollBy(second.getChildAt(0).getHeight(), 100));
        android.os.SystemClock.sleep(200);
        runOnMainSync(() -> {
            touch(timer, minute, MotionEvent.ACTION_DOWN);
            touch(timer, minute, MotionEvent.ACTION_CANCEL);
        });
        android.os.SystemClock.sleep(650);
        runOnMainSync(() -> {
            assertCentered(minute, 5);
            assertCentered(second, 30);
            Bundle saved = timer.saveSelection();
            timer.setInitialDuration(0);
            timer.restoreSelection(saved);
            if (!timer.isDurationValid() || timer.getDuration() != 330 || timer.activeIndex() != 0)
                throw new AssertionError("Restored training duration");
        
        });
    }

    private void touch(WearPickerGroup group, WearPicker wheel, int action) {
        long now = android.os.SystemClock.uptimeMillis();
        sendTouch(group, wheel, action, now, now, 0);
    }

    private void sendTouch(WearPickerGroup group, WearPicker wheel, int action, long down, long when, int dy) {
        View fields = group.getChildAt(1);
        MotionEvent event = MotionEvent.obtain(down, when, action,
                fields.getX() + wheel.getX() + wheel.getWidth() / 2f,
                fields.getY() + wheel.getHeight() / 2f + dy, 0);
        try { group.dispatchTouchEvent(event); }
        finally { event.recycle(); }
    }

    private void assertCentered(WearPicker wheel, int expected) {
        boolean visible = false;
        for (int i = 0; i < wheel.getChildCount(); i++) {
            android.widget.TextView row = (android.widget.TextView) wheel.getChildAt(i);
            if (row.getTop() == wheel.getPaddingTop() && Integer.parseInt(row.getText().toString()) == expected)
                visible = true;
        }
        if (!visible || wheel.getValue() != expected || wheel.centerError() != 0)
            throw new AssertionError(wheel.getContentDescription() + " expected " + expected
                    + " got " + wheel.getValue() + " offset " + wheel.centerError());
    }

    private void checkSplitTargets(WearSplitButton row, boolean rtl) {
        View label = row.getChildAt(0), control = row.getChildAt(1);
        if (label.getWidth() <= 0 || (control.getLeft() < label.getLeft()) != rtl)
            throw new AssertionError("Split target direction");
        int left = rtl ? control.getRight() : label.getRight();
        int right = rtl ? label.getLeft() : control.getLeft();
        if (right - left != Ui.dp(row.getContext(), 2)) throw new AssertionError("Split gap");
        int[] hit = new int[1];
        label.setOnTouchListener((v, event) -> { hit[0] = 1; return true; });
        control.setOnTouchListener((v, event) -> { hit[0] = 2; return true; });
        for (int x : new int[]{left - 1, (left + right) / 2, right}) {
            hit[0] = 0;
            long now = android.os.SystemClock.uptimeMillis();
            for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_CANCEL}) {
                MotionEvent event = MotionEvent.obtain(now, now, action, x, row.getHeight() / 2f, 0);
                try { row.dispatchTouchEvent(event); }
                finally { event.recycle(); }
            }
            int expected = x == left - 1 ? (rtl ? 2 : 1) : x == right ? (rtl ? 1 : 2) : 0;
            if (hit[0] != expected) throw new AssertionError("Split hit target at " + x);
        }
        label.setOnTouchListener(null);
        control.setOnTouchListener(null);
    }

    private Bitmap renderChoice(WearButton choice) {
        choice.measure(View.MeasureSpec.makeMeasureSpec(420, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(137, View.MeasureSpec.EXACTLY));
        choice.layout(0, 0, 420, 137);
        Bitmap result = Bitmap.createBitmap(420, 137, Bitmap.Config.ARGB_8888);
        choice.draw(new Canvas(result));
        return result;
    }

    private void checkButtons(Context c) {
        WearButton choice = new WearButton(c).setVariant(WearButton.Variant.CHECKBOX);
        choice.setReduceMotion(true);
        choice.setChecked(true);
        WearButton reused = new WearButton(c);
        reused.setChecked(true);
        reused.setVariant(WearButton.Variant.CHECKBOX);
        if (!renderChoice(choice).sameAs(renderChoice(reused)))
            throw new AssertionError("Changing variant lost the checked mark");
        android.os.Parcelable savedChoice = choice.onSaveInstanceState();
        choice.setChecked(false);
        choice.onRestoreInstanceState(savedChoice);
        if (!choice.isChecked()) throw new AssertionError("Checkbox restore");
        choice.setEnabled(false);
        if (choice.performClick() || !choice.isChecked()) throw new AssertionError("Disabled checkbox");
        WearSplitButton row = new WearSplitButton(c).setLabel("Alert");
        if (row.getChildAt(0).isFocusable()) throw new AssertionError("Inactive label takes focus");
        row.setReduceMotion(true);
        int[] events = new int[2];
        row.setOnLabelClickListener(v -> events[0]++);
        if (!row.getChildAt(0).isFocusable()) throw new AssertionError("Label action missing focus");
        row.setOnCheckedChangeListener((v, on) -> events[1]++);
        row.getChildAt(0).performClick();
        if (row.isChecked() || events[0] != 1 || events[1] != 0) throw new AssertionError("Label click");
        row.getChildAt(1).performClick();
        if (!row.isChecked() || events[0] != 1 || events[1] != 1) throw new AssertionError("Control click");
        row.setVariant(WearButton.Variant.RADIO);
        row.getChildAt(1).performClick();
        if (!row.isChecked() || events[1] != 1) throw new AssertionError("Radio deselected");
        row.setEnabled(false);
        if (row.getChildAt(0).isEnabled() || row.getChildAt(1).isEnabled()) throw new AssertionError("Disabled");
        for (WearButton.Variant type : new WearButton.Variant[]{
                WearButton.Variant.SWITCH, WearButton.Variant.CHECKBOX, WearButton.Variant.RADIO}) {
            boolean radio = type == WearButton.Variant.RADIO;
            boolean toggle = type == WearButton.Variant.SWITCH;
            for (int flags = 0; flags < 16; flags++) {
                boolean split = (flags & 1) != 0, checked = (flags & 2) != 0;
                boolean rtl = (flags & 4) != 0, disabled = (flags & 8) != 0;
                String title = (split ? "Split" : "") + (radio ? "RadioButton" : "ToggleButton");
                String name = (disabled ? "disabled_" : "") + (split ? "split_" : "")
                        + (radio ? "radio_button_" + (checked ? "selected" : "unselected")
                        : "toggle_button_" + (checked ? "checked" : "unchecked") + (toggle ? "_switch" : "_checkbox"))
                        + (rtl ? "_rtl" : "");
                View button = split ? new WearSplitButton(c).setVariant(type).setLabel(title)
                        .setSecondaryLabel("Secondary label") : new WearButton(c).setVariant(type)
                        .setLabel(title).setSecondaryLabel("Secondary label").setIcon(R.drawable.wear_add);
                ((android.widget.Checkable) button).setChecked(checked);
                button.setEnabled(!disabled);
                button.setLayoutDirection(rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
                int width = split ? (radio ? 540 : toggle ? 581 : 560) : (radio || toggle ? 523 : 502);
                capture(name, button, width, 137, 0);
                if (split && !disabled) checkSplitTargets((WearSplitButton) button, rtl);
            }
        }
    }

    private void checkWheel(Context context) {
        WearPicker wheel = new WearPicker(context);
        wheel.setRange(1, 60);
        wheel.setRepeatOptions(true);
        wheel.setValue(60);
        capture("wheel", wheel, 504, 450, 0);
        if (wheel.getValue() != 60) throw new AssertionError("Initial wheel position " + wheel.getValue());
        int pitch = wheel.getChildAt(0).getHeight();
        wheel.scrollListBy(pitch * 3 / 4);
        if (wheel.getValue() != 1) throw new AssertionError("Expected wrap to 1");
        int correction = wheel.centerError();
        if (correction < 1 || correction > pitch / 2) throw new AssertionError("Wrong snap: " + correction);
        wheel.scrollListBy(correction);
        if (wheel.centerError() != 0) throw new AssertionError("Wheel not centered");
        wheel.scrollListBy(-pitch);
        if (wheel.getValue() != 60) throw new AssertionError("Expected wrap back to 60");
    }

    private void checkSharedBaseline(WearPickerGroup group, String name) {
        android.view.ViewGroup fields = (android.view.ViewGroup) group.getChildAt(1);
        float baseline = Float.NaN;
        for (int i = 0; i < fields.getChildCount(); i++) {
            View field = fields.getChildAt(i);
            // Date columns outside the viewport skip dispatchDraw and its text transforms.
            float x = fields.getX() + field.getX();
            if (x >= group.getWidth() || x + field.getWidth() <= 0) continue;
            float y = field.getY();
            if (field instanceof WearPicker) {
                WearPicker wheel = (WearPicker) field;
                View center = null;
                for (int j = 0; j < wheel.getChildCount(); j++) {
                    View row = wheel.getChildAt(j);
                    if (row.getTop() == wheel.getPaddingTop()) center = row;
                }
                if (center == null || center.getScaleY() != 1f)
                    throw new AssertionError("Missing full-size option in " + name);
                y += center.getY() + center.getBaseline();
            } else if (field instanceof android.widget.TextView) {
                y += field.getBaseline();
            } else continue;
            if (!Float.isNaN(baseline) && Math.abs(y - baseline) > .5f)
                throw new AssertionError(name + " baseline " + y + " expected " + baseline);
            baseline = y;
        }
    }

    void capture(String name, View view, int width, int height, int padding) {
        int fullHeight = height + 2 * padding;
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(fullHeight, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, width, fullHeight);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.BLACK);
        canvas.translate(0, -padding);
        view.draw(canvas);
        if (view instanceof WearPickerGroup) {
            if (android.os.Build.VERSION.SDK_INT >= 28) checkSharedBaseline((WearPickerGroup) view, name);
            for (int left : view instanceof WearDatePicker ? new int[]{width * 3 / 8}
                    : new int[]{width / 8, width * 5 / 8}) {
                int ink = 0;
                for (int x = left; x < left + width / 4; x++)
                    for (int y = 180; y < 270; y++)
                        if (Color.blue(bitmap.getPixel(x, y)) > 90) ink++;
                if (ink < 100) throw new AssertionError("Blank picker column " + name);
            }
        }
        try (FileOutputStream file = getTargetContext().openFileOutput(name + ".png", Context.MODE_PRIVATE)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, file)) throw new IOException(name);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
