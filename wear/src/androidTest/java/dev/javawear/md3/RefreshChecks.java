package dev.javawear.md3;

import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

final class RefreshChecks {
    private WearPullToRefresh screen;
    private int threshold, slop, count;
    private long down;
    private float lastY;

    static void exercise(GoldenCapture suite, PickerTestActivity host) {
        RefreshChecks checks = new RefreshChecks();
        suite.runOnMainSync(() -> {
            WearPullToRefresh view = checks.screen = new WearPullToRefresh(host);
            checks.threshold = Ui.dp(host, 34);
            checks.slop = ViewConfiguration.get(host).getScaledTouchSlop();
            view.setReduceMotion(true);
            for (int i = 0; i < 30; i++) view.add(new WearButton(host).setLabel("Item " + i));
            view.setOnRefreshListener(() -> {
                checks.count++;
                view.setRefreshing(true);
            });
            host.setContentView(view);
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(checks::atTop);
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            if (checks.screen.getList().getFirstVisiblePosition() == 0)
                throw new AssertionError("List not scrolled");
            checks.pull(3);
            checks.end(MotionEvent.ACTION_UP);
            checks.expect(1, 0);
        });
    }

    private void atTop() {
        pull(1);
        expect(0, 1);
        end(MotionEvent.ACTION_UP);
        expect(0, 0);
        pull(2);
        expect(0, 1.75f);
        move(.4f);
        end(MotionEvent.ACTION_UP);
        expect(0, 0);
        pull(4);
        expect(0, 2);
        end(MotionEvent.ACTION_CANCEL);
        expect(0, 0);
        pull(1.5f);
        secondFinger();
        end(MotionEvent.ACTION_UP);
        expect(0, 0);
        pull(1.5f);
        screen.setEnabled(false);
        end(MotionEvent.ACTION_UP);
        screen.setEnabled(true);
        expect(0, 0);
        screen.setThresholdDp(68);
        pull(1.5f);
        expect(0, 1.5f * threshold / Ui.dp(screen.getContext(), 68));
        end(MotionEvent.ACTION_UP);
        screen.setThresholdDp(34);
        pull(1.25f);
        end(MotionEvent.ACTION_UP);
        expect(1, 1);
        pull(1.5f);
        end(MotionEvent.ACTION_UP);
        expect(1, 1);
        screen.setRefreshing(false);
        expect(1, 0);
        touch(MotionEvent.ACTION_DOWN, 0, 0);
        touch(MotionEvent.ACTION_MOVE, 3 * slop, slop + 1);
        move(2);
        end(MotionEvent.ACTION_UP);
        expect(1, 0);
        screen.setOnRefreshListener(() -> {});
        pull(1.25f);
        end(MotionEvent.ACTION_UP);
        expect(1, 0);
        pull(1.1f);
        move(-.25f);
        touch(MotionEvent.ACTION_MOVE, 0, -screen.getHeight() / 5f);
        end(MotionEvent.ACTION_CANCEL);
        expect(1, 0);
        if (!screen.getList().canScrollVertically(-1))
            throw new AssertionError("Reversal did not resume scrolling");
        screen.setOnRefreshListener(() -> { throw new AssertionError("Mid-list refresh"); });
        screen.getList().setSelection(12);
    }

    private void expect(int requests, float distance) {
        if (requests != count || Math.abs(screen.getDistanceFraction() - distance) > .001f)
            throw new AssertionError("Requests " + count + ", distance " + screen.getDistanceFraction());
    }

    private void pull(float amount) {
        touch(MotionEvent.ACTION_DOWN, 0, 0);
        move(amount);
    }

    private void move(float amount) { touch(MotionEvent.ACTION_MOVE, 0, slop + amount * 2 * threshold); }
    private void end(int action) { touch(action, 0, lastY); }

    private void secondFinger() {
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[2];
        MotionEvent.PointerCoords[] points = new MotionEvent.PointerCoords[2];
        for (int i = 0; i < 2; i++) {
            props[i] = new MotionEvent.PointerProperties();
            props[i].id = i;
            points[i] = new MotionEvent.PointerCoords();
            points[i].x = screen.getWidth()/2f + i * 16;
            points[i].y = screen.getHeight()/4f + lastY;
        }
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(),
                MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                2, props, points, 0, 0, 1, 1, 0, 0, android.view.InputDevice.SOURCE_TOUCHSCREEN, 0);
        try { screen.dispatchTouchEvent(event); }
        finally { event.recycle(); }
    }

    private void touch(int action, float dx, float dy) {
        long now = SystemClock.uptimeMillis();
        lastY = dy;
        if (action == MotionEvent.ACTION_DOWN) down = now;
        MotionEvent e = MotionEvent.obtain(down, now, action, screen.getWidth()/2f + dx,
                screen.getHeight()/4f + dy, 0);
        try { screen.dispatchTouchEvent(e); }
        finally { e.recycle(); }
    }
}
