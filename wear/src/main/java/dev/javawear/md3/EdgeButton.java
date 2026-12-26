// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose 1.8.0-beta01 EdgeButtonShape for android.graphics.Path.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Region;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

/** Full-width bottom action for a screen-sized FrameLayout, gravity BOTTOM. */
public class EdgeButton extends TextView {
    public enum Size {
        EXTRA_SMALL(46, 24, 1), SMALL(56, 32, 2), MEDIUM(70, 32, 2), LARGE(96, 36, 3);
        final int dp, icon, lines;
        Size(int dp, int icon, int lines) { this.dp = dp; this.icon = icon; this.lines = lines; }

        /** Optional sizing for screens wider than the standard 192dp reference. */
        public static Size adaptive(Context c) {
            int width = c.getResources().getConfiguration().screenWidthDp;
            return width >= 280 ? LARGE : width >= 225 ? MEDIUM : SMALL;
        }
    }

    private final Path mask = new Path();
    private final Region hit = new Region(), bounds = new Region();
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean insetFocus, tracking;
    private final Paint falloff = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Drawable icon;
    private int iconSizeDp;
    private final android.view.animation.Interpolator easing = Compat.curve(.25f, 0, .75f, 1);
    private final float density;
    private final int pad;
    private float textAlpha, containerAlpha;
    private float contentWidth;
    private int available = Integer.MAX_VALUE;
    private int targetHeight = -1;
    private ValueAnimator settle;
    private int hidden;
    private boolean reduced;
    // The label fades in between 30 and 38dp. Keep a barely visible action out of hit testing.
    private boolean actionable() { return textAlpha >= .5f; }
    private Size size = Size.SMALL;
    private int enabledBackground, enabledForeground;

    @Override public void setEnabled(boolean enabled) {
        if (enabled == isEnabled()) return;
        super.setEnabled(enabled);
        if (mask == null) return;
        if (!enabled) {
            enabledForeground = getCurrentTextColor();
            if (getBackground() instanceof android.graphics.drawable.ColorDrawable)
                enabledBackground = ((android.graphics.drawable.ColorDrawable) getBackground()).getColor();
            int surface = WearTheme.color(getContext(), R.color.wear_on_surface) & 0xffffff;
            if (getBackground() instanceof android.graphics.drawable.ColorDrawable)
                setBackgroundColor(surface | 0x1f000000);
            setTextColor(surface | 0x61000000);
        } else {
            if (getBackground() instanceof android.graphics.drawable.ColorDrawable)
                setBackgroundColor(enabledBackground);
            setTextColor(enabledForeground);
        }
    }

    public EdgeButton(Context c) { this(c, null); }
    public EdgeButton(Context c, AttributeSet attrs) {
        super(c, attrs);
        density = getResources().getDisplayMetrics().density;
        pad = Ui.dp(c, 3);
        setTextSize(15);
        setIncludeFontPadding(false);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(0xffeee59a);
        WearTheme.Font.LABEL.apply(this);
        if (android.os.Build.VERSION.SDK_INT >= 21) setLetterSpacing(.4f / 15);
        setPadding(0, Ui.dp(c, 6), 0, Ui.dp(c, 8));
        setTextColor(WearTheme.color(c, R.color.wear_on_primary));
        setGravity(Gravity.CENTER);
        setHorizontallyScrolling(false);
        setEllipsize(android.text.TextUtils.TruncateAt.END);
        setSize(Size.SMALL);
        setClickable(true);
        setFocusable(true);
        falloff.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        setBackgroundColor(WearTheme.color(c, R.color.wear_primary));
        new WearMotion(this, value -> {
            reduced = value;
            if (value && settle != null && settle.isStarted()) settle.end();
        });
        if (android.os.Build.VERSION.SDK_INT >= 23) setForeground(Compat.ripple(ColorStateList.valueOf(0x33000000), null, null));
    }

    public void setSize(Size size) {
        this.size = size;
        // TextView.setHeight resets the max-lines mode. Size the viewport in onMeasure.
        setMaxLines(size.lines);
        requestLayout();
    }

    public void setInsetFocusRing(boolean enabled) {
        insetFocus = enabled;
        if (android.os.Build.VERSION.SDK_INT >= 26) setDefaultFocusHighlightEnabled(!enabled);
        invalidate();
    }

    public void setFocusRingColor(int color) {
        ring.setColor(color);
        invalidate();
    }

    /** Show a single icon in place of the label. Zero restores the label. */
    public void setIcon(int resource) { setIcon(resource, 0); }

    public void setIcon(int resource, int dp) {
        icon = resource == 0 ? null : Compat.drawable(getContext(), resource).mutate();
        if (icon != null) Compat.tint(icon, getCurrentTextColor());
        iconSizeDp = dp;
        invalidate();
    }

    @Override public void setTextColor(int color) {
        super.setTextColor(color);
        if (icon != null) Compat.tint(icon, color);
    }

    public void setCheckIcon() {
        setCheckIcon(0);
    }

    public void setCheckIcon(int dp) {
        setIcon(R.drawable.wear_check, dp);
        setContentDescription(getContext().getString(android.R.string.ok));
    }

    int preferredHeight() { return Ui.dp(getContext(), size.dp) + 2 * pad; }

    private float widthFor(float w, float height, float ry) {
        float dy = w / 2f - pad - ry;
        float chord = (float) Math.sqrt(Math.max(0, w*w / 4f - dy*dy));
        return 2 * Math.max(0, chord - 20 * density - (height - ry));
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        if (w > 0 && Compat.round(getResources())) {
            // Wrap at the fully open width; never reflow text during a drag.
            float ry = (58 + (size.dp - 46) * 1.42f) * density / 2;
            int side = Math.max(0, Math.round((w - widthFor(w, size.dp * density, ry)) / 2));
            if (side != getPaddingLeft()) setPadding(side, getPaddingTop(), side, getPaddingBottom());
        }
        int height = resolveSize(preferredHeight(), heightSpec);
        super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }

    // Keep the measured size fixed so changing the visible height does not
    // remeasure the list or change its scroll range while the finger moves.
    void fitBottom(int availablePx) {
        fitBottom(availablePx, true);
    }

    void fitBottom(int availablePx, boolean scrolling) {
        int height = Math.max(0, Math.min(availablePx, getMeasuredHeight()));
        boolean running = settle != null && settle.isStarted();
        if (height == targetHeight && !(scrolling && running)) return;
        targetHeight = height;
        if (running) settle.cancel();
        if (scrolling || reduced || available == Integer.MAX_VALUE || !Compat.attached(this)
                || (!running && Math.abs(available - height) <= 16 * density)) {
            showHeight(height);
            return;
        }
        // ScreenScaffold snaps during scrolling, but settles large layout changes
        // with a critically damped spring (StiffnessMediumLow = 400).
        settle = ValueAnimator.ofInt(available, height);
        settle.setDuration(360);
        settle.setInterpolator(f -> {
            double t = 7.2 * f;
            return f >= 1 ? 1 : (float) (1 - (1 + t) * Math.exp(-t));
        });
        settle.addUpdateListener(a -> showHeight((int) a.getAnimatedValue()));
        settle.start();
    }

    private void showHeight(int height) {
        if (available == height) return;
        available = height;
        updateMask();
        invalidate();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getHeight() > 0) updateMask();
    }

    @Override protected void onDetachedFromWindow() {
        if (settle != null) settle.cancel();
        tracking = false;
        targetHeight = -1;
        available = Integer.MAX_VALUE;
        super.onDetachedFromWindow();
    }

    private float fade(float dp, float low, float high) {
        return easing.getInterpolation(Ui.clamp((dp - low) / (high - low)));
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && Compat.round(getResources())) {
            falloff.setShader(new RadialGradient(w/2f, h-pad-w/2f, w/2f,
                    new int[]{Color.WHITE, Color.TRANSPARENT}, new float[]{.875f, 1},
                    Shader.TileMode.CLAMP));
        }
        updateMask();
    }

    private void updateMask() {
        int w = getWidth(), h = Math.min(available, getHeight());
        hidden = getHeight() - h;
        float dp = (h - 2 * pad) / density;
        containerAlpha = fade(dp, 4, 30);
        textAlpha = fade(dp, 30, 38);
        if (tracking && !actionable()) {
            tracking = false;
            long now = android.os.SystemClock.uptimeMillis();
            MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0, 0, 0);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
        }
        if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(actionable() ? IMPORTANT_FOR_ACCESSIBILITY_AUTO
                : IMPORTANT_FOR_ACCESSIBILITY_NO);
        mask.reset();
        if (w <= 2 * pad || h <= 2 * pad || containerAlpha == 0) return;
        contentWidth = w - 2 * pad;
        if (Compat.round(getResources())) {
            float height = h - 2 * pad;
            float small = Ui.dp(getContext(), 46);
            float fade = Ui.clamp(1 - height / small);
            float ellipse = Ui.dp(getContext(), 58) + (height - small) * 1.42f;
            float ry = (ellipse + (height - ellipse) * fade) / 2;
            float radius = w / 2f - pad;
            float rx = Math.min(radius, (float) Math.sqrt(ry * radius));
            contentWidth = widthFor(w, height, ry);
            double angle = fade * Math.PI / 2;
            float sin = (float) Math.sin(angle), cos = (float) Math.cos(angle);
            float norm = (float) Math.hypot(rx * sin, ry * cos);
            float tx = rx * sin / norm, ty = -ry * cos / norm;
            float r = (height - ry + ry * sin) / (1 + tx);
            float right = w / 2f + rx * cos + ty * r;
            float sweep = 90 + (float) Math.toDegrees(Math.atan2(tx, -ty));
            mask.arcTo(Compat.rect(right-r, pad, right+r, pad+2*r), 270, sweep, true);
            mask.arcTo(Compat.rect(w/2f-rx, h-pad-2*ry, w/2f+rx, h-pad), fade*90, 180*(1-fade), false);
            mask.arcTo(Compat.rect(w-right-r, pad, w-right+r, pad+2*r), 270-sweep, sweep, false);
            mask.close();
        } else {
            mask.addRoundRect(Compat.rect(pad, pad, w-pad, h-pad), h/2f, h/2f, Path.Direction.CW);
        }
        mask.offset(0, hidden);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (!actionable() || !isEnabled()) return false;
            // Rasterize only on touch-down. Transparent corners belong to the list below.
            bounds.set(0, 0, getWidth(), getHeight());
            hit.setPath(mask, bounds);
            if (!hit.contains((int) event.getX(), (int) event.getY())) return false;
            tracking = true;
        } else if (!tracking) return false;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) tracking = false;
        boolean handled = super.dispatchTouchEvent(event);
        if (!handled && action == MotionEvent.ACTION_DOWN) tracking = false;
        return handled;
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Button");
        info.setClickable(isClickable() && actionable() && isEnabled());
    }

    @Override public void onInitializeAccessibilityEvent(AccessibilityEvent event) {
        super.onInitializeAccessibilityEvent(event);
        event.setClassName("android.widget.Button");
    }

    @Override public boolean performClick() {
        return isEnabled() && actionable() && super.performClick();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (textAlpha <= 0) return;
        int save = falloff.getShader() == null && textAlpha >= 1 ? canvas.save()
                : canvas.saveLayerAlpha(0, hidden, getWidth(), getHeight(), Math.round(255 * textAlpha), Canvas.ALL_SAVE_FLAG);
        int inner = canvas.save();
        float centerX = getWidth()/2f;
        float centerY = (getHeight() + hidden + getPaddingTop() - getPaddingBottom()) / 2f;
        if (icon != null) {
            int extent = Math.min(Math.round(contentWidth), Ui.dp(getContext(), iconSizeDp > 0 ? iconSizeDp : size.icon));
            int x = Math.round(centerX - extent/2f);
            int y = Math.round(Math.max(hidden + pad + getPaddingTop(), centerY - extent/2f));
            icon.setBounds(x, y, x + extent, y + extent);
            icon.draw(canvas);
        } else {
            float width = 0;
            for (int i = 0; getLayout() != null && i < getLayout().getLineCount(); i++) {
                width = Math.max(width, getLayout().getLineWidth(i));
            }
            float scale = width > contentWidth ? contentWidth / width : 1;
            float textHeight = getLayout() == null ? 0 : getLayout().getHeight();
            float baselineCenter = (getHeight() + getPaddingTop() - getPaddingBottom()) / 2f;
            float actualCenter = Math.max(centerY, hidden + pad + getPaddingTop() + textHeight * scale / 2);
            canvas.translate(0, actualCenter - baselineCenter);
            canvas.scale(scale, scale, centerX, baselineCenter);
            super.onDraw(canvas);
        }
        canvas.restoreToCount(inner);
        if (falloff.getShader() != null) canvas.drawRect(0, hidden, getWidth(), getHeight(), falloff);
        canvas.restoreToCount(save);
    }

    @Override public void draw(Canvas canvas) {
        if (containerAlpha <= 0) return;
        int save = canvas.save();
        if (containerAlpha > 0 && containerAlpha < 1)
            canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), Math.round(255 * containerAlpha), Canvas.ALL_SAVE_FLAG);
        canvas.clipPath(mask);
        super.draw(canvas);
        if (android.os.Build.VERSION.SDK_INT < 23 && isEnabled() && isPressed())
            canvas.drawColor(0x33000000);
        if (insetFocus && isFocused() && isEnabled() && actionable()) {
            // The clip keeps only the inner half of each stroke.
            int outer = ring.getColor();
            ring.setColor(WearTheme.color(getContext(), R.color.wear_background));
            ring.setStrokeWidth(8 * density);
            canvas.drawPath(mask, ring);
            ring.setColor(outer);
            ring.setStrokeWidth(4 * density);
            canvas.drawPath(mask, ring);
        }
        canvas.restoreToCount(save);
    }
}
