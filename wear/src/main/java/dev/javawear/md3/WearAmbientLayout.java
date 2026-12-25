package dev.javawear.md3;

import android.content.Context;
import android.graphics.Color;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.os.Build;

/**
 * Wrap interactive content in a minute-only ambient clock. The host can forward
 * Wear OS ambient callbacks. Display state is a fallback, not a keep-alive request.
 */
public final class WearAmbientLayout extends FrameLayout {
    private final FrameLayout interactive;
    private final TextView clock;
    private final DisplayObserver displays;
    private boolean ambient, explicit, lowBit, protect;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            removeCallbacks(this);
            if (!ambient || !isShown() || getWindowVisibility() != VISIBLE) return;
            long now = System.currentTimeMillis();
            updateAmbient(now);
            postDelayed(this, 60000 - now % 60000);
        }
    };

    public WearAmbientLayout(Context c) { this(c, null); }
    public WearAmbientLayout(Context c, AttributeSet attrs) {
        super(c, attrs);
        displays = Build.VERSION.SDK_INT >= 21 ? new DisplayObserver() : null;
        setBackgroundColor(Color.BLACK);
        interactive = new FrameLayout(c);
        addView(interactive, new LayoutParams(-1, -1));
        clock = new TextView(c);
        clock.setTextColor(Color.WHITE);
        clock.setTextSize(28);
        clock.setGravity(Gravity.CENTER);
        clock.setVisibility(INVISIBLE);
        WearTheme.Font.NUMERAL_SMALL.apply(clock);
        addView(clock, new LayoutParams(-1, -2, Gravity.CENTER));
    }

    @Override protected void onFinishInflate() {
        super.onFinishInflate();
        if (getChildCount() > 3) throw new IllegalStateException("Expected one interactive child");
        if (getChildCount() == 3) {
            View page = getChildAt(2);
            removeView(page);
            setContent(page);
        }
    }

    public void setContent(View page) {
        interactive.removeAllViews();
        interactive.addView(page, new LayoutParams(-1, -1));
    }

    public boolean isAmbient() { return ambient; }

    /** Call from the host's ambient entry callback or to preview the clock. */
    public void enterAmbient(boolean lowBitDisplay, boolean burnInProtection) {
        explicit = true;
        setMode(true, lowBitDisplay, burnInProtection);
    }

    public void exitAmbient() {
        explicit = false;
        syncDisplay();
    }

    private void setMode(boolean enabled, boolean lowBitDisplay, boolean burnInProtection) {
        if (enabled == ambient && lowBit == lowBitDisplay && protect == burnInProtection) return;
        ambient = enabled;
        lowBit = lowBitDisplay;
        protect = burnInProtection;
        interactive.setVisibility(enabled ? INVISIBLE : VISIBLE);
        clock.setVisibility(enabled ? VISIBLE : INVISIBLE);
        clock.getPaint().setAntiAlias(!lowBit);
        clock.getPaint().setSubpixelText(!lowBit);
        updateAmbient(System.currentTimeMillis());
        tick.run();
    }

    /** Refresh burn-in offsets when the host receives an ambient update. */
    public void updateAmbient() {
        updateAmbient(System.currentTimeMillis());
    }

    void updateAmbient(long now) {
        clock.setText(android.text.format.DateFormat.getTimeFormat(getContext()).format(new java.util.Date(now)));
        long minute = now / 60000;
        int shift = ambient && protect ? Ui.dp(getContext(), 3) : 0;
        clock.setTranslationX((minute % 3 - 1) * shift);
        clock.setTranslationY((minute / 3 % 3 - 1) * shift);
        clock.invalidate();
    }

    private void syncDisplay() {
        if (explicit) return;
        if (Build.VERSION.SDK_INT < 21) { setMode(false, false, false); return; }
        Display display = getDisplay();
        int state = display == null ? Display.STATE_ON : display.getState();
        boolean dozing = state == Display.STATE_DOZE || state == Display.STATE_DOZE_SUSPEND;
        setMode(dozing, dozing, dozing);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (Build.VERSION.SDK_INT >= 21) displays.register();
        syncDisplay();
        tick.run();
    }

    @Override protected void onDetachedFromWindow() {
        if (Build.VERSION.SDK_INT >= 21) displays.unregister();
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (tick != null) tick.run();
    }

    @Override protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (tick != null) tick.run();
    }

    @android.annotation.TargetApi(21)
    private final class DisplayObserver implements DisplayManager.DisplayListener {
        private final DisplayManager manager = (DisplayManager) getContext().getSystemService(Context.DISPLAY_SERVICE);
        void register() { manager.registerDisplayListener(this, new Handler(Looper.getMainLooper())); }
        void unregister() { manager.unregisterDisplayListener(this); }
        @Override public void onDisplayChanged(int id) {
            if (getDisplay() != null && getDisplay().getDisplayId() == id) syncDisplay();
        }
        @Override public void onDisplayAdded(int id) {}
        @Override public void onDisplayRemoved(int id) {}
    }
}
