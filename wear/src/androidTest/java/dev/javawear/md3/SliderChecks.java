package dev.javawear.md3;

import android.app.Activity;
import android.content.Context;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.SeekBar;

final class SliderChecks {
    static void captureAll(GoldenCapture suite, Context context) {
        WearSlider s = new WearSlider(context);
        s.setMax(3);
        s.setProgress(1);
        capture(suite, s, "segmented");
        s.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        capture(suite, s, "rtl");
        s.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        s.setEnabled(false);
        capture(suite, s, "segmented_disabled");
        s.setSegments(WearSlider.Segments.OFF);
        capture(suite, s, "not_segmented_disabled");
        s.setEnabled(true);
        capture(suite, s, "not_segmented");
        s.setSegments(WearSlider.Segments.AUTO);
        s.setInsetFocusRing(true);
        s.setFocusableInTouchMode(true);
        if (!s.requestFocus()) throw new AssertionError("Slider could not receive focus");
        capture(suite, s, "inset_focus_ring");
        s.setInsetFocusRing(false);
        s.setMax(4);
        s.setProgress(0);
        capture(suite, s, "with_decrease_button_disabled");
        s.setProgress(4);
        capture(suite, s, "with_increase_button_disabled");
        s.setShowMinimumSegment(true);
        for (String prefix : new String[]{"steps_overload", "int_show_minimum_segment",
                "float_show_minimum_segment"}) {
            if (prefix.startsWith("float")) s.setValueRange(.5f, 1.5f, 3);
            else if (prefix.startsWith("int")) s.setValueRange(0, 3, 2);
            else s.setStepCount(4);
            s.setValue(-1);
            capture(suite, s, prefix + "_min_value");
            s.setValue(10);
            capture(suite, s, prefix + "_max_value");
        }
        s.setShowMinimumSegment(false);
        s.setMax(3);
        s.setProgress(1);
        s.setIcons(dev.javawear.md3.test.R.drawable.test_thumb_up, dev.javawear.md3.test.R.drawable.test_star);
        capture(suite, s, "custom_icons");
        s.setEnabled(false);
        capture(suite, s, "custom_icons_disabled");
        s.setIcons(0, 0);
        s.setColors(new WearSlider.Colors(0xff00ff00, 0xffffff00, 0xffff00ff, 0xffffffff, 0xff00ffff, 0xffff00ff),
                new WearSlider.Colors(0xff444444, 0xffcccccc, 0xffff0000, 0xff0000ff, 0xff888888, 0xff888888));
        capture(suite, s, "segmented_with_custom_colors_disabled");
        s.setEnabled(true);
        capture(suite, s, "segmented_with_custom_colors");
    }

    private static void capture(GoldenCapture suite, WearSlider s, String variant) {
        suite.capture("slider_" + variant, s, 1080, 137, 0);
    }

    private static void touch(WearSlider s, int action, float fraction) {
        long now = SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(now, now, action, s.getWidth()*fraction, s.getHeight()/2f, 0);
        try { s.dispatchTouchEvent(e); }
        finally { e.recycle(); }
    }

    private static void tap(WearSlider s, float fraction) {
        touch(s, MotionEvent.ACTION_DOWN, fraction);
        touch(s, MotionEvent.ACTION_UP, fraction);
    }

    static void exercise(GoldenCapture suite, Activity host) {
        WearSlider[] view = new WearSlider[1];
        int[] calls = new int[2];
        suite.runOnMainSync(() -> {
            WearSlider s = new WearSlider(host);
            s.setMax(8);
            s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar bar, int value, boolean user) {
                    calls[user ? 1 : 0]++;
                }
                @Override public void onStartTrackingTouch(SeekBar bar) {}
                @Override public void onStopTrackingTouch(SeekBar bar) {}
            });
            s.setProgress(1);
            view[0] = s;
            host.setContentView(s, new android.view.ViewGroup.LayoutParams(-1, Ui.dp(host, 52)));
        });
        suite.waitForIdleSync();
        WearSlider s = view[0];
        suite.runOnMainSync(() -> {
            tap(s, .9f);
            tap(s, .5f);
            if (s.getProgress() != 2 || calls[0] != 1 || calls[1] != 1)
                throw new AssertionError("Tap source or middle tap");
            touch(s, MotionEvent.ACTION_DOWN, .9f);
        });
        SystemClock.sleep(260);
        suite.runOnMainSync(() -> {
            if (s.getProgress() != 2) throw new AssertionError("Repeated too early");
        });
        SystemClock.sleep(840);
        suite.runOnMainSync(() -> {
            touch(s, MotionEvent.ACTION_UP, .9f);
            tap(s, .9f);
            if (s.getProgress() != 8 || calls[1] != 7) throw new AssertionError("Upper limit");
            touch(s, MotionEvent.ACTION_DOWN, .1f);
        });
        SystemClock.sleep(640);
        suite.runOnMainSync(() -> {
            int held = s.getProgress();
            touch(s, MotionEvent.ACTION_UP, .1f);
            if (held >= 8 || held != s.getProgress()) throw new AssertionError("Extra step on release");
            s.setProgress(4);
            touch(s, MotionEvent.ACTION_DOWN, .1f);
            touch(s, MotionEvent.ACTION_CANCEL, .1f);
            touch(s, MotionEvent.ACTION_DOWN, .9f);
            touch(s, MotionEvent.ACTION_MOVE, .5f);
            touch(s, MotionEvent.ACTION_UP, .9f);
        });
        SystemClock.sleep(600);
        suite.runOnMainSync(() -> {
            if (s.getProgress() != 4) throw new AssertionError("Cancelled press repeated");
            s.setTrackDraggable(true);
            touch(s, MotionEvent.ACTION_DOWN, .5f);
            touch(s, MotionEvent.ACTION_MOVE, .95f);
            touch(s, MotionEvent.ACTION_UP, .95f);
            if (s.getProgress() != 8) throw new AssertionError("Drag compatibility");
            s.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            s.setProgress(4);
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            tap(s, .1f);
            if (s.getProgress() != 5) throw new AssertionError("RTL increase");
            s.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
            if (s.getProgress() != 4) throw new AssertionError("RTL key");
            touch(s, MotionEvent.ACTION_DOWN, .1f);
            s.setEnabled(false);
            touch(s, MotionEvent.ACTION_UP, .1f);
            s.setEnabled(true);
        });
        SystemClock.sleep(600);
        suite.runOnMainSync(() -> {
            if (s.getProgress() != 4) throw new AssertionError("Disabled press resumed");
            s.setValueRange(-1, 1, 7);
            s.setValue(-.63f);
            if (s.getValue() != -.75f) throw new AssertionError("Fraction rounding");
            int before = calls[1];
            s.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null);
            if (s.getValue() != -.5f || calls[1] != before + 1) throw new AssertionError("Accessible increment");
            if (android.os.Build.VERSION.SDK_INT >= 24) {
                android.os.Bundle args = new android.os.Bundle();
                args.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, .76f);
                s.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
                        .ACTION_SET_PROGRESS.getId(), args);
                if (s.getValue() != .75f || calls[1] != before + 2) throw new AssertionError("Accessible value");
            }
            s.setStepCount(4);
            s.setValue(0);
            if (s.getValue() != 1 || s.getProgress() != 0) throw new AssertionError("First step");
            s.setValue(99);
            if (s.getValue() != 4 || s.getProgress() != 3) throw new AssertionError("Last step");
        });
    }
}
