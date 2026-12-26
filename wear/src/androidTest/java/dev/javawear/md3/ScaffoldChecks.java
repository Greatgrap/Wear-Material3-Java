package dev.javawear.md3;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

final class ScaffoldChecks {
    static void exercise(GoldenCapture suite, PickerTestActivity host) {
        WearAppScaffold[] active = new WearAppScaffold[1];
        WearPager[] pager = new WearPager[1];
        WearScreenScaffold[] detail = new WearScreenScaffold[1];
        suite.runOnMainSync(() -> {
            int before = WearTheme.color(host, R.color.wear_primary);
            WearTheme.Scope parent = new WearTheme.Scope(host).colorOverride(R.color.wear_primary, 0xff33ccaa)
                    .textStyle(WearText.Style.TITLE_LARGE).cornerLarge(12);
            WearTheme.Scope theme = new WearTheme.Scope(parent).reduceMotion(true);
            if (WearTheme.color(theme, R.color.wear_primary) != 0xff33ccaa
                    || WearTheme.color(host, R.color.wear_primary) != before
                    || WearTheme.largeCorner(theme) != Ui.dp(host, 12)
                    || !WearMotion.reduced(theme)) throw new AssertionError("Theme inheritance");
            WearText text = new WearText(theme);
            if (WearTheme.textStyle(theme) != WearText.Style.TITLE_LARGE)
                throw new AssertionError("Type scale inheritance");
            for (WearText.Style style : WearText.Style.values()) {
                text.setTextStyle(style);
                if (text.getTextSize() <= 0) throw new AssertionError("Invalid style " + style);
            }
            arc(theme);
            swipe(theme);
            WearAppScaffold app = active[0] = new WearAppScaffold(theme);
            WearPagerScaffold pages = new WearPagerScaffold(theme);
            app.setContent(pages);
            WearPager p = pager[0] = pages.getPager();
            WearScreenScaffold screen = detail[0] = new WearScreenScaffold(theme);
            View longContent = new View(theme);
            longContent.setMinimumHeight(2000);
            screen.setContent(longContent);
            screen.setScrollable(false);
            screen.setScrollable(true);
            screen.setEdgeButton(new EdgeButton(theme));
            p.addPage(new WearScreen(theme));
            p.addPage(screen);
            host.setContentView(app);
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            if (active[0].getClock().isShown()) throw new AssertionError("Duplicate clock");
            pager[0].setCurrentPage(1, false);
            active[0].getViewTreeObserver().dispatchOnPreDraw();
            if (!active[0].getClock().isShown()) throw new AssertionError("Missing shared clock");
            View viewport = detail[0].getScrollView();
            verticalTouch(viewport, MotionEvent.ACTION_DOWN, 270);
            verticalTouch(viewport, MotionEvent.ACTION_MOVE, 160);
            verticalTouch(viewport, MotionEvent.ACTION_MOVE, 30);
            if (!detail[0].isDragging()) throw new AssertionError("Scroll drag missing");
            active[0].getViewTreeObserver().dispatchOnPreDraw();
            if (active[0].getClock().getAlpha() != 0) throw new AssertionError("Scroll away");
        });
        SystemClock.sleep(2250);
        suite.runOnMainSync(() -> {
            if (active[0].getClock().getAlpha() != 0 || detail[0].getScrollIndicator().getAlpha() != 1)
                throw new AssertionError("Overlays changed during held scroll");
            verticalTouch(detail[0].getScrollView(), MotionEvent.ACTION_CANCEL, 30);
        });
        SystemClock.sleep(2250);
        suite.runOnMainSync(() -> {
            if (active[0].getClock().getAlpha() != 1 || detail[0].getScrollIndicator().getAlpha() != 0)
                throw new AssertionError("Idle overlays");
            detail[0].setClockVisible(false);
            active[0].getViewTreeObserver().dispatchOnPreDraw();
            if (active[0].getClock().isShown()) throw new AssertionError("Clock override");
            testViewportRestoration(host);
            testObserverLifecycle(host);
        });
        checkPaging(suite, host);
        checkRevealMotion(suite, host);
    }

    private static void checkRevealMotion(GoldenCapture suite, PickerTestActivity host) {
        SwipeToReveal[] holder = new SwipeToReveal[1];
        int[] calls = {0};
        suite.runOnMainSync(() -> {
            WearTheme.Scope theme = new WearTheme.Scope(host).reduceMotion(true);
            SwipeToReveal row = new SwipeToReveal(theme, new View(theme), "Save", v -> calls[0]++);
            row.setSecondaryAction("Pin", v -> {});
            row.setUndoAction("Undo", v -> calls[0]--);
            holder[0] = row;
            host.setContentView(row);
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            SwipeToReveal row = holder[0];
            View content = row.getChildAt(3);
            row.beginDrag();
            row.drag(-row.getWidth());
            float stretch = content.getTranslationX();
            row.beginDrag();
            row.drag(0);
            if (Math.abs(content.getTranslationX() - stretch) > 1)
                throw new AssertionError("Interrupted reveal jumped");
            row.release(-2000, false);
            if (!row.isOpen() || content.getTranslationX() <= stretch)
                throw new AssertionError("Reduced reveal did not settle");
            row.beginDrag();
            row.drag(row.getWidth() * .25f);
            row.release(2000, false);
            if (row.isOpen() || content.getTranslationX() != 0)
                throw new AssertionError("Reverse fling did not close");
            row.setFullSwipeEnabled(true);
            row.beginDrag();
            row.drag(-row.getWidth());
            row.setEnabled(false);
            row.release(-2000, false);
            if (calls[0] != 0 || content.getTranslationX() != 0)
                throw new AssertionError("Disabled during full swipe");
            row.setEnabled(true);
            row.performAccessibilityAction(R.id.wear_reveal_action, null);
            if (calls[0] != 1 || !row.canUndo() || row.getChildAt(2).getAlpha() != 1)
                throw new AssertionError("Delayed undo");
            if (!row.undoLastAction() || calls[0] != 0) throw new AssertionError("Undo failed");
        });
    }

    private static void verticalTouch(View view, int action, int y) {
        MotionEvent event = MotionEvent.obtain(0, SystemClock.uptimeMillis(), action, 140, y, 0);
        view.dispatchTouchEvent(event);
        event.recycle();
    }

    private static void checkPaging(GoldenCapture suite, PickerTestActivity host) {
        WearPagerScaffold[] holder = new WearPagerScaffold[1];
        suite.runOnMainSync(() -> {
            WearPagerScaffold pages = holder[0] = new WearPagerScaffold(new WearTheme.Scope(host).reduceMotion(true));
            WearPager pager = pages.getPager();
            pager.setSnapPositionalThreshold(.35f);
            for (int i = 0; i < 3; i++) pager.addPage(new View(host));
            host.setContentView(pages);
        });
        suite.waitForIdleSync();
        suite.runOnMainSync(() -> {
            WearPager p = holder[0].getPager();
            for (boolean vertical : new boolean[] {true, false}) {
                p.setVertical(vertical);
                p.beginDrag();
                p.drag(-.34f * (vertical ? p.getHeight() : p.getWidth()));
                p.release(0, false);
                if (p.getPagePosition() != 0) throw new AssertionError("Short drag");
                p.beginDrag();
                p.drag(-.36f * (vertical ? p.getHeight() : p.getWidth()));
                p.release(0, false);
                if (p.getPagePosition() != 1) throw new AssertionError("Snap threshold");
                p.setCurrentPage(0, false);
            }
            touch(p, MotionEvent.ACTION_DOWN, 270);
            touch(p, MotionEvent.ACTION_MOVE, 160);
            float held = p.getPagePosition();
            if (held <= 0) throw new AssertionError("Drag missing");
            fingers(p, MotionEvent.ACTION_POINTER_DOWN | (1 << 8), 160, 30);
            fingers(p, MotionEvent.ACTION_POINTER_UP, 160, 30);
            fingers(p, MotionEvent.ACTION_MOVE, 30);
            if (p.getPagePosition() != held) throw new AssertionError("Pointer handoff jumped");
            fingers(p, MotionEvent.ACTION_MOVE, 20);
            if (p.getPagePosition() <= held) throw new AssertionError("New pointer ignored");
        });
        SystemClock.sleep(2250);
        suite.runOnMainSync(() -> {
            WearPagerScaffold pages = holder[0];
            if (pages.getPageIndicator().getAlpha() != 1) throw new AssertionError("Hidden mid-drag");
            fingers(pages.getPager(), MotionEvent.ACTION_CANCEL, 20);
            if (pages.getPager().getPagePosition() != 0) throw new AssertionError("Cancel");
        });
        SystemClock.sleep(2250);
        suite.runOnMainSync(() -> {
            if (holder[0].getPageIndicator().getAlpha() != 0) throw new AssertionError("Idle pager");
        });
    }

    @SuppressWarnings("deprecation")
    private static void fingers(View view, int action, int... xs) {
        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[xs.length];
        for (int i = 0; i < xs.length; i++) {
            coords[i] = new MotionEvent.PointerCoords();
            coords[i].x = xs[i];
            coords[i].y = 160;
        }
        MotionEvent event = MotionEvent.obtain(0, SystemClock.uptimeMillis(), action, xs.length,
                xs.length == 2 ? new int[] {0, 7} : new int[] {7}, coords, 0, 1, 1, 0, 0, 0, 0);
        view.dispatchTouchEvent(event);
        event.recycle();
    }

    private static void testViewportRestoration(PickerTestActivity host) {
        WearNavigator.PageFactory build = (route, args) -> {
            WearAppScaffold app = new WearAppScaffold(host);
            WearPagerScaffold pages = new WearPagerScaffold(host);
            for (int i = 0; i < 2; i++) {
                WearScreenScaffold screen = new WearScreenScaffold(host);
                View tall = new View(host);
                tall.setMinimumHeight(2400);
                screen.setContent(tall);
                pages.getPager().addPage(screen);
            }
            app.setContent(pages);
            return app;
        };
        WearNavigator original = new WearNavigator(host);
        original.setPageFactory(build);
        original.navigate("test");
        WearPager p = layoutPager(original);
        for (int i = 0; i < 2; i++) {
            p.setCurrentPage(i, false);
            ((WearScreenScaffold) p.getChildAt(i)).getScrollView().scrollTo(0, 240 + 320 * i);
        }
        WearNavigator copy = new WearNavigator(host);
        copy.setPageFactory(build);
        if (!copy.restoreStack(original.saveStack())) throw new AssertionError("Stack not restored");
        // A second recreation may occur before the first layout.
        WearNavigator again = new WearNavigator(host);
        again.setPageFactory(build);
        again.restoreStack(copy.saveStack());
        p = layoutPager(again);
        if (p.getCurrentPage() != 1) throw new AssertionError("Lost scaffold page");
        for (int i = 0; i < 2; i++) {
            if (((WearScreenScaffold) p.getChildAt(i)).offset() != 240 + 320 * i)
                throw new AssertionError("Lost scroll on page " + i);
        }
    }

    private static WearPager layoutPager(WearNavigator nav) {
        int spec = View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY);
        nav.measure(spec, spec);
        nav.layout(0, 0, 320, 320);
        WearAppScaffold app = (WearAppScaffold) nav.activePage();
        return ((WearPagerScaffold) app.getContent()).getPager();
    }

    private static void testObserverLifecycle(PickerTestActivity host) {
        FrameLayout frame = new FrameLayout(host);
        host.setContentView(frame);
        View root = frame.getRootView();
        int tag = R.id.wear_motion_observer;
        if (root.getTag(tag) != null) throw new AssertionError("Old screen still observing");
        WearButton late = new WearButton(host);
        frame.addView(late);
        late.setVariant(WearButton.Variant.SWITCH);
        Object observer = root.getTag(tag);
        if (observer == null) throw new AssertionError("Late binding ignored");
        frame.addView(new WearSlider(host));
        frame.removeView(late);
        if (root.getTag(tag) != observer) throw new AssertionError("Observer was replaced");
        frame.removeAllViews();
        if (root.getTag(tag) != null) throw new AssertionError("Observer survived last detach");
    }

    private static void arc(android.content.Context c) {
        WearCurvedText arc = new WearCurvedText(c);
        SpannableString message = new SpannableString("ABC 98765");
        message.setSpan(new ForegroundColorSpan(0xffff0000), 0, 3, 33);
        arc.setText(message);
        arc.setMaxSweepDegrees(120);
        arc.layout(0, 0, 400, 400);
        Bitmap image = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        for (int side = 0; side < 2; side++) {
            image.eraseColor(0);
            arc.setClockwise(side == 0);
            arc.setAnchorDegrees(side == 0 ? -90 : 90);
            arc.draw(canvas);
            int red = 0, white = 0;
            for (int y = 200 * side; y < 200 * side + 200; y++) for (int x = 0; x < 400; x++) {
                int pixel = image.getPixel(x, y);
                if ((pixel >>> 24) < 100) continue;
                if ((pixel & 255) < 50) red++;
                else white++;
            }
            if (red == 0 || white == 0) throw new AssertionError("Arc paint " + side);
        }
        arc.setMaxSweepDegrees(1);
        arc.draw(canvas);
        image.recycle();
    }

    private static void nestedDrag(android.content.Context c) {
        WearSwipeToDismissBox box = new WearSwipeToDismissBox(c);
        box.setReduceMotion(true);
        FrameLayout front = new FrameLayout(c);
        View slider = new View(c) {
            @Override public boolean canScrollHorizontally(int direction) { return direction < 0; }
        };
        slider.setClickable(true);
        FrameLayout.LayoutParams bounds = new FrameLayout.LayoutParams(320, 80);
        bounds.topMargin = 440;
        front.addView(slider, bounds);
        front.setClickable(true);
        box.setLayers(new View(c), front);
        int spec = View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY);
        box.measure(spec, spec);
        box.layout(0, 0, 320, 320);
        front.scrollTo(0, 320);
        touch(box, MotionEvent.ACTION_DOWN, 90);
        touch(box, MotionEvent.ACTION_MOVE, 260);
        if (box.getProgress() != 0) throw new AssertionError("Dismiss stole scrolled control");
        touch(box, MotionEvent.ACTION_CANCEL, 260);

        // The reserved screen edge still dismisses. Transfer before interception.
        touch(box, MotionEvent.ACTION_DOWN, 12);
        fingers(box, MotionEvent.ACTION_POINTER_DOWN | (1 << 8), 12, 180);
        fingers(box, MotionEvent.ACTION_POINTER_UP, 12, 180);
        fingers(box, MotionEvent.ACTION_MOVE, 180);
        if (box.getProgress() != 0) throw new AssertionError("Pointer change started dismissal");
        fingers(box, MotionEvent.ACTION_MOVE, 280);
        if (box.getProgress() <= 0) throw new AssertionError("Reserved edge did not dismiss");
        fingers(box, MotionEvent.ACTION_CANCEL, 280);
        if (box.getProgress() != 0 || box.getChildCount() != 2)
            throw new AssertionError("Nested dismissal failed to cancel");
    }

    private static void swipe(android.content.Context c) {
        nestedDrag(c);
        WearSwipeToDismissBox box = new WearSwipeToDismissBox(c);
        int[] count = {0};
        View back = new View(c);
        box.setLayers(back, new FrameLayout(c));
        box.setOnDismissed(() -> count[0]++);
        box.setReduceMotion(true);
        int spec = View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY);
        box.measure(spec, spec);
        box.layout(0, 0, 320, 320);
        touch(box, MotionEvent.ACTION_DOWN, 30);
        touch(box, MotionEvent.ACTION_MOVE, 220);
        if (box.getProgress() == 0) throw new AssertionError("Swipe not captured");
        float held = box.getProgress();
        fingers(box, MotionEvent.ACTION_POINTER_DOWN | (1 << 8), 220, 48);
        fingers(box, MotionEvent.ACTION_POINTER_UP, 220, 48);
        fingers(box, MotionEvent.ACTION_MOVE, 48);
        if (box.getProgress() != held) throw new AssertionError("Dismiss jumped on handoff");
        fingers(box, MotionEvent.ACTION_MOVE, 15);
        if (box.getProgress() >= held) throw new AssertionError("Reverse drag ignored");
        fingers(box, MotionEvent.ACTION_CANCEL, 15);
        if (box.getProgress() != 0 || count[0] != 0) throw new AssertionError("Cancelled swipe");
        box.setSwipeEnabled(false);
        touch(box, MotionEvent.ACTION_DOWN, 30);
        touch(box, MotionEvent.ACTION_MOVE, 260);
        touch(box, MotionEvent.ACTION_UP, 290);
        if (box.getProgress() != 0 || count[0] != 0) throw new AssertionError("Disabled swipe");
        box.setSwipeEnabled(true);
        touch(box, MotionEvent.ACTION_DOWN, 30);
        touch(box, MotionEvent.ACTION_MOVE, 250);
        touch(box, MotionEvent.ACTION_UP, 290);
        if (count[0] != 1 || box.getChildCount() != 1 || back.getVisibility() != View.VISIBLE)
            throw new AssertionError("Committed swipe");
    }

    private static void touch(View v, int action, int x) {
        MotionEvent e = MotionEvent.obtain(0, x, action, x, 160, 0);
        v.dispatchTouchEvent(e);
        e.recycle();
    }
}
