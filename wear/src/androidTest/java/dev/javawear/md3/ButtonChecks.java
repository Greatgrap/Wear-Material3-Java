package dev.javawear.md3;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

final class ButtonChecks {
    static void captureAll(GoldenCapture suite, Context c) {
        for (String name : new String[]{
                "button_icon_and_label_start_aligned",
                "button_label_only_center_aligned",
                "button_outlined_disabled",
                "child_button_icon_and_label_start_aligned",
                "child_button_label_only_center_aligned",
                "compact_button_disabled",
                "compact_button_enabled",
                "compact_button_icon_and_label_start_aligned",
                "compact_button_label_only_center_aligned",
                "compact_icon_button_disabled",
                "compact_icon_button_enabled",
                "filled_compact_icon_button_disabled",
                "filled_compact_icon_button_enabled",
                "filled_icon_button_disabled",
                "filled_icon_button_enabled",
                "filled_text_button_disabled",
                "filled_text_button_enabled",
                "filled_tonal_button_icon_and_label_start_aligned",
                "filled_tonal_button_label_only_center_aligned",
                "filled_tonal_compact_icon_button_disabled",
                "filled_tonal_compact_icon_button_enabled",
                "filled_tonal_icon_button_disabled",
                "filled_tonal_icon_button_enabled",
                "filled_tonal_text_button_disabled",
                "filled_tonal_text_button_enabled",
                "icon_button_disabled",
                "icon_button_enabled",
                "icon_button_inset_focus_ring",
                "outlined_compact_icon_button_disabled",
                "outlined_compact_icon_button_enabled",
                "outlined_icon_button_disabled",
                "outlined_icon_button_enabled",
                "outlined_text_button_disabled",
                "outlined_text_button_enabled",
                "outlined_tonal_button_icon_and_label_start_aligned",
                "outlined_tonal_button_label_only_center_aligned",
                "text_button_disabled",
                "text_button_enabled",
                "text_button_inset_focus_ring"}) {
            boolean compact = name.contains("compact");
            boolean enabled = !name.endsWith("disabled");
            if (name.contains("icon_button") || name.contains("text_button")) {
                boolean text = name.contains("text_button");
                if (name.endsWith("focus_ring")) {
                    View[] buttons = new View[4];
                    int i = 0;
                    for (String style : new String[]{"FILLED", "TONAL", "OUTLINED", "PLAIN"}) {
                        View b = round(c, text, style, false, true);
                        if (text) ((WearTextButton)b).setInsetFocusRing(true);
                        else ((IconButton)b).setInsetFocusRing(true);
                        b.setFocusableInTouchMode(true);
                        if (!b.requestFocus()) throw new AssertionError("Button focus");
                        buttons[i++] = b;
                    }
                    suite.capture(name, strip(c, buttons, 137, 148, 0), 581, 137, 0);
                } else {
                    String style = name.startsWith("filled_tonal") ? "TONAL" : name.startsWith("filled") ? "FILLED"
                            : name.startsWith("outlined") ? "OUTLINED" : "PLAIN";
                    View b = round(c, text, style, compact, false);
                    b.setEnabled(enabled);
                    if (compact) {
                        b.measure(0, 0);
                        if (b.getMeasuredWidth() < 126 || b.getMeasuredHeight() < 126)
                            throw new AssertionError("Compact touch target");
                        suite.capture(name, strip(c, new View[]{b}, 126, 0, 21), 84, 84, 0);
                    } else suite.capture(name, b, 137, 137, 0);
                }
                continue;
            }
            WearButton b = new WearButton(c);
            b.setVariant(compact ? WearButton.Variant.COMPACT : name.startsWith("child") ? WearButton.Variant.CHILD
                    : name.startsWith("filled_tonal") ? WearButton.Variant.TONAL
                    : name.contains("outlined") ? WearButton.Variant.OUTLINED : WearButton.Variant.FILLED);
            boolean base = name.equals("compact_button_enabled") || name.equals("compact_button_disabled");
            boolean outlined = name.equals("button_outlined_disabled");
            boolean icon = base || name.contains("icon_and_label");
            b.setLabel(base ? "Compact Button" : outlined ? "Outlined Button"
                    : compact && icon ? "Icon & label" : "Label only");
            if (icon) b.setIcon(dev.javawear.md3.test.R.drawable.test_account_circle);
            b.setEnabled(enabled);
            suite.capture(name, b, base ? 406 : outlined ? 375 : 1080, compact ? 84 : 137, compact ? 21 : 0);
        }
        for (boolean text : new boolean[]{false, true}) {
            for (boolean moving : new boolean[]{false, true}) {
                String name = (text ? "text" : "icon") + "_toggle_button_"
                        + (moving ? "animated_shapes_" : "") + "inset_focus_ring";
                View[] buttons = new View[moving ? 4 : 2];
                for (int i = 0; i < buttons.length; i++) {
                    WearToggleButton toggle = new WearToggleButton(c);
                    toggle.setChecked(i % 2 == 0);
                    if (text) toggle.setText(toggle.isChecked() ? "ON" : "OFF");
                    else {
                        toggle.setIcon(dev.javawear.md3.test.R.drawable.test_star);
                        toggle.setIconSizeDp(24);
                    }
                    toggle.setInsetFocusRing(true);
                    toggle.setFocusableInTouchMode(true);
                    if (!toggle.requestFocus()) throw new AssertionError("Toggle focus");
                    if (moving) {
                        toggle.setShape(i < 2 ? WearToggleButton.Shape.ANIMATED : WearToggleButton.Shape.VARIANT);
                        toggle.setPressed(true);
                    }
                    buttons[i] = toggle;
                }
                suite.capture(name, strip(c, buttons, 137, 148, 0), moving ? 581 : 285, 137, 0);
            }
        }
        checkToggle(c);
        WearTextButton button = new WearTextButton(c);
        button.setSize(WearTextButton.Size.LARGE);
        button.setText("Long text");
        button.measure(0, 0);
        if (button.getMeasuredWidth() != 158 || button.getMeasuredHeight() != 158)
            throw new AssertionError("Large text button");
        button.setReduceMotion(true);
        button.setEnabled(false);
        if (button.isEnabled()) throw new AssertionError("Disabled button");
    }

    private static void checkToggle(Context c) {
        WearToggleButton b = new WearToggleButton(c);
        b.setSize(WearToggleButton.Size.EXTRA_LARGE);
        b.measure(0, 0);
        if (b.getMeasuredWidth() != 189 || b.getMeasuredHeight() != 189) throw new AssertionError("Toggle size");
        int[] changes = {0};
        b.setOnCheckedChangeListener((v, value) -> changes[0]++);
        b.setOnClickListener(v -> {
            if (b.isChecked() != (changes[0] % 2 == 1)) throw new AssertionError("Toggle click order");
        });
        b.setReduceMotion(true);
        b.performClick();
        b.performClick();
        b.performClick();
        b.setChecked(true);
        b.setEnabled(false);
        if (b.performClick() || !b.isChecked() || changes[0] != 3) throw new AssertionError("Disabled toggle");
        b.setId(42);
        android.util.SparseArray<android.os.Parcelable> state = new android.util.SparseArray<>();
        b.saveHierarchyState(state);
        WearToggleButton restored = new WearToggleButton(c);
        restored.setId(42);
        restored.restoreHierarchyState(state);
        if (!restored.isChecked()) throw new AssertionError("Toggle restore");
    }

    static void exercise(GoldenCapture suite, android.app.Activity host) {
        WearToggleButton[] buttons = new WearToggleButton[1];
        suite.runOnMainSync(() -> {
            WearToggleButton b = new WearToggleButton(host);
            buttons[0] = b;
            int side = Ui.dp(host, 52);
            host.setContentView(b, new android.view.ViewGroup.LayoutParams(side, side));
            b.setShape(WearToggleButton.Shape.VARIANT);
            b.setInsetFocusRing(true);
            b.setFocusableInTouchMode(true);
            b.requestFocus();
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            WearToggleButton b = buttons[0];
            b.setPressed(true);
            b.performClick();
            b.setPressed(false);
            b.performClick();
            b.performClick();
            b.setReduceMotion(true);
            if (!b.isChecked() || b.getCurrentTextColor() != WearTheme.color(host, R.color.wear_on_primary))
                throw new AssertionError("Interrupted toggle animation");
            b.setEnabled(false);
            if (b.performClick() || !b.isChecked()) throw new AssertionError("Disabled click");
        });
        int[] clicks = {0};
        IconButton[] view = new IconButton[1];
        suite.runOnMainSync(() -> {
            WearTextButton text = new WearTextButton(host);
            text.setText("A");
            text.setVariant(WearTextButton.Variant.OUTLINED);
            text.setInsetFocusRing(true);
            text.setFocusableInTouchMode(true);
            int side = Ui.dp(host, 52);
            host.setContentView(text, new android.view.ViewGroup.LayoutParams(side, side));
            if (!text.requestFocus()) throw new AssertionError("No text button focus");
            text.setPressed(true);
            text.setReduceMotion(true);
            text.setPressed(false);
            text.clearFocus();

            IconButton compact = new IconButton(host);
            compact.setSize(IconButton.Size.EXTRA_SMALL);
            int target = Ui.dp(host, 48);
            host.setContentView(compact, new android.view.ViewGroup.LayoutParams(target, target));
            int spec = View.MeasureSpec.makeMeasureSpec(target, View.MeasureSpec.EXACTLY);
            compact.measure(spec, spec);
            compact.layout(0, 0, target, target);
            view[0] = compact;
            compact.setOnClickListener(v -> clicks[0]++);
            tapEdge(compact, target);

        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            IconButton icon = view[0];
            icon.setEnabled(false);
            if (clicks[0] != 1) throw new AssertionError("Tap in outer padding");
            tapEdge(icon, icon.getHeight());
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            if (clicks[0] != 1) throw new AssertionError("Disabled tap");
        });
    }

    private static void tapEdge(View button, int side) {
        long t = android.os.SystemClock.uptimeMillis();
        for (int action : new int[]{android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_UP}) {
            android.view.MotionEvent event = android.view.MotionEvent.obtain(t, t + action * 30L, action, 1, side / 2f, 0);
            button.dispatchTouchEvent(event);
            event.recycle();
        }
    }

    private static View round(Context c, boolean text, String style, boolean compact, boolean focus) {
        if (text) {
            WearTextButton b = new WearTextButton(c);
            b.setText("ABC");
            b.setVariant(WearTextButton.Variant.valueOf(style));
            return b;
        }
        IconButton b = new IconButton(c);
        if (compact) b.setSize(IconButton.Size.EXTRA_SMALL);
        b.setVariant(IconButton.Variant.valueOf(style));
        b.setImageResource(dev.javawear.md3.test.R.drawable.test_home);
        b.setIconSizeDp(24);
        if (!focus && style.equals("TONAL")) b.setIconColor(0xffcac4d0);
        if (!focus && style.equals("PLAIN")) b.setIconColor(0xffffffff);
        return b;
    }

    // Individual focus snapshots can coexist in a strip without competing for window focus.
    private static View strip(Context c, View[] buttons, int size, int step, int crop) {
        return new View(c) {
            @Override protected void onDraw(Canvas canvas) {
                int spec = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY);
                for (int i = 0; i < buttons.length; i++) {
                    View button = buttons[i];
                    button.measure(spec, spec);
                    button.layout(0, 0, size, size);
                    canvas.save();
                    canvas.translate(i * step - crop, -crop);
                    button.draw(canvas);
                    canvas.restore();
                }
            }
        };
    }
}
