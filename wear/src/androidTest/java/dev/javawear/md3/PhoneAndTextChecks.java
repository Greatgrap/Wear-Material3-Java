package dev.javawear.md3;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.View;

final class PhoneAndTextChecks {
    static void exercise(GoldenCapture suite, PickerTestActivity host) {
        WearOpenOnPhoneDialog[] dialogs = new WearOpenOnPhoneDialog[1];
        int[] dismissed = new int[1];
        suite.runOnMainSync(() -> {
            checkText(host);
            WearOpenOnPhoneDialog.Content page = new WearOpenOnPhoneDialog.Content(host, "Check your phone");
            page.layout(0, 0, 400, 400);
            Bitmap early = frame(page, 0), middle = frame(page, 1800), last = frame(page, 3999);
            if (early.sameAs(middle) || middle.sameAs(last)
                    || middle.getPixel(110, 192) == last.getPixel(110, 192))
                throw new AssertionError("Phone transition did not change");
            page.setReduceMotion(true);
            if (!frame(page, 0).sameAs(frame(page, 3000)))
                throw new AssertionError("Reduced phone animation moved");
            WearOpenOnPhoneDialog dialog = dialogs[0] = new WearOpenOnPhoneDialog(host);
            dialog.setOnDismissListener(d -> dismissed[0]++);
            dialog.setDurationMillis(300).show();
            dialog.cancel();
            dialog.setDurationMillis(1000).show();
        });
        SystemClock.sleep(520);
        suite.runOnMainSync(() -> {
            if (!dialogs[0].isShowing() || dismissed[0] != 1)
                throw new AssertionError("Earlier timeout dismissed the new dialog");
        });
        SystemClock.sleep(700);
        suite.runOnMainSync(() -> {
            if (dialogs[0].isShowing() || dismissed[0] != 2)
                throw new AssertionError("Phone timeout or duplicate dismissal");
        });
    }

    private static Bitmap frame(WearOpenOnPhoneDialog.Content view, int elapsed) {
        Bitmap image = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888);
        view.drawFrame(new Canvas(image), elapsed);
        return image;
    }

    private static void checkText(PickerTestActivity host) {
        WearAnimatedText text = new WearAnimatedText(host);
        text.setText("08:31");
        text.setFontRange(26, 26, 200, 900, 75, 125);
        Bitmap start = draw(text, 0), middle = draw(text, .5f), end = draw(text, 1);
        if (start.getWidth() != end.getWidth() || start.getHeight() != end.getHeight()
                || start.sameAs(middle) || middle.sameAs(end))
            throw new AssertionError("Font interpolation or bounds");
        text.setReduceMotion(true);
        if (!end.sameAs(draw(text, 0))) throw new AssertionError("Expected final font");
        text.setReduceMotion(false);
        if (!start.sameAs(draw(text, 0))) throw new AssertionError("Lost requested fraction");
        text.setText("时间 08:31");
        draw(text, .8f);
        text.setText("");
        text.measure(0, 0);
        if (text.getMeasuredWidth() != 0) throw new AssertionError("Empty animated text");
    }

    private static Bitmap draw(WearAnimatedText text, float fraction) {
        text.setProgressFraction(fraction);
        text.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        text.layout(0, 0, text.getMeasuredWidth(), text.getMeasuredHeight());
        Bitmap image = Bitmap.createBitmap(text.getWidth(), text.getHeight(), Bitmap.Config.ARGB_8888);
        text.draw(new Canvas(image));
        return image;
    }
}
