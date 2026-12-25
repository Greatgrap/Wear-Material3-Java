package dev.javawear.md3;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

final class GestureChecks {
    static void exercise(GoldenCapture suite, PickerTestActivity host) {
        WearGestureIndicator[] active = new WearGestureIndicator[1];
        suite.runOnMainSync(() -> {
            for (boolean wrist : new boolean[]{false, true}) {
                Bitmap first = frame(wrist, 0);
                if (first.sameAs(frame(wrist, wrist ? 300 : 131))
                        || !first.sameAs(frame(wrist, wrist ? 600 : 617)))
                    throw new AssertionError("Hand animation keyframes");
            }
            WearButton button = new WearButton(host).setLabel("Confirm");
            WearGestureIndicator hint = active[0] = button.getGestureIndicator();
            button.setReduceMotion(true);
            hint.show(WearGestureIndicator.Action.PRIMARY);
            host.setContentView(button);
            button.layout(0, 0, 200, 100);
            Bitmap left = render(button);
            hint.setRightWrist(true);
            if (left.sameAs(render(button))) throw new AssertionError("Hand did not mirror");
            hint.show(WearGestureIndicator.Action.DISMISS);
        });
        SystemClock.sleep(2050);
        suite.runOnMainSync(() -> {
            if (active[0].isShowing()) throw new AssertionError("Replay did not finish");
            active[0].show(WearGestureIndicator.Action.PRIMARY);
            WearPager pager = new WearPager(host);
            pager.addPage(new View(host));
            pager.addPage(new View(host));
            host.setContentView(pager);
            if (active[0].isShowing()) throw new AssertionError("Detached hint");
            interrupt(pager, pager.getGestureIndicator());
            if (pager.getChildCount() != 2) throw new AssertionError("Hint added a page");
            WearList list = new WearScreen(host).getList();
            interrupt(list, list.getGestureIndicator());
        });
    }

    private static void interrupt(View view, WearGestureIndicator hint) {
        hint.show(WearGestureIndicator.Action.PRIMARY);
        MotionEvent down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 1, 1, 0);
        view.dispatchTouchEvent(down);
        down.recycle();
        if (hint.isShowing()) throw new AssertionError("Touch did not stop hint");
    }

    private static Bitmap render(View view) {
        Bitmap image = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(image));
        return image;
    }

    private static Bitmap frame(boolean wrist, int ms) {
        Bitmap image = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.translate(72, 72);
        canvas.scale(4, 4);
        new GestureHand().draw(canvas, wrist, ms, -1);
        return image;
    }
}
