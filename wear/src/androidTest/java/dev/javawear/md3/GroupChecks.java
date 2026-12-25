package dev.javawear.md3;

import android.app.Activity;
import android.content.Context;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

final class GroupChecks {
    static void captureAll(GoldenCapture suite, Context c) {
        for (int count = 2; count <= 3; count++) {
            for (boolean weighted : new boolean[]{false, true}) {
                WearButtonGroup group = new WearButtonGroup(c);
                for (int i = 0; i < count; i++) {
                    TextView label = new TextView(c);
                    label.setIncludeFontPadding(false);
                    label.setTypeface(android.graphics.Typeface.DEFAULT);
                    label.setTextSize(16);
                    label.setText(String.valueOf((char) ('A' + i)));
                    label.setTextColor(0xffffffff);
                    label.setBackgroundColor(0xff888888);
                    group.addButton(label, weighted ? i + 1 : 1, weighted ? 24 : 48);
                }
                String name = "button_group_" + count + "_items" + (weighted ? "_different_sizes" : "");
                suite.capture(name, group, 504, 49, 0);
                int[] expected = count == 2 ? weighted ? new int[]{147,294} : new int[]{221,221}
                        : weighted ? new int[]{72,143,215} : new int[]{143,143,143};
                for (int i = 0; i < count; i++)
                    check(group.getChildAt(i).getWidth() == expected[i], name);
                group.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                measure(group, 504);
                check(group.getChildAt(0).getRight() == 478, "RTL start");
                check(group.getChildAt(1).getRight() == group.getChildAt(0).getLeft() - 11, "RTL gap");
            }
        }
        WearButtonGroup constrained = new WearButtonGroup(c);
        constrained.setPadding(0, 0, 0, 0);
        constrained.setSpacingDp(0);
        constrained.addButton(new View(c), 0, 48).addButton(new View(c), 1, 48)
                .addButton(new View(c), 4, 48);
        measure(constrained, 504);
        check(constrained.getChildAt(0).getWidth() == 126 && constrained.getChildAt(1).getWidth() == 126
                && constrained.getChildAt(2).getWidth() == 252, "Minimum redistribution");
        constrained.getChildAt(0).setVisibility(View.GONE);
        measure(constrained, 200);
        check(constrained.getChildAt(1).getWidth() == 40 && constrained.getChildAt(2).getWidth() == 160, "Narrow");
        constrained.removeAllViews();
        measure(constrained, 1);
    }

    private static void measure(View view, int width) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(49, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, width, 49);
    }

    static void exercise(GoldenCapture suite, Activity host) {
        WearButtonGroup[] ref = new WearButtonGroup[1];
        int[] rest = new int[3], maxGrowth = {0}, clicks = {0};
        suite.runOnMainSync(() -> {
            WearButtonGroup g = ref[0] = new WearButtonGroup(host);
            g.setPadding(0, 0, 0, 0);
            for (int i = 0; i < 3; i++) {
                WearTextButton b = new WearTextButton(host);
                b.setText("A");
                b.setOnClickListener(v -> clicks[0]++);
                g.addView(b);
            }
            host.setContentView(g, new ViewGroup.LayoutParams(-1, Ui.dp(host, 52)));
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            WearButtonGroup g = ref[0];
            for (int i = 0; i < 3; i++) rest[i] = g.getChildAt(i).getWidth();
            View middle = g.getChildAt(1);
            middle.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
                maxGrowth[0] = Math.max(maxGrowth[0], r - l - rest[1]);
                if (g.getChildAt(0).getWidth() == g.getChildAt(2).getWidth())
                    check(l + r == 2 * (rest[0] + Ui.dp(host, 4)) + rest[1], "Center shifted");
            });
            touch(g, MotionEvent.ACTION_DOWN, middle);
        });
        SystemClock.sleep(310);
        suite.runOnMainSync(() -> {
            WearButtonGroup g = ref[0];
            int half = Ui.dp(host, 12);
            check(g.getChildAt(1).getWidth() == rest[1] + half * 2, "Middle not expanded");
            check(g.getChildAt(0).getWidth() == rest[0] - half, "Neighbor");
            touch(g, MotionEvent.ACTION_CANCEL, g.getChildAt(1));
        });
        SystemClock.sleep(710);
        suite.runOnMainSync(() -> {
            WearButtonGroup g = ref[0];
            check(clicks[0] == 0 && g.getChildAt(1).getWidth() == rest[1], "Cancel reset");
            maxGrowth[0] = 0;
            touch(g, MotionEvent.ACTION_DOWN, g.getChildAt(1));
            touch(g, MotionEvent.ACTION_UP, g.getChildAt(1));
        });
        SystemClock.sleep(900);
        suite.runOnMainSync(() -> {
            WearButtonGroup g = ref[0];
            check(maxGrowth[0] >= Ui.dp(host, 18) - 1, "Quick tap expansion");
            check(clicks[0] == 1 && g.getChildAt(1).getWidth() == rest[1], "Quick tap reset");
            g.setReduceMotion(true);
            g.getChildAt(0).setPressed(true);
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            View first = ref[0].getChildAt(0);
            check(first.getWidth() == rest[0], "Reduce motion");
            first.setPressed(false);
            ref[0].setReduceMotion(false);
            first.setPressed(true);
        });
        SystemClock.sleep(310);
        suite.runOnMainSync(() -> {
            WearButtonGroup g = ref[0];
            check(g.getChildAt(0).getWidth() == rest[0] + Ui.dp(host, 24), "Edge press");
            check(g.getChildAt(2).getWidth() == rest[2], "Far button moved");
            host.setContentView(new View(host));
            g.getChildAt(0).setPressed(false);
            host.setContentView(g, new ViewGroup.LayoutParams(-1, Ui.dp(host, 52)));
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> check(ref[0].getChildAt(0).getWidth() == rest[0], "Detach reset"));
    }

    private static void touch(View group, int action, View child) {
        long t = SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(t, t, action, child.getLeft() + child.getWidth()/2f,
                group.getHeight()/2f, 0);
        try { group.dispatchTouchEvent(e); } finally { e.recycle(); }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError("Button group " + message);
    }
}
