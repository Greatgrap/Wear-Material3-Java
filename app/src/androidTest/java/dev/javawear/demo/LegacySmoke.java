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
    private static void assertFlat(android.widget.ListView list) {
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            if (child.getScaleX() != 1 || child.getScaleY() != 1 ||
                    child.getAlpha() != 1 || child.getTranslationY() != 0)
                throw new AssertionError("Unexpected edge transform on row " + i);
        }
    }

    // Read the rendered thumb, including overscan and round/straight geometry.
    private static int thumbCenter(Bitmap image, float density) {
        int sum = 0, count = 0;
        for (int y = 0; y < 320; y++) {
            for (int x = 319; x >= 320 - Math.round(11 * density); x--) {
                if (image.getPixel(x, y) == 0xffc6c6c6) {
                    sum += y;
                    count++;
                    break;
                }
            }
        }
        if (count == 0) throw new AssertionError("Missing scroll thumb");
        return sum / count;
    }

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

    @android.annotation.TargetApi(26)
    private static void turn(View root, float delta) {
        android.view.MotionEvent.PointerProperties p = new android.view.MotionEvent.PointerProperties();
        p.id = 0;
        android.view.MotionEvent.PointerCoords coords = new android.view.MotionEvent.PointerCoords();
        coords.setAxisValue(android.view.MotionEvent.AXIS_SCROLL, delta);
        long now = android.os.SystemClock.uptimeMillis();
        android.view.MotionEvent event = android.view.MotionEvent.obtain(now, now,
                android.view.MotionEvent.ACTION_SCROLL, 1,
                new android.view.MotionEvent.PointerProperties[]{p},
                new android.view.MotionEvent.PointerCoords[]{coords},
                0, 0, 1, 1, 0, 0, android.view.InputDevice.SOURCE_ROTARY_ENCODER, 0);
        try { root.dispatchGenericMotionEvent(event); }
        finally { event.recycle(); }
    }

    private static void checkHomeEntrances(MainActivity host) {
        if (android.os.Build.VERSION.SDK_INT >= 26 && !android.animation.ValueAnimator.areAnimatorsEnabled()) return;
        dev.javawear.md3.WearNavigator stack = new dev.javawear.md3.WearNavigator(host);
        stack.setPageFactory((route, args) -> new View(host));
        stack.push(new View(host));
        stack.layout(0, 0, 320, 800);
        HomeMenu home = new HomeMenu(stack);
        for (int i = 0; i < home.getCount(); i++) {
            if (!home.isEnabled(i)) continue;
            int depth = stack.getChildCount();
            home.getView(i, null, stack).performClick();
            View page = stack.getChildAt(depth);
            if (page == null || page.getScaleX() >= 1 || page.getAlpha() >= 1)
                throw new AssertionError("Skipped entrance at row " + i);
        }
        stack.setReduceMotion(true);
        stack.navigate("reduced");
        View page = stack.getChildAt(stack.getChildCount() - 1);
        if (page.getScaleX() != 1 || page.getAlpha() != 1) throw new AssertionError("Reduced entrance");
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
            checkHomeEntrances(host);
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
                "layoutMenu", "activityArc", "activityPages", "dismissBox", "about"};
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
                if ("confirmation".equals(route)) {
                    ViewGroup confirmation = (ViewGroup) page;
                    if (!(confirmation.getChildAt(0) instanceof dev.javawear.md3.WearConfirmationDialog.Content)
                            || confirmation.getChildAt(0).getHeight() <= 0
                            || confirmation.getChildAt(0).getBottom() > confirmation.getChildAt(2).getTop()
                            || confirmation.getChildAt(2).getBottom() > confirmation.getChildAt(3).getTop())
                        throw new AssertionError("Manual confirmation layout");
                }
                if (page instanceof dev.javawear.md3.WearScreen) {
                    android.widget.ListView list = ((dev.javawear.md3.WearScreen) page).getList();
                    if ("buttons".equals(route)) {
                        ViewGroup card = (ViewGroup) list.getAdapter().getView(list.getCount() - 3, null, list);
                        android.widget.TextView action = (android.widget.TextView) card.getChildAt(card.getChildCount() - 1);
                        card.performClick();
                        if (!"收起预报".contentEquals(action.getText())) throw new AssertionError("Expand");
                        card.setSelected(false); // ListView clears selection during layout.
                        card.performClick();
                        if (!"展开预报".contentEquals(action.getText())) throw new AssertionError("Collapse");
                    }
                    int previous = -1;
                    for (int row = 1; row < list.getCount(); row++) {
                        list.setSelection(row);
                        page.measure(spec, spec);
                        page.layout(0, 0, 320, 320);
                        page.draw(new Canvas(image));
                        if ("longList".equals(route) && (row == 1 || row == 500 || row == 1000)) {
                            int center = thumbCenter(image, page.getResources().getDisplayMetrics().density);
                            if (center <= previous || (row == 500 && Math.abs(center - 160) > 4))
                                throw new AssertionError("Thumb at row " + row + " moved from " + previous + " to " + center);
                            previous = center;
                            if (android.os.Build.VERSION.SDK_INT < 23 ||
                                    !page.getResources().getConfiguration().isScreenRound()) {
                                if (list.getHeight() != page.getHeight())
                                    throw new AssertionError("Unexpected rectangular overscan");
                                assertFlat(list);
                                if (row == 500) {
                                    dev.javawear.md3.WearList wearList = (dev.javawear.md3.WearList) list;
                                    wearList.setTransformEnabled(true);
                                    page.draw(new Canvas(image));
                                    wearList.setTransformEnabled(false);
                                    page.draw(new Canvas(image));
                                    assertFlat(list);
                                }
                            }
                        }
                    }
                    if ("progress".equals(route)) {
                        ViewGroup loading = (ViewGroup) list.getAdapter().getView(list.getCount() - 2, null, list);
                        ViewGroup status = (ViewGroup) loading.getChildAt(1);
                        android.widget.TextView caption = (android.widget.TextView) status.getChildAt(1);
                        if (caption.getLineCount() != 1 || caption.getWidth() + 1 < caption.getPaint().measureText("加载中"))
                            throw new AssertionError("Clipped loading caption");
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
            if (original.getBackground() == null ||
                    original.getBackground().getOpacity() != android.graphics.PixelFormat.OPAQUE)
                throw new AssertionError("Transparent scroll page");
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
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                turn(restored, -1);
                if (scroll.getScrollY() <= 180) throw new AssertionError("Independent rotary stalled");
                turn(restored, 1);
                if (Math.abs(scroll.getScrollY() - 180) > 1) throw new AssertionError("Reverse rotary drift");
            }
            // Simulate a tall phone, then resize the same view back to watch dimensions.
            for (int h : new int[]{2064, 320}) {
                int w = h == 320 ? 320 : 720;
                restored.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                restored.layout(0, 0, w, h);
                scroll.scrollTo(0, scroll.getChildAt(0).getHeight());
                if (scroll.getScrollY() < h) throw new AssertionError("Insufficient content at " + h);
                ViewGroup rows = (ViewGroup) scroll.getChildAt(0);
                rows.getChildAt(rows.getChildCount() - 1).performClick();
                if (scroll.getScrollY() != 0) throw new AssertionError("Return to top");
            }
        });
        ScreenChecks.run(this, host);
        new WheelGestures(this).run(host);
        runOnMainSync(host::finish);
        Bundle result = new Bundle();
        result.putInt("pages", routes.length);
        finish(Activity.RESULT_OK, result);
    }
}
