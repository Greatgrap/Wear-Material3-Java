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
        runOnMainSync(() -> {
            float density = host.getResources().getDisplayMetrics().density;
            dev.javawear.md3.WearListHeader title = new dev.javawear.md3.WearListHeader(host);
            int width = View.MeasureSpec.makeMeasureSpec(Math.round(160 * density), View.MeasureSpec.EXACTLY);
            title.setText("Title");
            title.measure(width, 0);
            if (title.getMeasuredHeight() < Math.round(48 * density)
                    || title.getPaddingLeft() != Math.round(14 * density)
                    || title.getPaddingBottom() != Math.round(12 * density))
                throw new AssertionError("List header spacing");
            title.setSubHeader(true).setIcon(R.drawable.ic_clock);
            title.setText("One two three four five six seven eight nine ten eleven twelve thirteen fourteen");
            title.measure(width, 0);
            title.layout(0, 0, title.getMeasuredWidth(), title.getMeasuredHeight());
            if (title.getPaddingBottom() != Math.round(8 * density)
                    || title.getCompoundDrawablePadding() != Math.round(6 * density)
                    || title.getLineCount() != 3 || title.getLayout().getEllipsisCount(2) == 0)
                throw new AssertionError("Subheader wrapping: " + title.getLineCount());
            title.setIcon(0);
            if (title.getCompoundPaddingLeft() != title.getPaddingLeft()
                    || title.getCompoundPaddingRight() != title.getPaddingRight())
                throw new AssertionError("Stale header icon");
            dev.javawear.md3.WearCard card = new dev.javawear.md3.WearCard(host)
                    .setAppName("Calendar").setTitle("Walk").setBody("4 PM").setOutlined(true);
            int inset = Math.round(12 * host.getResources().getDisplayMetrics().density);
            if (card.getPaddingLeft() != inset || card.getPaddingRight() != inset
                    || card.getPaddingTop() != inset || card.getPaddingBottom() != inset)
                throw new AssertionError("Card background changed content padding");
            dev.javawear.md3.WearToggleButton toggle = new dev.javawear.md3.WearToggleButton(host);
            toggle.setShape(dev.javawear.md3.WearToggleButton.Shape.VARIANT);
            toggle.setIcon(R.drawable.ic_clock);
            toggle.performClick();
            toggle.setEnabled(false);
            if (toggle.performClick() || !toggle.isChecked()) throw new AssertionError("Toggle state");
        });
        Bitmap image = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888);
        String[] routes = {"home", "edgeDemo", "pickerMenu", "timePicker", "seconds", "period",
                "date", "boundedDate", "duration", "boundedDuration", "dialogs", "horizontal",
                "vertical", "reveal", "buttons", "split", "selection", "progress", "longList",
                "picker", "stepper", "ambient", "confirmation", "animatedText",
                "gestures", "gestureHorizontal", "gestureVertical", "gestureScroll", "scrollOverlay",
                "inlineAlert", "linearResult", "connectionResult",
                "layoutMenu", "activityArc", "activityPages", "dismissBox"};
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
        runOnMainSync(() -> {
            Bundle saved = new Bundle();
            View original = host.createPage("scrollOverlay", saved);
            int spec = View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY);
            original.measure(spec, spec);
            original.layout(0, 0, 320, 320);
            android.widget.ScrollView scroll = (android.widget.ScrollView) ((ViewGroup) original).getChildAt(0);
            ((ViewGroup) scroll.getChildAt(0)).getChildAt(1).performClick();
            scroll.scrollTo(0, 180);
            if (scroll.getScrollY() != 180 || !saved.getBoolean("reverse"))
                throw new AssertionError("Scroll state not recorded");
            ViewGroup restored = (ViewGroup) host.createPage("scrollOverlay", new Bundle(saved));
            restored.measure(spec, spec);
            restored.layout(0, 0, 320, 320);
            scroll = (android.widget.ScrollView) restored.getChildAt(0);
            android.widget.Checkable toggle = (android.widget.Checkable) ((ViewGroup) scroll.getChildAt(0)).getChildAt(1);
            if (scroll.getScrollY() != 180 || !toggle.isChecked())
                throw new AssertionError("Scroll position or direction lost");
        });
        ScreenChecks.run(this, host);
        new WheelGestures(this).run(host);
        runOnMainSync(host::finish);
        Bundle result = new Bundle();
        result.putInt("pages", routes.length);
        finish(Activity.RESULT_OK, result);
    }
}
