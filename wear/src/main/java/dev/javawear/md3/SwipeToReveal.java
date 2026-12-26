// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Anchor widths, action slots and fade thresholds adapted from SwipeToReveal.kt.
package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;

/** A short, resisted left drag exposes a tappable action. Full swipe is opt-in. */
public class SwipeToReveal extends HorizontalGestureLayout {
    private View content;
    private final TextView action, secondary, undo;
    private final int preferredWidth, gap, stretchLimit;
    private float anchor;
    private float offset, origin;
    private boolean open, fullSwipe;
    private ValueAnimator animation;
    private OnClickListener listener, secondaryListener, undoPrimary, undoSecondary, pendingUndo;
    private CharSequence primaryUndoText, secondaryUndoText;
    private boolean crossed, reduceMotion, systemReduced;

    /** Suppress spring and undo transitions without changing drag thresholds. */
    public void setReduceMotion(boolean enabled) {
        reduceMotion = enabled;
        if (enabled || systemReduced) {
            if (animation != null && animation.isStarted()) animation.end();
            undo.animate().cancel();
            undo.setAlpha(1);
        }
    }

    public SwipeToReveal(Context c, View row, CharSequence label, OnClickListener onAction) {
        this(c, null);
        content = row;
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        setAction(label, onAction);
    }

    /** XML: place a single row inside the layout, then call setAction(). */
    public SwipeToReveal(Context c, AttributeSet attrs) {
        super(c, attrs);
        preferredWidth = Ui.dp(c, 64);
        anchor = preferredWidth;
        gap = Ui.dp(c, 4);
        stretchLimit = Ui.dp(c, 10);
        action = slot(c, R.color.wear_error, R.color.wear_on_error);
        secondary = slot(c, R.color.wear_surface_container, R.color.wear_on_surface);
        undo = slot(c, R.color.wear_surface_container, R.color.wear_on_surface);
        action.setOnClickListener(v -> performAction(false));
        secondary.setOnClickListener(v -> performAction(true));
        undo.setOnClickListener(v -> undoLastAction());
        new WearMotion(this, reduced -> {
            systemReduced = reduced;
            setReduceMotion(reduceMotion);
        });
        if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    private TextView slot(Context c, int container, int foreground) {
        TextView button = Ui.text(c, 14, foreground);
        button.setGravity(Gravity.CENTER);
        button.setMaxLines(1);
        button.setEllipsize(android.text.TextUtils.TruncateAt.END);
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setColor(WearTheme.color(c, container));
        shape.setCornerRadius(Ui.dp(c, 26));
        button.setBackgroundDrawable(Compat.ripple(
                android.content.res.ColorStateList.valueOf(0x33ffffff), shape, null));
        button.setVisibility(INVISIBLE);
        if (android.os.Build.VERSION.SDK_INT >= 16) button.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(button, new LayoutParams(preferredWidth - gap, LayoutParams.MATCH_PARENT, Gravity.RIGHT));
        return button;
    }

    @Override protected void onFinishInflate() {
        super.onFinishInflate();
        if (getChildCount() != 4) throw new IllegalStateException("SwipeToReveal requires one child");
        content = getChildAt(3);
    }

    public void setAction(CharSequence label, OnClickListener onAction) {
        action.setText(label);
        listener = onAction;
    }

    public void setSecondaryAction(CharSequence label, OnClickListener callback) {
        secondary.setText(label);
        secondaryListener = callback;
        if (getWidth() > 0) updateAnchor(getWidth());
    }

    public void setUndoAction(CharSequence text, OnClickListener callback) {
        primaryUndoText = text;
        undoPrimary = callback;
    }

    public void setSecondaryUndoAction(CharSequence text, OnClickListener callback) {
        secondaryUndoText = text;
        undoSecondary = callback;
    }

    public boolean canUndo() { return pendingUndo != null; }

    public boolean undoLastAction() {
        if (!canUndo() || !isEnabled()) return false;
        OnClickListener callback = pendingUndo;
        close();
        callback.onClick(this);
        return true;
    }

    public void setFullSwipeEnabled(boolean enabled) {
        if (fullSwipe != enabled) {
            fullSwipe = enabled;
            settle(open, 0);
        }
    }
    public boolean isOpen() { return open; }
    public void close() {
        if (canUndo()) {
            pendingUndo = null;
            undo.animate().cancel();
            undo.setVisibility(INVISIBLE);
            content.setVisibility(VISIBLE);
        }
        settle(false, 0);
    }

    private boolean performAction(boolean second) {
        OnClickListener callback = second ? secondaryListener : listener;
        if (!isEnabled() || canUndo() || callback == null) return false;
        pendingUndo = second ? undoSecondary : undoPrimary;
        if (canUndo()) {
            if (animation != null) animation.cancel();
            open = false;
            display(0);
            content.setVisibility(INVISIBLE);
            undo.setText(second ? secondaryUndoText : primaryUndoText);
            undo.setVisibility(VISIBLE);
            boolean animate = isShown() && !reduceMotion && !systemReduced;
            undo.setAlpha(animate ? 0 : 1);
            if (animate) undo.animate().alpha(1).setStartDelay(100).setDuration(200).start();
            sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
        } else close();
        callback.onClick(this);
        return true;
    }

    private void display(float pixels) {
        offset = Math.max(0, Math.min(fullSwipe ? getWidth() : anchor + stretchLimit, pixels));
        if (Compat.laidOut(this)) layoutRow();
        float screen = getResources().getDisplayMetrics().widthPixels;
        float alpha = Ui.clamp((offset / screen - .06f) / .06f);
        showSlot(action, alpha, listener != null);
        showSlot(secondary, alpha * (1 - collapse()), secondaryListener != null);
    }

    private void showSlot(TextView slot, float alpha, boolean available) {
        slot.setVisibility(available && alpha > 0 ? VISIBLE : INVISIBLE);
        slot.setAlpha(alpha);
        slot.setClickable(isEnabled() && open && available && alpha > 0);
    }

    private float threshold() {
        int screen = getResources().getDisplayMetrics().widthPixels;
        return Math.min(getWidth(), .75f * screen - (screen - getWidth()) * .5f);
    }

    private float collapse() {
        return fullSwipe ? Ui.clamp((offset - anchor) / Math.max(1, threshold() - anchor)) : 0;
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateAnchor(w);
    }

    private void updateAnchor(int w) {
        int screen = getResources().getDisplayMetrics().widthPixels;
        int width = secondaryListener == null ? preferredWidth : Ui.dp(getContext(), 130);
        anchor = Math.max(gap + 1, Math.min(w * .9f, width * Math.min(1f, w / (float) screen)));
        if (animation != null) animation.cancel();
        display(open ? anchor : 0);
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        layoutRow();
    }

    // Keep labels in view when revealing the action. Only the row is remeasured;
    // a drag never requests layout of the scrolling list.
    private void layoutRow() {
        int space = Math.round(offset);
        int extra = secondaryListener == null ? 0 : Math.round((space / 2f) * (1 - collapse()));
        place(action, getWidth() - space + gap + extra, space - gap - extra);
        if (secondaryListener != null) place(secondary, getWidth() - space + gap, extra - gap);
        int inset = Math.round(getWidth() * .0625f);
        place(undo, inset, getWidth() - 2 * inset);
        boolean slide = secondaryListener != null;
        int width = slide ? getWidth() : Math.max(1, getWidth() - Math.round(fullSwipe ? Math.min(anchor, offset) : offset));
        if (content.getMeasuredWidth() != width) {
            content.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(getHeight(), MeasureSpec.EXACTLY));
        }
        content.layout(0, 0, width, getHeight());
        content.setTranslationX(slide ? -offset : fullSwipe ? Math.min(0, anchor - offset) : 0);
    }

    private void place(View button, int x, int width) {
        width = Math.max(1, width);
        if (button.getMeasuredWidth() != width || button.getMeasuredHeight() != getHeight())
            button.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(getHeight(), MeasureSpec.EXACTLY));
        button.layout(x, 0, x + width, getHeight());
    }

    private void settle(boolean reveal, float velocity) {
        open = reveal;
        if (animation != null) animation.cancel();
        float target = reveal ? anchor : 0;
        if (target == offset || !isShown() || reduceMotion || systemReduced) {
            display(target);
            return;
        }
        // Damped spring with the release velocity carried into the first frame.
        float displacement = offset - target;
        float speed = Math.max(-anchor * 7, Math.min(anchor * 7, velocity));
        animation = ValueAnimator.ofFloat(0, 1);
        animation.setDuration(360);
        animation.setInterpolator(new LinearInterpolator());
        animation.addUpdateListener(a -> {
            float f = a.getAnimatedFraction();
            double t = f * .36;
            double residual = Math.exp(-17 * t) * (displacement * Math.cos(21 * t)
                    + (speed + 17 * displacement) / 21 * Math.sin(21 * t));
            display(f >= 1 ? target : target + (float) residual);
        });
        animation.start();
    }

    @Override public boolean canScrollHorizontally(int direction) {
        return isEnabled() && !canUndo() && listener != null && (direction > 0 || offset > 0);
    }

    @Override void beginDrag() {
        if (animation != null) animation.cancel();
        // Invert the overscroll resistance so interrupting a spring keeps the row in place.
        origin = offset;
        if (!fullSwipe && offset > anchor) {
            float extra = offset - anchor;
            origin = anchor + stretchLimit * extra / Math.max(1f, stretchLimit - extra);
        }
        crossed = false;
        if (getParent() instanceof ViewGroup) {
            ViewGroup siblings = (ViewGroup) getParent();
            for (int i = 0; i < siblings.getChildCount(); i++) {
                View v = siblings.getChildAt(i);
                if (v != this && v instanceof SwipeToReveal &&
                        (((SwipeToReveal) v).isOpen() || ((SwipeToReveal) v).canUndo())) {
                    ((SwipeToReveal) v).close();
                }
            }
        }
    }

    @Override void drag(float dx) {
        float raw = origin - dx;
        if (!fullSwipe && raw > anchor) {
            float excess = raw - anchor;
            raw = anchor + stretchLimit * excess / (stretchLimit + excess);
        }
        display(raw);
        if (fullSwipe && !crossed && offset >= threshold()) {
            crossed = true;
            performHapticFeedback(Compat.tick());
        }
    }

    @Override void release(float speed, boolean cancel) {
        if (!isEnabled() || listener == null || canUndo()) settle(false, 0);
        else if (cancel) settle(open, 0);
        else if (fullSwipe && offset >= threshold()) performAction(false);
        else {
            int fling = Ui.dp(getContext(), 200);
            settle(Math.abs(speed) >= fling ? speed < 0 : offset > anchor / 2f, -speed);
        }
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (!isEnabled()) return;
        if (android.os.Build.VERSION.SDK_INT < 21) return;
        if (canUndo()) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                R.id.wear_reveal_undo, undo.getText()));
        else {
            if (listener != null) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.wear_reveal_action, action.getText()));
            if (secondaryListener != null) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                    R.id.wear_reveal_secondary, secondary.getText()));
        }
    }

    @Override public boolean performAccessibilityAction(int id, Bundle args) {
        if (id == R.id.wear_reveal_action) return performAction(false);
        if (id == R.id.wear_reveal_secondary) return performAction(true);
        if (id == R.id.wear_reveal_undo) return undoLastAction();
        return android.os.Build.VERSION.SDK_INT >= 16 && super.performAccessibilityAction(id, args);
    }

    @Override protected void onDetachedFromWindow() {
        if (animation != null) animation.cancel();
        undo.animate().cancel();
        undo.setVisibility(INVISIBLE);
        pendingUndo = null;
        content.setVisibility(VISIBLE);
        open = false;
        display(0);
        super.onDetachedFromWindow();
    }
}
