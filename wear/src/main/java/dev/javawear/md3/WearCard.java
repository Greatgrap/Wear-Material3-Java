// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Adapted from Wear Compose Material 3 Card.kt and CardTokens.kt.
package dev.javawear.md3;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A card with optional app header, time, body and subtitle. */
public final class WearCard extends LinearLayout {
    private final LinearLayout header, titleRow;
    private final TextView app, title, subtitle, time;
    private final WearExpandingLabel body;
    private final ImageView image;
    private final GradientDrawable shape = new GradientDrawable();

    public WearCard(Context context) { this(context, null); }
    public WearCard(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setGravity(Gravity.TOP | Gravity.START);
        setMinimumHeight(dp(64));
        shape.setCornerRadius(dp(26));
        setOutlined(false);
        setBackgroundDrawable(Compat.ripple(ColorStateList.valueOf(0x35ffffff), shape, null));
        // Older LayerDrawable implementations overwrite padding when attached.
        int padding = dp(12);
        setPadding(padding, padding, padding, padding);
        header = row(Gravity.CENTER_VERTICAL);
        image = new ImageView(context);
        image.setVisibility(GONE);
        header.addView(image, dp(18), dp(18));
        app = label(14, WearTheme.Font.TITLE, R.color.wear_on_surface);
        header.addView(app, new LayoutParams(0, -2, 1));
        time = label(14, WearTheme.Font.BODY, R.color.wear_on_surface_variant);
        time.setSingleLine(true);
        time.setEllipsize(TextUtils.TruncateAt.END);
        titleRow = row(Gravity.TOP);
        title = label(16, WearTheme.Font.TITLE, R.color.wear_on_surface);
        titleRow.addView(title, new LayoutParams(0, -2, 1));
        body = new WearExpandingLabel(context);
        body.setReduceMotion(true);
        body.setTextSize(16);
        body.setTextColor(WearTheme.color(context, R.color.wear_on_surface_variant));
        if (Build.VERSION.SDK_INT >= 21) body.setLetterSpacing(.4f / 16);
        styleLabel(body, WearTheme.Font.BODY);
        subtitle = label(15, WearTheme.Font.LABEL, R.color.wear_tertiary);
        addView(body, -1, -2);
        addView(subtitle, -1, -2);
        arrange();
    }

    private int dp(int value) { return Ui.dp(getContext(), value); }

    private LinearLayout row(int gravity) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.START | gravity);
        row.setBaselineAligned(false);
        addView(row, -1, -2);
        return row;
    }

    private TextView label(int size, WearTheme.Font font, int color) {
        return styleLabel(Ui.text(getContext(), size, color), font);
    }

    private TextView styleLabel(TextView view, WearTheme.Font font) {
        font.apply(view);
        view.setGravity(Gravity.START);
        if (Build.VERSION.SDK_INT >= 17) view.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        view.getPaint().setSubpixelText(true);
        view.getPaint().setHinting(Paint.HINTING_OFF);
        return view;
    }

    public WearCard setTitle(CharSequence value) { title.setText(value); return this; }
    public WearCard setBody(CharSequence value) { body.setText(value); return arrange(); }
    public WearCard setBodyAnimationEnabled(boolean enabled) {
        body.setReduceMotion(!enabled);
        return this;
    }
    public WearCard setSubtitle(CharSequence value) { subtitle.setText(value); return arrange(); }
    public WearCard setTime(CharSequence value) { time.setText(value); return arrange(); }
    public WearCard setAppName(CharSequence value) { app.setText(value); return arrange(); }

    public WearCard setAppIcon(int resource) { return setAppIcon(resource, 18); }
    public WearCard setAppIcon(int resource, int sizeDp) {
        if (sizeDp <= 0) throw new IllegalArgumentException("Positive icon size required");
        image.setImageResource(resource);
        image.getLayoutParams().width = image.getLayoutParams().height = dp(sizeDp);
        image.setVisibility(resource == 0 ? GONE : VISIBLE);
        return arrange();
    }

    public WearCard setOutlined(boolean outlined) {
        shape.setColor(outlined ? 0 : WearTheme.color(getContext(), R.color.wear_surface_container));
        shape.setStroke(outlined ? dp(1) : 0, WearTheme.color(getContext(), R.color.wear_outline));
        return this;
    }

    private WearCard arrange() {
        boolean hasApp = image.getVisibility() == VISIBLE || !TextUtils.isEmpty(app.getText());
        boolean hasBody = !TextUtils.isEmpty(body.getText());
        boolean hasTime = !TextUtils.isEmpty(time.getText());
        boolean stacked = !hasApp && !hasBody;
        LinearLayout parent = hasApp ? header : stacked ? this : titleRow;
        if (time.getParent() != parent) {
            if (time.getParent() != null) ((LinearLayout) time.getParent()).removeView(time);
            parent.addView(time, stacked ? 1 : -1, new LayoutParams(stacked ? -1 : -2, -2));
        }
        header.setVisibility(hasApp ? VISIBLE : GONE);
        header.setPadding(0, 0, 0, dp(6));
        Compat.padding(app, image.getVisibility() == VISIBLE ? dp(4) : 0, 0, 0, 0);
        time.setVisibility(hasTime ? VISIBLE : GONE);
        Compat.padding(time, stacked ? 0 : dp(hasApp ? 6 : 4), 0, 0, stacked ? dp(4) : 0);
        body.setVisibility(hasBody ? VISIBLE : GONE);
        body.setPadding(0, dp(2), 0, 0);
        subtitle.setVisibility(TextUtils.isEmpty(subtitle.getText()) ? GONE : VISIBLE);
        subtitle.setPadding(0, dp(!hasTime && !hasBody ? 2 : 6), 0, 0);
        requestLayout();
        return this;
    }

    @Override public boolean performClick() { return isEnabled() && super.performClick(); }
}
