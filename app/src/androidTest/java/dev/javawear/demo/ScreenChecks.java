package dev.javawear.demo;

import android.app.Instrumentation;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.AbsListView;
import dev.javawear.md3.WearButton;
import dev.javawear.md3.WearPicker;
import dev.javawear.md3.WearScreen;

final class ScreenChecks {
    static void run(Instrumentation suite, MainActivity host) {
        WearScreen[] screen = new WearScreen[1];
        int[] callbacks = {0};
        suite.runOnMainSync(() -> {
            checkOptions(host);
            if (!PickerValues.format("period", 0).equals("上午 12:00")
                    || !PickerValues.format("period", 720).equals("下午 12:00")
                    || !PickerValues.format("seconds", 86399).equals("23:59:59")
                    || !PickerValues.format("boundedDate", 20280229).equals("2028年2月29日"))
                throw new AssertionError("Picker summary");
            WearScreen page = new WearScreen(host);
            screen[0] = page;
            // Leave a full viewport after item 8, even on a tall phone.
            android.util.DisplayMetrics metrics = host.getResources().getDisplayMetrics();
            int rows = Math.max(18, 10 + (int) Math.ceil(metrics.heightPixels / (48 * metrics.density)));
            for (int i = 0; i < rows; i++) page.add(new WearButton(host).setLabel("Row " + i));
            page.getList().setOnScrollListener(new AbsListView.OnScrollListener() {
                @Override public void onScrollStateChanged(AbsListView v, int state) {}
                @Override public void onScroll(AbsListView v, int first, int visible, int total) {
                    if (first > 0) callbacks[0]++;
                }
            });
            host.setContentView(page);
            page.getList().setSelection(8);
        });
        long deadline = SystemClock.uptimeMillis() + 5000;
        boolean[] hidden = {false};
        do {
            SystemClock.sleep(50);
            suite.runOnMainSync(() -> hidden[0] = callbacks[0] > 0 && screen[0].getClock().getAlpha() == 0);
        } while (!hidden[0] && SystemClock.uptimeMillis() < deadline);
        if (!hidden[0]) throw new AssertionError("External listener suppressed scroll away");
        SystemClock.sleep(2500);
        suite.runOnMainSync(() -> {
            View clock = screen[0].getClock();
            if (clock.getAlpha() != 1 || clock.getScaleX() != 1 || clock.getTranslationY() != 0)
                throw new AssertionError("Clock missing after idle");
        });
    }

    private static void checkOptions(MainActivity host) {
        WearPicker wheel = new WearPicker(host);
        wheel.setRange(0, 59);
        wheel.setRepeatOptions(true);
        wheel.setValue(59);
        wheel.setContentDescription("Seconds");
        host.setContentView(wheel);
        AccessibilityEvent event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_VIEW_SELECTED);
        wheel.onInitializeAccessibilityEvent(event);
        if (event.getItemCount() != 60 || event.getCurrentItemIndex() != 59)
            throw new AssertionError("Logical picker count");
        event.recycle();
        if (Build.VERSION.SDK_INT < 16) return;
        AccessibilityNodeInfo info = AccessibilityNodeInfo.obtain();
        wheel.onInitializeAccessibilityNodeInfo(info);
        if (!"59".contentEquals(info.getText())) throw new AssertionError("Current option");
        info.recycle();
        int[] changes = {0};
        wheel.setOnValueChangedListener(v -> changes[0]++);
        if (!wheel.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null)
                || wheel.getValue() != 0 || changes[0] != 1) throw new AssertionError("Forward wrap");
        if (!wheel.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null)
                || wheel.getValue() != 59 || changes[0] != 2) throw new AssertionError("Reverse wrap");
        wheel.setRepeatOptions(false);
        if (wheel.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null))
            throw new AssertionError("Upper bound");
        wheel.setEnabled(false);
        if (wheel.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null))
            throw new AssertionError("Disabled scroll");

        dev.javawear.md3.WearTimePicker time = new dev.javawear.md3.WearTimePicker(host, null,
                dev.javawear.md3.WearTimePicker.Type.HOURS_MINUTES_SECONDS);
        time.setTime(23, 59, 59);
        host.setContentView(time);
        android.view.ViewGroup fields = (android.view.ViewGroup) time.getChildAt(1);
        WearPicker minute = (WearPicker) fields.getChildAt(2);
        WearPicker second = (WearPicker) fields.getChildAt(4);
        android.widget.TextView title = (android.widget.TextView) time.getChildAt(0);
        if (!minute.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null)
                || !"分钟".contentEquals(title.getText()))
            throw new AssertionError("Activate minute");
        if (!minute.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null)
                || !"秒".contentEquals(title.getText()))
            throw new AssertionError("Advance to seconds");
        if (!second.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null)
                || time.getHour() != 23 || time.getMinute() != 59 || time.getSecond() != 0)
            throw new AssertionError("Unexpected accessible carry");
    }
}
