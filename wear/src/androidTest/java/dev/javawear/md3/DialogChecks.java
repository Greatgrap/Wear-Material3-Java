package dev.javawear.md3;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.SystemClock;
import android.view.View;

final class DialogChecks {
    // Check the entire visible stroke, including diagonal joins and gaps within one column.
    static void connected(Bitmap image, int frame) {
        final int side = 124;
        int[] pixels = new int[side * side], queue = new int[pixels.length];
        image.getPixels(pixels, 0, side, 190, 190, side, side);
        int seed = -1, total = 0;
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = Color.green(pixels[i]) >= 125 ? 1 : 0;
            if (pixels[i] == 1) { total++; seed = i; }
        }
        if (total == 0) return;
        pixels[seed] = 0;
        queue[0] = seed;
        int count = 1;
        for (int head = 0; head < count; head++) {
            int index = queue[head];
            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                int x = index % side + dx, y = index / side + dy;
                if (x < 0 || y < 0 || x >= side || y >= side) continue;
                int next = y * side + x;
                if (pixels[next] == 0) continue;
                pixels[next] = 0;
                queue[count++] = next;
            }
        }
        if (count != total) throw new AssertionError("Disconnected check at frame " + frame);
    }

    private static void checkHaptics(PickerTestActivity host) {
        class Probe extends View {
            int calls, accepted = -1;
            Probe() { super(host); }
            @Override public boolean performHapticFeedback(int effect) {
                calls++;
                return effect == accepted;
            }
        }
        Probe probe = new Probe();
        probe.setHapticFeedbackEnabled(true);
        probe.accepted = 7;
        WearHaptics.play(probe, 7, 8);
        if (probe.calls != 1) throw new AssertionError("Repeated accepted haptic");
        probe.calls = 0;
        probe.accepted = 8;
        WearHaptics.play(probe, 7, 8);
        if (probe.calls != 2) throw new AssertionError("Missing semantic fallback");
        probe.calls = 0;
        probe.accepted = android.view.HapticFeedbackConstants.VIRTUAL_KEY;
        WearHaptics.result(probe, true);
        if (probe.calls != (android.os.Build.VERSION.SDK_INT >= 30 ? 3 : 2))
            throw new AssertionError("Missing legacy confirmation");
        probe.calls = 0;
        probe.setHapticFeedbackEnabled(false);
        WearHaptics.result(probe, false);
        WearHaptics.step(probe, true);
        WearHaptics.toggle(probe, true);
        if (probe.calls != 0) throw new AssertionError("Disabled feedback");
    }

    static void exercise(GoldenCapture suite, PickerTestActivity host) {
        WearConfirmationDialog[] dialog = new WearConfirmationDialog[1];
        suite.runOnMainSync(() -> {
            checkHaptics(host);
            WearIcon icon = new WearIcon(host);
            icon.setImageDrawable(new ColorDrawable(Color.RED));
            icon.setTintColor(Color.BLUE);
            icon.measure(0, 0);
            if (icon.getMeasuredWidth() != Ui.dp(host, 24)) throw new AssertionError("Icon fallback");
            icon.layout(0, 0, 48, 48);
            Bitmap image = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(image);
            icon.draw(canvas);
            if (image.getPixel(24, 24) != Color.BLUE) throw new AssertionError("Icon tint");
            icon.clearColorFilter();
            icon.draw(canvas);
            if (image.getPixel(24, 24) != Color.RED) throw new AssertionError("Icon source color");
            WearConfirmationDialog.Content custom = new WearConfirmationDialog.Content(host, icon,
                    "A long custom confirmation that must fit in three lines on small screens", true);
            int spec = View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY);
            custom.measure(spec, spec);
            custom.layout(0, 0, 320, 320);
            View text = custom.getChildAt(1);
            if (text.getTop() <= icon.getBottom() || text.getBottom() > 320)
                throw new AssertionError("Caption overlaps icon or screen edge");
            WearAlertDialog.Content alert = new WearAlertDialog.Content(host, "Confirm", null, null);
            WearDialog modal = new WearDialog(host, alert);
            modal.setCancelable(false);
            modal.show();
            modal.onBackPressed();
            if (!modal.isShowing()) throw new AssertionError("Non-cancelable dialog");
            modal.setCancelable(true);
            modal.onBackPressed();
            if (modal.isShowing()) throw new AssertionError("Cancelable dialog");
            dialog[0] = new WearConfirmationDialog(custom);
            dialog[0].setDurationMillis(250).show();
            dialog[0].cancel();
            dialog[0].setDurationMillis(1050).show();
        });
        SystemClock.sleep(500);
        suite.runOnMainSync(() -> {
            if (!dialog[0].isShowing()) throw new AssertionError("Stale timeout");
            View parent = (View) dialog[0].getWindow().getDecorView().findViewById(android.R.id.content);
            if (((android.view.ViewGroup) parent).getChildAt(0).getAlpha() == 0)
                throw new AssertionError("Reopened dialog stayed transparent");
        });
        SystemClock.sleep(800);
        suite.runOnMainSync(() -> {
            if (dialog[0].isShowing()) throw new AssertionError("Missing timeout");
        });
    }
}
