package dev.javawear.demo;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

/** Exercise real page creation, attachment, layout and drawing without a test framework. */
public final class LegacySmoke extends Instrumentation {
    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        start();
    }

    private final java.util.concurrent.CountDownLatch resumed = new java.util.concurrent.CountDownLatch(1);
    private MainActivity activity;

    @Override public void callActivityOnResume(Activity host) {
        super.callActivityOnResume(host);
        if (host instanceof MainActivity) {
            activity = (MainActivity) host;
            resumed.countDown();
        }
    }

    @Override public void onStart() {
        Intent intent = new Intent(getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getTargetContext().startActivity(intent);
        try {
            if (!resumed.await(60, java.util.concurrent.TimeUnit.SECONDS)) throw new AssertionError("Launch timed out");
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
        MainActivity host = activity;
        Bitmap image = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888);
        String[] routes = {"home", "edgeDemo", "pickerMenu", "timePicker", "seconds", "period",
                "date", "boundedDate", "duration", "boundedDuration", "dialogs", "horizontal",
                "vertical", "reveal", "buttons", "split", "selection", "progress", "longList",
                "picker", "stepper", "ambient", "confirmation"};
        for (String route : routes) {
            Bundle result = new Bundle();
            result.putString("page", route);
            sendStatus(1, result);
            runOnMainSync(() -> {
                Bundle args = new Bundle();
                args.putString("title", "Test");
                args.putCharSequence("message", "OK");
                View page = host.createPage(route, args);
                host.setContentView(page, new ViewGroup.LayoutParams(-1, -1));
                int spec = View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY);
                page.measure(spec, spec);
                page.layout(0, 0, 320, 320);
                image.eraseColor(0);
                page.draw(new Canvas(image));
                if (page instanceof dev.javawear.md3.WearScreen) {
                    android.widget.ListView list = ((dev.javawear.md3.WearScreen) page).getList();
                    for (int row = 1; row < list.getCount(); row++) {
                        list.setSelection(row);
                        page.measure(spec, spec);
                        page.layout(0, 0, 320, 320);
                        page.draw(new Canvas(image));
                    }
                }
                if (page.getWidth() != 320 || page.getHeight() != 320)
                    throw new AssertionError("Invalid size for " + route);
            });
            runOnMainSync(() -> {});
        }
        runOnMainSync(host::finish);
        Bundle result = new Bundle();
        result.putInt("pages", routes.length);
        finish(Activity.RESULT_OK, result);
    }
}
