// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Wear Compose 1.8.0-beta01 AlertDialog fixed-layout dimensions, adapted for Views.
package dev.javawear.md3;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Full-screen prompt. Only confirmation runs the supplied action. */
public final class WearAlertDialog extends WearDialog {
    public WearAlertDialog(Context c, CharSequence title, CharSequence message, Runnable onConfirm) {
        this(c, title, message, null, onConfirm);
    }

    /** Supply an edge label for a single bottom action instead of the cancel/confirm pair. */
    public WearAlertDialog(Context c, CharSequence title, CharSequence message,
                           CharSequence edgeLabel, Runnable onConfirm) {
        this(c, new Content(c, title, message, edgeLabel), onConfirm);
    }

    private WearAlertDialog(Context c, Content page, Runnable onConfirm) {
        super(c, page);
        if (page.dismiss != null) page.dismiss.setOnClickListener(v -> cancel());
        page.confirm.setOnClickListener(v -> {
            if (!isShowing()) return;
            dismiss();
            if (onConfirm != null) onConfirm.run();
        });
    }

    @android.annotation.SuppressLint("ViewConstructor")
    public static final class Content extends LinearLayout {
        final View confirm, dismiss;
        private final LinearLayout actions;
        private final View spacer;
        private final TextView title, body;
        final ScrollView scroll;
        private final RotaryInput rotary = new RotaryInput(this);
        private float remainder;
        private final ScrollIndicator indicator = new ScrollIndicator(this);

        public View getConfirmButton() { return confirm; }
        /** Null when using the single edge action. */
        public View getDismissButton() { return dismiss; }
        public ScrollView getScrollView() { return scroll; }

        public Content(Context c, CharSequence heading, CharSequence message, CharSequence edgeLabel) {
            super(c);
            setOrientation(VERTICAL);
            setBackgroundColor(WearTheme.color(c, R.color.wear_background));
            scroll = new ScrollView(c) {
                @Override protected void onScrollChanged(int x, int y, int oldX, int oldY) {
                    super.onScrollChanged(x, y, oldX, oldY);
                    if (y != oldY) indicator.show();
                }
            };
            scroll.setVerticalScrollBarEnabled(false);
            scroll.setFillViewport(true);
            scroll.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
            scroll.setVerticalFadingEdgeEnabled(true);
            scroll.setFadingEdgeLength(Ui.dp(c, 16));
            LinearLayout copy = new LinearLayout(c);
            copy.setOrientation(VERTICAL);
            copy.setGravity(Gravity.CENTER);
            title = Ui.text(c, 16, R.color.wear_on_background);
            WearTheme.Font.TITLE.apply(title);
            title.setText(heading);
            if (android.os.Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
            title.setMaxLines(3);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setGravity(Gravity.CENTER);
            copy.addView(title, -1, -2);
            body = Ui.text(c, 14, R.color.wear_on_background);
            WearTheme.Font.BODY.apply(body);
            body.setGravity(Gravity.CENTER);
            body.setText(message);
            body.setVisibility(TextUtils.isEmpty(message) ? GONE : VISIBLE);
            copy.addView(body, -1, -2);
            scroll.addView(copy, new FrameLayout.LayoutParams(-1, -2));
            if (edgeLabel == null) {
                addView(scroll, new LayoutParams(-1, 0, 1));
                actions = new LinearLayout(c);
                actions.setGravity(Gravity.CENTER);
                actions.setClipChildren(false);
                actions.setClipToPadding(false);
                dismiss = new Action(c, false);
                confirm = new Action(c, true);
                // AlertDialogDefaults.DismissButton aligns its 60dp button
                // to the bottom end of a 61dp box, including in RTL layouts.
                FrameLayout cancelBox = new FrameLayout(c);
                cancelBox.addView(dismiss, new FrameLayout.LayoutParams(Ui.dp(c, 60),
                        Ui.dp(c, 60), Gravity.BOTTOM | Gravity.END));
                actions.addView(cancelBox, Ui.dp(c, 61), Ui.dp(c, 61));
                spacer = new android.widget.Space(c);
                actions.addView(spacer, 0, 1);
                actions.addView(confirm, Ui.dp(c, 63), Ui.dp(c, 54));
                addView(actions, -1, -2);
            } else {
                actions = null;
                spacer = null;
                dismiss = null;
                EdgeButton edge = new EdgeButton(c);
                edge.setText(edgeLabel);
                confirm = edge;
                // The bottom inset scrolls with the text, leaving the edge action
                // only as much space as is actually visible after the final line.
                int gap = Ui.dp(c, TextUtils.isEmpty(message) ? 13 : 1);
                copy.setPadding(0, 0, 0, edge.preferredHeight() + gap);
                FrameLayout viewport = new FrameLayout(c) {
                    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
                        super.onLayout(changed, l, t, r, b);
                        fit();
                    }

                    private void fit() {
                        int remaining = copy.getBottom() - scroll.getScrollY() - scroll.getHeight();
                        edge.fitBottom(edge.preferredHeight() - remaining);
                    }

                    private final android.view.ViewTreeObserver.OnScrollChangedListener update = this::fit;

                    @Override protected void onDetachedFromWindow() {
                        scroll.getViewTreeObserver().removeOnScrollChangedListener(update);
                        super.onDetachedFromWindow();
                    }

                    @Override protected void onAttachedToWindow() {
                        super.onAttachedToWindow();
                        scroll.getViewTreeObserver().addOnScrollChangedListener(update);
                    }
                };
                viewport.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
                viewport.addView(edge, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
                addView(viewport, -1, -1);
            }
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            if (changed && scroll.canScrollVertically(1)) indicator.show();
        }

        @Override protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            int content = scroll.getChildAt(0).getHeight();
            int range = content - scroll.getHeight();
            if (range > 0 && indicator.visible()) indicator.draw(c, scroll.getScrollY() / (float) range,
                    scroll.getHeight() / (float) content);
        }

        @Override protected void onDetachedFromWindow() {
            indicator.reset();
            remainder = 0;
            super.onDetachedFromWindow();
        }

        @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event) {
            if (!RotaryInput.matches(event)) return super.dispatchGenericMotionEvent(event);
            float delta = rotary.pixels(event);
            if (delta * remainder < 0) remainder = 0;
            float pixels = remainder + delta;
            int step = Math.round(pixels);
            remainder = pixels - step;
            if (step != 0) {
                int before = scroll.getScrollY();
                scroll.scrollBy(0, step);
                if (before == scroll.getScrollY()) {
                    remainder = 0;
                    rotary.feedback(true);
                }
            }
            return true;
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            float density = getResources().getDisplayMetrics().density;
            int vertical = Ui.dp(getContext(), (float) Math.ceil(width * .10 / density));
            int heading = Math.round(width * .172f);
            int text = Math.round(width * .094f);
            setPadding(0, vertical, 0, actions == null ? 0 : vertical);
            title.setPadding(heading, 0, heading, 0);
            body.setPadding(text, Ui.dp(getContext(), 8), text, 0);
            if (actions != null) {
                actions.setPadding(Ui.dp(getContext(), 6), Ui.dp(getContext(), 16), Ui.dp(getContext(), 2), 0);
                spacer.getLayoutParams().width = Ui.dp(getContext(), (float) Math.ceil(width * .03 / density));
            }
            super.onMeasure(widthSpec, heightSpec);
        }
    }

    private static final class Action extends View {
        private final Drawable icon;
        private final boolean positive;

        Action(Context c, boolean positive) {
            super(c);
            this.positive = positive;
            setClickable(true);
            setFocusable(true);
            setContentDescription(c.getString(positive ? android.R.string.ok : android.R.string.cancel));
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(WearTheme.color(c, positive ? R.color.wear_primary : R.color.wear_surface_container));
            shape.setCornerRadius(Ui.dp(c, positive ? 27 : 18));
            setBackgroundDrawable(Compat.ripple(ColorStateList.valueOf(0x40ffffff), shape, null));
            if (positive) setRotation(-45);
            icon = Compat.drawable(c, positive ? R.drawable.wear_check : R.drawable.wear_close).mutate();
            Compat.tint(icon, WearTheme.color(c, positive ? R.color.wear_on_primary : R.color.wear_primary));
            int size = Ui.dp(c, 28);
            icon.setBounds(0, 0, size, size);
        }

        @Override public CharSequence getAccessibilityClassName() { return "android.widget.Button"; }

        @Override protected void onDraw(Canvas canvas) {
            canvas.translate(getWidth() / 2f, getHeight() / 2f);
            if (positive) canvas.rotate(45);
            float half = icon.getBounds().width() * .5f;
            canvas.translate(-half, -half);
            icon.draw(canvas);
        }
    }
}
