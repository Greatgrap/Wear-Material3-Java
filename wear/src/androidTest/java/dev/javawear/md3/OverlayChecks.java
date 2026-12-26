package dev.javawear.md3;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ScrollView;

final class OverlayChecks {
    static void exercise(PickerTestActivity host) {
        WearStepper stepper = new WearStepper(host);
        WearLevelIndicator level = new WearLevelIndicator(host);
        stepper.setRange(-5, 5);
        stepper.setLevelIndicator(level);
        if (level.getLevel() != .5f) throw new AssertionError("Initial gauge");
        stepper.setRange(0, 0);
        stepper.setEnabled(false);
        if (level.isEnabled() || level.getLevel() != 0) throw new AssertionError("Fixed range");
        stepper.setLevelIndicator(null);
        stepper.setEnabled(true);
        stepper.setRange(0, 10);
        stepper.setValue(8);
        if (level.getLevel() != 0 || level.isEnabled()) throw new AssertionError("Unlinked gauge");

        WearPager pager = new WearPager(host);
        for (int i = 0; i < 9; i++) pager.addPage(new View(host));
        WearPageIndicator dots = new WearPageIndicator(host);
        layout(pager);
        layout(dots);
        for (boolean vertical : new boolean[]{false, true}) {
            pager.setVertical(vertical);
            pager.setCurrentPage(4, false);
            pager.beginDrag();
            pager.drag(-160);
            Bitmap builtIn = render(pager);
            pager.setPageIndicator(dots);
            Bitmap external = render(pager);
            if (builtIn.sameAs(external)) throw new AssertionError("Duplicate page dots");
            dots.draw(new Canvas(external));
            if (!builtIn.sameAs(external)) throw new AssertionError("Fractional page position");
            pager.setPageIndicator(null);
            if (!builtIn.sameAs(render(pager))) throw new AssertionError("Page dots not restored");
        }
        dots.setPages(1, 0);
        Bitmap blank = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888);
        if (!blank.sameAs(render(dots))) throw new AssertionError("Redundant page dot");

        FrameLayout root = new FrameLayout(host);
        ScrollView scroll = new ScrollView(host);
        View content = new View(host);
        content.setMinimumHeight(960);
        scroll.addView(content, -1, -2);
        WearScrollIndicator indicator = new WearScrollIndicator(host);
        indicator.bind(scroll);
        root.addView(scroll, -1, -1);
        root.addView(indicator, -1, -1);
        host.setContentView(root);
        layout(root);
        WearScrollIndicator manual = new WearScrollIndicator(host);
        layout(manual);
        if (content.getHeight() != 960 || scroll.getHeight() != 320)
            throw new AssertionError("Unexpected viewport " + content.getHeight() + "/" + scroll.getHeight());
        for (int y : new int[]{0, 640, 320, 0, 640}) {
            scroll.scrollTo(0, y);
            root.getViewTreeObserver().dispatchOnPreDraw();
            manual.setScroll(y / 640f, 1 / 3f);
            Bitmap frame = render(indicator);
            if (blank.sameAs(frame) || !frame.sameAs(render(manual)))
                throw new AssertionError("Scroll position stale at " + y);
        }
        indicator.setReverseDirection(true);
        manual.setScroll(0, 1 / 3f);
        if (!render(indicator).sameAs(render(manual))) throw new AssertionError("Reversed scroll");
        indicator.setReverseDirection(false);
        scroll.setPadding(0, 20, 0, 12);
        layout(root);
        scroll.scrollTo(0, 336);
        root.getViewTreeObserver().dispatchOnPreDraw();
        manual.setScroll(.5f, .3f);
        if (!render(indicator).sameAs(render(manual))) throw new AssertionError("Padded viewport");
        // Manual input must detach the old source, and unbind must clear manual state too.
        indicator.setScroll(0, .1f);
        scroll.scrollTo(0, 672);
        root.getViewTreeObserver().dispatchOnPreDraw();
        manual.setScroll(0, .3f);
        if (!render(indicator).sameAs(render(manual))) throw new AssertionError("Manual or minimum size");
        indicator.bind(null);
        if (!blank.sameAs(render(indicator))) throw new AssertionError("Unbound indicator still visible");
        indicator.bind(scroll);
        manual.setScroll(1, .3f);
        if (!render(indicator).sameAs(render(manual))) throw new AssertionError("Rebind at bottom");
        scroll.removeAllViews();
        root.getViewTreeObserver().dispatchOnPreDraw();
        if (!blank.sameAs(render(indicator))) throw new AssertionError("Empty viewport");
        manual.setScroll(.25f, .9f);
        Bitmap capped = render(manual);
        manual.setScroll(.25f, .7f);
        if (!capped.sameAs(render(manual))) throw new AssertionError("Maximum size");
        manual.setColors(0, 0xffffffff);
        manual.setScroll(.16f, .3f);
        // The upper track is shorter than the gap. It should shrink to a dot before vanishing.
        Bitmap dot = render(manual);
        int topPixels = 0;
        float density = host.getResources().getDisplayMetrics().density;
        for (int y = 0; y < 160 - 15 * density; y++)
            for (int x = 160; x < 320; x++)
                if ((dot.getPixel(x, y) >>> 24) > 20) topPixels++;
        if (topPixels == 0) throw new AssertionError("Short track disappeared");
        manual.setColors(0xffffffff, 0);
        manual.setScroll(0, .3f);
        for (boolean rtl : new boolean[]{false, true}) {
            manual.setLayoutDirection(rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            layout(manual);
            for (boolean reverse : new boolean[]{false, true}) {
                manual.setReverseDirection(reverse);
                Bitmap sample = render(manual);
                int ink = 0;
                for (int y = 0; y < 320; y++) for (int x = 0; x < 320; x++) {
                    if ((sample.getPixel(x, y) >>> 24) <= 30) continue;
                    if ((x < 160) != rtl || (y > 160) != reverse)
                        throw new AssertionError("Thumb side or direction");
                    ink++;
                }
                if (ink == 0) throw new AssertionError("Missing thumb");
                sample.recycle();
            }
        }
    }

    private static void layout(View view) {
        int spec = View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY);
        view.measure(spec, spec);
        view.layout(0, 0, 320, 320);
    }

    private static Bitmap render(View view) {
        Bitmap image = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(image));
        return image;
    }
}
