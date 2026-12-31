package dev.javawear.md3;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.SystemClock;
import android.view.View;

final class ProgressChecks {
    static void captureAll(GoldenCapture suite, Context c) {
        String[] lines = {"1_percent", "50_percent_disabled", "50_percent", "95_percent", "custom_color", "empty", "full", "rtl"};
        int[] values = {1, 50, 50, 95, 50, 0, 100, 50};
        for (int i = 0; i < lines.length; i++) {
            WearProgress p = new WearProgress(c);
            p.setCircular(false);
            p.setProgress(values[i]);
            p.setEnabled(!lines[i].contains("disabled"));
            if (lines[i].equals("rtl")) p.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            if (lines[i].contains("custom")) custom(p);
            suite.capture("linear_progress_indicator_" + lines[i], p, 599, 599, 0);
        }
        for (int dp : new int[]{192, 228}) {
            Configuration config = new Configuration(c.getResources().getConfiguration());
            config.screenWidthDp = config.screenHeightDp = dp;
            Context screen = c.createConfigurationContext(config);
            for (String name : new String[]{
                    "progress_indicator_custom_color",
                    "progress_indicator_disabled",
                    "progress_indicator_fullscreen",
                    "progress_indicator_overflow",
                    "progress_indicator_overflow_disabled",
                    "progress_indicator_small_value",
                    "segmented_progress_indicator_on_off",
                    "segmented_progress_indicator_on_off_disabled",
                    "segmented_progress_indicator_overflow",
                    "segmented_progress_indicator_overflow_disabled",
                    "segmented_progress_indicator_small_size",
                    "segmented_progress_indicator_small_size_binary",
                    "segmented_progress_indicator_with_progress",
                    "segmented_progress_indicator_with_progress_disabled",
                    "arc_progress_indicator_starts_empty"}) {
                WearProgress p = new WearProgress(screen);
                int size = Ui.dp(screen, dp);
                p.setEnabled(!name.contains("disabled"));
                if (name.startsWith("arc_")) {
                    p.setLoadingArc(true);
                    p.setIndeterminate(true);
                    size = Math.round(dp * .8124f * screen.getResources().getDisplayMetrics().density);
                } else if (name.contains("small_size")) {
                    size = Ui.dp(screen, 80);
                    p.setBackgroundColor(0xffffffff);
                    p.setColors(0xff00ff00, 0xff000000, 0xff000000);
                    if (name.endsWith("binary")) p.setSegmentStates(false, true, false, true, false, true);
                    else {
                        p.setSegmentCount(6);
                        p.setProgress(70);
                    }
                } else {
                    p.setAngles(120, 60);
                    if (name.startsWith("segmented")) p.setSegmentCount(5);
                    if (name.contains("on_off")) p.setSegmentStates(true, false, true, false, true, false);
                    else if (name.contains("overflow")) {
                        p.setAllowProgressOverflow(true);
                        p.setProgressFraction(1.2f);
                    } else if (name.contains("with_progress")) p.setProgress(50);
                    else if (name.contains("fullscreen")) p.setProgress(25);
                    else if (name.contains("small_value")) p.setProgress(1);
                    else {
                        size = Math.min(size, Ui.dp(screen, 200));
                        if (name.contains("custom")) custom(p);
                        p.setProgress(75);
                    }
                }
                suite.capture(name + (dp == 192 ? "_SMALL" : "_LARGE"), p, size, size, 0);
            }
        }
    }

    private static void custom(WearProgress p) {
        p.setColors(0xff00ff00, 0x80ff0000, 0xff000000);
    }

    static void exercise(GoldenCapture suite, Activity host) {
        float previous = 18f;
        for (int i = 0; i <= 50; i++) {
            float gap = WearProgress.remainingGap(1 + i / 1000f, 18);
            if (gap > previous || previous - gap > .37f || gap < 0)
                throw new AssertionError("Abrupt full-ring gap " + previous + " -> " + gap);
            previous = gap;
        }
        if (previous != 0) throw new AssertionError("Unclosed seam");
        WearProgress[] view = new WearProgress[1];
        suite.runOnMainSync(() -> {
            WearProgress p = view[0] = new WearProgress(host);
            host.setContentView(p);
            p.setProgress(90, false);
            if (p.displayProgress() != .9f) throw new AssertionError("Initial ring");
            p.setProgress(100, true);
            p.displayProgress();
        });
        SystemClock.sleep(720);
        suite.runOnMainSync(() -> {
            WearProgress p = view[0];
            if (p.displayProgress() != 1 || p.getProgressFraction() != 1 || p.getProgress() != 100)
                throw new AssertionError("Full ring wrapped");
            p.setProgress(90, true);
            if (p.displayProgress() != 1) throw new AssertionError("Reversing full ring");
            p.setAllowProgressOverflow(true);
            p.setProgressFraction(2, false);
            if (p.displayProgress() != 2 || p.getProgress() != 100) throw new AssertionError("whole turn");
            p.setProgressFraction(0, true);
            p.displayProgress();
        });
        SystemClock.sleep(160);
        suite.runOnMainSync(() -> {
            WearProgress p = view[0];
            float frame = p.displayProgress();
            if (frame <= 0 || frame >= 2) throw new AssertionError("reverse " + frame);
            p.setProgressFraction(1.2f);
            if (Math.abs(p.displayProgress() - frame) > .001f) throw new AssertionError("interruption");
        });
        SystemClock.sleep(900);
        suite.runOnMainSync(() -> {
            WearProgress p = view[0];
            if (p.displayProgress() != 1.2f || p.getProgress() != 20) throw new AssertionError("overflow");
            p.setReduceMotion(true);
            p.setProgress(72);
            if (p.displayProgress() != .72f) throw new AssertionError("reduced motion");
            p.setSegmentStates(true, false, true, false);
            if (p.getProgress() != 50) throw new AssertionError("completed count");
        });
    }
}
