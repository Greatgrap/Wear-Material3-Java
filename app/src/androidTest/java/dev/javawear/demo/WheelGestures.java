package dev.javawear.demo;

import android.app.Instrumentation;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import dev.javawear.md3.WearPicker;
import dev.javawear.md3.WearTimePicker;

/** Send gestures through the group, including on Android releases without scrollListBy. */
final class WheelGestures {
    private final Instrumentation suite;
    private WearTimePicker group;
    private ViewGroup fields;
    private WearPicker hour, minute, second;
    private long down;

    WheelGestures(Instrumentation suite) { this.suite = suite; }

    void run(MainActivity host) {
        suite.runOnMainSync(() -> {
            group = new WearTimePicker(host, null, WearTimePicker.Type.HOURS_MINUTES_SECONDS);
            group.setTime(23, 59, 59);
            host.setContentView(group);
            fields = (ViewGroup) group.getChildAt(1);
            hour = (WearPicker) fields.getChildAt(0);
            minute = (WearPicker) fields.getChildAt(2);
            second = (WearPicker) fields.getChildAt(4);
        });
        awaitCenter(23, 59, 59);
        for (int sign : new int[]{1, -1}) {
            suite.runOnMainSync(() -> drag(second, sign, false));
            awaitCenter(23, 59, sign == 1 ? 0 : 59);
        }
        suite.runOnMainSync(() -> {
            drag(second, 1, true);
            drag(minute, 1, false);
        });
        awaitCenter(23, 0, 0);
        suite.runOnMainSync(() -> {
            down = SystemClock.uptimeMillis() - 400;
            send(hour, MotionEvent.ACTION_DOWN, 0, 0);
            two(MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT), 30, 0);
            two(MotionEvent.ACTION_MOVE, 120, -pitch(hour));
            two(MotionEvent.ACTION_MOVE, 240, -pitch(hour));
            two(MotionEvent.ACTION_POINTER_UP, 300, -pitch(hour));
            remaining(MotionEvent.ACTION_MOVE, 320, 0);
            remaining(MotionEvent.ACTION_MOVE, 360, pitch(second));
            remaining(MotionEvent.ACTION_UP, 400, pitch(second));
        });
        awaitCenter(23, 0, 0);
        // A new gesture must still work. Move the first pointer while the other moves
        // the opposite way, then lift the second pointer first.
        suite.runOnMainSync(() -> {
            int dy = ViewConfiguration.get(group.getContext()).getScaledTouchSlop() + pitch(hour) * 3 / 4;
            down = SystemClock.uptimeMillis() - 400;
            send(hour, MotionEvent.ACTION_DOWN, 0, 0);
            two(MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT), 30, 0);
            pointers(MotionEvent.ACTION_MOVE, 100, dy, -dy, false);
            pointers(MotionEvent.ACTION_MOVE, 250, dy, -dy, false);
            pointers(MotionEvent.ACTION_POINTER_UP | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                    300, dy, -dy, false);
            send(hour, MotionEvent.ACTION_UP, 400, dy);
        });
        awaitCenter(22, 0, 0);
    }

    private int pitch(WearPicker w) { return w.getChildAt(0).getHeight(); }
    private float x(WearPicker w) { return fields.getX() + w.getX() + w.getWidth() / 2f; }
    private float y() { return fields.getY() + fields.getHeight() / 2f; }

    private void drag(WearPicker wheel, int sign, boolean fling) {
        int dy = -sign * (ViewConfiguration.get(group.getContext()).getScaledTouchSlop() + pitch(wheel) * 3 / 4);
        down = SystemClock.uptimeMillis() - (fling ? 40 : 350);
        send(wheel, MotionEvent.ACTION_DOWN, 0, 0);
        send(wheel, MotionEvent.ACTION_MOVE, fling ? 15 : 100, dy);
        if (!fling) send(wheel, MotionEvent.ACTION_MOVE, 300, dy);
        send(wheel, MotionEvent.ACTION_UP, fling ? 40 : 350, dy);
    }

    private void send(WearPicker w, int action, int ms, float dy) {
        MotionEvent e = MotionEvent.obtain(down, down + ms, action, x(w), y() + dy, 0);
        try { group.dispatchTouchEvent(e); } finally { e.recycle(); }
    }

    private void two(int action, int ms, int dy) {
        pointers(action, ms, 0, dy, false);
    }

    private void remaining(int action, int ms, int dy) {
        pointers(action, ms, 0, dy, true);
    }

    private void pointers(int action, int ms, int primaryDy, int dy, boolean remaining) {
        MotionEvent.PointerProperties[] ids = new MotionEvent.PointerProperties[2];
        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[2];
        for (int i = 0; i < 2; i++) {
            ids[i] = new MotionEvent.PointerProperties();
            ids[i].id = i;
            coords[i] = new MotionEvent.PointerCoords();
            coords[i].x = x(i == 0 ? hour : second);
            coords[i].y = y() + (i == 0 ? primaryDy : dy);
            coords[i].pressure = 1;
        }
        if (remaining) {
            ids[0] = ids[1];
            coords[0] = coords[1];
        }
        MotionEvent e = MotionEvent.obtain(down, down + ms, action, remaining ? 1 : 2, ids, coords, 0, 0,
                1, 1, 0, 0, android.view.InputDevice.SOURCE_TOUCHSCREEN, 0);
        try { group.dispatchTouchEvent(e); } finally { e.recycle(); }
    }

    private static boolean centered(WearPicker w, int expected) {
        if (w.getValue() != expected) return false;
        for (int i = 0; i < w.getChildCount(); i++) {
            View row = w.getChildAt(i);
            if (row.getTop() == w.getPaddingTop()
                    && Integer.parseInt(((android.widget.TextView) row).getText().toString()) == expected) return true;
        }
        return false;
    }

    private void awaitCenter(int hv, int mv, int sv) {
        long limit = SystemClock.uptimeMillis() + 4000;
        int[] stable = {0};
        do {
            SystemClock.sleep(50);
            suite.runOnMainSync(() -> {
                if (centered(hour, hv) && centered(minute, mv) && centered(second, sv)) stable[0]++;
                else stable[0] = 0;
            });
            if (stable[0] >= 5) return;
        } while (SystemClock.uptimeMillis() < limit);
        throw new AssertionError("Not centered at " + hv + ":" + mv + ":" + sv
                + ", got " + hour.getValue() + ":" + minute.getValue() + ":" + second.getValue());
    }
}
