package dev.javawear.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Checkable;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A Wear action or selection row. Label and icon children share one touch target. */
public class WearButton extends LinearLayout implements Checkable {
    public enum Variant { FILLED, TONAL, OUTLINED, CHILD, CARD, SWITCH, CHECKBOX, RADIO, COMPACT }


    @SuppressWarnings("deprecation")
    @Override protected void dispatchDraw(Canvas canvas) {
        if (gesture == null || !gesture.isShowing()) {
            super.dispatchDraw(canvas);
            return;
        }
        int alpha = gesture.contentAlpha();
        if (alpha > 0) {
            int save = canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), alpha, Canvas.ALL_SAVE_FLAG);
            super.dispatchDraw(canvas);
            canvas.restoreToCount(save);
        }
        gesture.drawClick(canvas, title.getCurrentTextColor());
    }

    private WearGestureIndicator gesture;

    public WearGestureIndicator getGestureIndicator() {
        if (gesture == null) {
            gesture = new WearGestureIndicator(this);
            gesture.setReduceMotion(reduced);
        }
        return gesture;
    }

    private final TextView title, detail;
    private final ImageView icon;
    private final LinearLayout labels;
    private final Mark mark;
    private final GradientDrawable shape = new GradientDrawable();
    private Variant variant;
    private boolean checked, reduced, systemReduced;
    private WearMotion motionPreference;
    private boolean splitLabel, splitControl;
    private ValueAnimator containerMotion;
    private int containerColor;

    public WearButton(Context c) { this(c, null); }

    /** Apply the requested variant once, without first building the default shape and ripple. */
    public static WearButton create(Context context, Variant variant) {
        return new WearButton(context, null, variant);
    }

    public WearButton(Context c, AttributeSet attrs) { this(c, attrs, null); }

    private WearButton(Context c, AttributeSet attrs, Variant initial) {
        super(c, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setClickable(true);
        setFocusable(true);
        icon = new ImageView(c);
        int size = Ui.dp(c, 26);
        addView(icon, size, size);
        labels = new LinearLayout(c);
        labels.setOrientation(VERTICAL);
        title = Ui.text(c, 15, R.color.wear_on_surface);
        detail = Ui.text(c, 13, R.color.wear_on_surface_variant);
        detail.setPadding(0, Ui.dp(c, 1), 0, 0);
        labels.addView(title, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        labels.addView(detail, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        addView(labels, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        mark = new Mark(c);
        addView(mark, Ui.dp(c, 32), Ui.dp(c, 24));
        TypedArray a = c.obtainStyledAttributes(attrs, R.styleable.WearButton);
        checked = a.getBoolean(R.styleable.WearButton_android_checked, false);
        mark.progress = checked ? 1 : 0;
        int resource = a.getResourceId(R.styleable.WearButton_wearIcon, 0);
        if (resource != 0) icon.setImageResource(resource);
        else icon.setVisibility(GONE);
        title.setText(a.getText(R.styleable.WearButton_wearLabel));
        detail.setText(a.getText(R.styleable.WearButton_wearSecondaryLabel));
        Variant style = initial != null ? initial : Variant.values()[a.getInt(R.styleable.WearButton_wearVariant, 0)];
        a.recycle();
        setVariant(style);
    }

    public WearButton setLabel(CharSequence text) {
        boolean wasEmpty = TextUtils.isEmpty(title.getText());
        title.setText(text);
        // Rebinding a recycled row changes the text, rarely its alignment.
        if (wasEmpty != TextUtils.isEmpty(title.getText())) align();
        return this;
    }

    public WearButton setSecondaryLabel(CharSequence text) {
        boolean wasEmpty = TextUtils.isEmpty(detail.getText());
        if (text == null && wasEmpty) return this;
        detail.setText(text);
        if (wasEmpty != TextUtils.isEmpty(detail.getText())) align();
        return this;
    }

    public WearButton setIcon(int resource) {
        icon.setImageResource(resource);
        icon.setVisibility(resource == 0 ? GONE : VISIBLE);
        align();
        return this;
    }

    private void align() {
        boolean hasIcon = icon.getVisibility() == VISIBLE;
        boolean hasDetail = variant != Variant.COMPACT && !TextUtils.isEmpty(detail.getText());
        detail.setVisibility(hasDetail ? VISIBLE : GONE);
        if (variant == Variant.COMPACT) {
            int size = Ui.dp(getContext(), TextUtils.isEmpty(title.getText()) ? 24 : 20);
            icon.getLayoutParams().width = icon.getLayoutParams().height = size;
            setMinimumWidth(Ui.dp(getContext(), 52));
        }
        labels.setVisibility(TextUtils.isEmpty(title.getText()) && !hasDetail ? GONE : VISIBLE);
        int gravity = hasIcon || hasDetail || selectable() || splitLabel || variant == Variant.CARD
                ? Gravity.START : Gravity.CENTER_HORIZONTAL;
        // Center the measured label block as one item, including its fractional text advances.
        labels.setGravity(gravity);
        title.getLayoutParams().width = gravity == Gravity.START ? LayoutParams.MATCH_PARENT : LayoutParams.WRAP_CONTENT;
        title.setGravity(Gravity.START);
        detail.setGravity(gravity);
        if (android.os.Build.VERSION.SDK_INT >= 17) title.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        if (android.os.Build.VERSION.SDK_INT >= 17) detail.setTextAlignment(
                gravity == Gravity.START ? TEXT_ALIGNMENT_VIEW_START : TEXT_ALIGNMENT_CENTER);
        int gap = Ui.dp(getContext(), 6);
        Compat.padding(labels, hasIcon ? gap : 0, 0, selectable() ? gap : 0, 0);
    }

    public WearButton setVariant(Variant style) {
        if (variant != style) mark.snapToChecked();
        variant = style;
        if ((selectable() || splitLabel) && motionPreference == null) {
            motionPreference = new WearMotion(this, value -> {
                systemReduced = value;
                finishReducedMotion();
            });
        }
        boolean labelStyle = style != Variant.CARD;
        title.getPaint().setSubpixelText(labelStyle);
        detail.getPaint().setSubpixelText(labelStyle);
        title.getPaint().setHinting(labelStyle ? Paint.HINTING_OFF : Paint.HINTING_ON);
        detail.getPaint().setHinting(labelStyle ? Paint.HINTING_OFF : Paint.HINTING_ON);
        // Match the fractional advances of Compose labels using the bundled Flex subset.
        boolean flex = labelStyle && android.os.Build.VERSION.SDK_INT >= 26;
        title.setTextScaleX(flex && style != Variant.COMPACT ? 1.007f : 1);
        detail.setTextScaleX(flex ? 1.004f : 1);
        boolean card = style == Variant.CARD;
        boolean compact = style == Variant.COMPACT;
        shape.setCornerRadius(compact ? Ui.dp(getContext(), 18)
                : WearTheme.largeCorner(getContext()));
        int inset = Ui.dp(getContext(), 8);
        android.graphics.drawable.Drawable ripple = Compat.ripple(ColorStateList.valueOf(0x35ffffff), shape, null);
        setBackgroundDrawable(compact ? new android.graphics.drawable.InsetDrawable(ripple, 0, inset, 0, inset) : ripple);
        setMinimumWidth(0);
        title.setMaxLines(compact ? 1 : selectable() || splitLabel ? 3 : Integer.MAX_VALUE);
        title.setEllipsize(compact || selectable() || splitLabel ? TextUtils.TruncateAt.END : null);
        detail.setMaxLines(selectable() || splitLabel ? 2 : Integer.MAX_VALUE);
        detail.setEllipsize(selectable() || splitLabel ? TextUtils.TruncateAt.END : null);
        if (android.os.Build.VERSION.SDK_INT >= 21) title.setLetterSpacing(.4f / (compact ? 13 : card ? 16 : 15));
        (card ? WearTheme.Font.TITLE : WearTheme.Font.LABEL).apply(title);
        (card ? WearTheme.Font.BODY : WearTheme.Font.LABEL).apply(detail);
        int x = Ui.dp(getContext(), card || compact ? 12 : 14);
        int y = Ui.dp(getContext(), card || compact ? 12 : selectable() || splitLabel ? 8 : 6);
        // Avoid losing a pixel by rounding each inset independently.
        int end = splitLabel || compact ? Ui.dp(getContext(), compact ? 24 : 28) - x : x;
        Compat.padding(this, x, y, end, y);
        detail.setPadding(0, Ui.dp(getContext(), card || selectable() || splitLabel ? 2 : 1), 0, 0);
        int iconSize = Ui.dp(getContext(), selectable() || compact || card ? 24 : 26);
        icon.getLayoutParams().width = icon.getLayoutParams().height = iconSize;
        mark.getLayoutParams().width = Ui.dp(getContext(),
                style == Variant.CHECKBOX || (style == Variant.RADIO && splitControl) ? 24 : 32);
        updateSplitCorners();
        requestLayout();
        setMinimumHeight(compact ? Ui.dp(getContext(), 48) : getResources().getDimensionPixelSize(card
                ? R.dimen.wear_card_height : R.dimen.wear_button_height));
        title.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(card
                ? R.dimen.wear_title_medium : compact ? R.dimen.wear_label_small : R.dimen.wear_label_medium));
        detail.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(card
                ? R.dimen.wear_title_medium : R.dimen.wear_label_small));
        if (flex && (selectable() || splitLabel)) {
            // Preserve the fractional advance of a 15sp label on a whole-pixel raster.
            float size = title.getTextSize();
            title.setTextScaleX(size / Math.max(1, Math.round(size)));
        }
        updateLabelOffsets();
        mark.setVisibility(selectable() ? VISIBLE : GONE);
        align();
        colors(false);
        return this;
    }

    public void setReduceMotion(boolean enabled) {
        reduced = enabled;
        if (gesture != null) gesture.setReduceMotion(enabled);
        finishReducedMotion();
    }

    private void finishReducedMotion() {
        if (!reduced && !systemReduced) return;
        if (containerMotion != null && containerMotion.isStarted()) containerMotion.end();
        if (mark.motion != null && mark.motion.isStarted()) mark.motion.end();
    }

    private boolean selectable() {
        return variant == Variant.SWITCH || variant == Variant.CHECKBOX || variant == Variant.RADIO;
    }

    void configureSplit(boolean label, Variant style) {
        splitLabel = label;
        splitControl = !label;
        setVariant(label ? Variant.TONAL : style);
    }

    @Override public void onRtlPropertiesChanged(int direction) {
        if (android.os.Build.VERSION.SDK_INT >= 17) super.onRtlPropertiesChanged(direction);
        updateSplitCorners();
        updateLabelOffsets();
    }

    private void updateLabelOffsets() {
        if (title == null || android.os.Build.VERSION.SDK_INT < 26) return;
        // TextView includes half the tracking before the first glyph. At
        // the opposite edge the split label already accounts for end rounding.
        boolean selection = selectable() || splitLabel;
        boolean rtl = Compat.rtl(this);
        float shift = !selection ? 0 : !rtl ? -.5f : splitLabel ? 0 : .25f;
        title.setTranslationX(shift * title.getTextSize() * title.getLetterSpacing());
        detail.setTranslationX(selection && !rtl ? -detail.getTextSize() * detail.getLetterSpacing() / 2 : 0);
    }

    private void updateSplitCorners() {
        if (!splitLabel && !splitControl) return;
        boolean outsideLeft = splitLabel != (Compat.rtl(this));
        float outer = WearTheme.largeCorner(getContext());
        float inner = Ui.dp(getContext(), 4);
        float l = outsideLeft ? outer : inner, r = outsideLeft ? inner : outer;
        shape.setCornerRadii(new float[]{l,l,r,r,r,r,l,l});
    }

    private int alphaColor(int id, int alpha) { return (color(id) & 0xffffff) | (alpha << 24); }

    private static int overlay(int base, int tint, float amount) {
        return Color.rgb(Math.round(Color.red(base) * (1-amount) + Color.red(tint) * amount),
                Math.round(Color.green(base) * (1-amount) + Color.green(tint) * amount),
                Math.round(Color.blue(base) * (1-amount) + Color.blue(tint) * amount));
    }

    private int color(int id) { return WearTheme.color(getContext(), id); }

    private void colors(boolean animate) {
        boolean filled = variant == Variant.FILLED || variant == Variant.COMPACT;
        boolean active = (selectable() || splitLabel) && checked;
        boolean clear = variant == Variant.OUTLINED || variant == Variant.CHILD;
        int bg = color(filled ? R.color.wear_primary : active
                ? R.color.wear_primary_container : R.color.wear_surface_container);
        int fg = color(filled ? R.color.wear_on_primary : active ? R.color.wear_on_primary_container
                : R.color.wear_on_surface);
        int onSurface = color(R.color.wear_on_surface);
        int disabled = (onSurface & 0xffffff) | 0x1f000000;
        int target = clear ? Color.TRANSPARENT : isEnabled() ? bg : disabled;
        if (splitControl) target = !isEnabled() ? alphaColor(R.color.wear_on_surface, 41)
                : active ? overlay(bg, fg, .12f) : color(R.color.wear_surface_container_high);
        if (containerMotion != null) containerMotion.cancel();
        if (animate && !systemReduced && !reduced && isShown() && target != containerColor) {
            containerMotion = Compat.argb(containerColor, target);
            containerMotion.setDuration(420);
            containerMotion.setInterpolator(t -> effects(t, 260, .42f));
            containerMotion.addUpdateListener(a -> setContainerColor((int) a.getAnimatedValue()));
            containerMotion.start();
        } else setContainerColor(target);
        shape.setStroke(variant == Variant.OUTLINED ? Math.max(1, Ui.dp(getContext(), 1)) : 0,
                isEnabled() ? color(R.color.wear_outline) : (onSurface & 0xffffff) | 0x33000000);
        title.setTextColor(isEnabled() ? fg : onSurface);
        detail.setTextColor(!isEnabled() ? onSurface
                : filled || active ? fg : color(R.color.wear_on_surface_variant));
        icon.setColorFilter(!isEnabled() ? onSurface : filled ? fg : color(R.color.wear_primary));
        labels.setAlpha(isEnabled() ? 1 : .38f);
        detail.setAlpha(!isEnabled() ? 1 : filled ? .8f : active ? .9f : 1);
        icon.setAlpha(labels.getAlpha());
        mark.setEnabled(isEnabled());
        mark.invalidate();
    }

    private void setContainerColor(int value) {
        containerColor = value;
        shape.setColor(value);
    }

    // Critically damped MotionScheme slow/fast effects, with finite settle times.
    private static float effects(float fraction, int stiffness, float duration) {
        if (fraction >= 1) return 1;
        double t = fraction * duration * Math.sqrt(stiffness);
        return (float) (1 - (1 + t) * Math.exp(-t));
    }

    @Override protected void onDetachedFromWindow() {
        if (containerMotion != null && containerMotion.isStarted()) containerMotion.end();
        super.onDetachedFromWindow();
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (variant != null) colors(false);
    }

    @Override public boolean isChecked() { return checked; }
    @Override public void toggle() { setChecked(!checked); }

    @Override public void setChecked(boolean value) {
        if (checked == value) return;
        checked = value;
        colors(selectable() || splitLabel);
        if (selectable()) mark.move(value ? 1 : 0);
        if (isShown()) sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
    }

    @Override protected android.os.Parcelable onSaveInstanceState() {
        if (!selectable()) return super.onSaveInstanceState();
        android.os.Bundle saved = new android.os.Bundle();
        saved.putParcelable("parent", super.onSaveInstanceState());
        saved.putBoolean("checked", checked);
        return saved;
    }

    @SuppressWarnings("deprecation")
    @Override protected void onRestoreInstanceState(android.os.Parcelable state) {
        if (!(state instanceof android.os.Bundle)) {
            super.onRestoreInstanceState(state);
            return;
        }
        android.os.Bundle saved = (android.os.Bundle) state;
        super.onRestoreInstanceState(saved.getParcelable("parent"));
        checked = saved.getBoolean("checked");
        mark.snapToChecked();
        colors(false);
    }

    @Override public boolean performClick() {
        if (!isEnabled()) return false;
        if (selectable() && (variant != Variant.RADIO || !checked)) {
            setChecked(!checked);
            if (android.os.Build.VERSION.SDK_INT >= 34)
                performHapticFeedback(checked ? android.view.HapticFeedbackConstants.TOGGLE_ON
                        : android.view.HapticFeedbackConstants.TOGGLE_OFF);
            else performHapticFeedback(Compat.tick());
        }
        return super.performClick() || selectable();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(variant == Variant.SWITCH ? "android.widget.Switch"
                : variant == Variant.CHECKBOX ? "android.widget.CheckBox"
                : variant == Variant.RADIO ? "android.widget.RadioButton" : "android.widget.Button");
        info.setCheckable(selectable());
        info.setChecked(selectable() && checked);
    }

    private final class Mark extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final android.graphics.Path tick = new android.graphics.Path();
        float progress;
        ValueAnimator motion;
        Mark(Context c) { super(c); }

        void move(float target) {
            if (motion != null) motion.cancel();
            if (reduced || systemReduced || !isShown()) { progress = target; invalidate(); return; }
            motion = ValueAnimator.ofFloat(progress, target).setDuration(190);
            motion.setInterpolator(t -> effects(t, 1400, .19f));
            motion.addUpdateListener(a -> {
                progress = (float) a.getAnimatedValue();
                invalidate();
            });
            motion.start();
        }

        void snapToChecked() {
            if (motion != null) motion.cancel();
            progress = checked ? 1 : 0;
            invalidate();
        }

        @Override protected void onDetachedFromWindow() {
            snapToChecked();
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas canvas) {
            boolean rtl = Compat.rtl(this);
            float width = variant == Variant.CHECKBOX || (splitControl && variant == Variant.RADIO) ? 24 : 32;
            // A standalone switch starts at the top of the 24dp slot. The
            // split control centers the 22dp track in its own touch target.
            if (variant == Variant.SWITCH) {
                int track = Ui.dp(getContext(), 22);
                float top = splitControl ? Math.round((WearButton.this.getHeight() - track) / 2f) - getTop() : 0;
                canvas.translate(0, top + (track - getHeight()) / 2f);
            }
            canvas.scale(getWidth() / width, getHeight() / 24f);
            int primary = color(R.color.wear_primary);
            int muted = alphaColor(R.color.wear_on_surface, 31);
            int outline = color(R.color.wear_outline);
            int control = isEnabled() ? overlay(outline, primary, progress) : muted;
            int cutout = isEnabled() ? color(R.color.wear_primary_container)
                    : alphaColor(R.color.wear_background, 97);
            paint.setStrokeWidth(2);
            paint.setStrokeCap(Paint.Cap.BUTT);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(control);
            if (variant == Variant.RADIO) {
                float cx = rtl ? 12 : width - 12;
                canvas.drawCircle(cx, 12, 9, paint);
                paint.setStyle(Paint.Style.FILL);
                if (progress > 0) canvas.drawCircle(cx, 12, 5 * progress, paint);
                return;
            }
            float x = 12;
            if (variant == Variant.SWITCH) {
                if (isEnabled() || checked) {
                    paint.setStyle(Paint.Style.FILL);
                    int track = color(splitControl ? R.color.wear_surface_container_high : R.color.wear_surface_container);
                    paint.setColor(isEnabled() ? overlay(track, primary, progress) : muted);
                    canvas.drawRoundRect(Compat.rect(0, 1, 32, 23), 11, 11, paint);
                }
                if (progress < 1 && (isEnabled() || !checked)) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setColor(control);
                    canvas.drawRoundRect(Compat.rect(1, 2, 31, 22), 10, 10, paint);
                }
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(isEnabled() ? overlay(outline, cutout, progress) : checked ? cutout : muted);
                x = 11 + 10 * progress + 6 * progress * (1 - progress);
                if (rtl) x = 32 - x;
                canvas.drawCircle(x, 12, 6 + 3 * progress, paint);
                paint.setColor(isEnabled() ? primary : muted);
            } else {
                if (progress < 1) {
                    paint.setAlpha(Math.round(Color.alpha(control) * (1 - progress)));
                    canvas.drawRoundRect(Compat.rect(4, 4, 20, 20), 1, 1, paint);
                }
                if (progress > 0) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setAlpha(Math.round(Color.alpha(control) * progress));
                    canvas.drawRoundRect(Compat.rect(3, 3, 21, 21), 2, 2, paint);
                }
                paint.setColor(cutout);
            }
            if (progress <= 0) return;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.save();
            canvas.translate(x - 12, 0);
            // Wear material3 AnimateTick.kt uses different motion for the switch and box.
            tick.rewind();
            if (variant == Variant.SWITCH) {
                float remaining = 1 - progress;
                float scale = 1 - remaining * remaining * remaining;
                canvas.scale(scale, scale, 12, 12);
                paint.setAlpha(Math.round(paint.getAlpha() * progress));
                addTick(8.5f);
            } else if (checked) {
                canvas.rotate(15 * (1 - progress * progress * progress), 12, 12);
                addTick(progress * 8.5f);
            } else {
                float length = progress * 8.5f;
                float arm = Math.min(6, length);
                tick.moveTo(16.5f, 9);
                tick.lineTo(16.5f - arm, 9 + arm);
                if (length > 6) {
                    float base = length - 6;
                    tick.moveTo(10, 15.6f);
                    tick.lineTo(10 - base, 15.6f - base);
                }
            }
            canvas.drawPath(tick, paint);
            canvas.restore();
        }

        private void addTick(float length) {
            float base = Math.min(2.5f, length);
            tick.moveTo(7.4f, 13);
            tick.lineTo(7.4f + base, 13 + base);
            if (length > 2.5f) {
                float arm = length - 2.5f;
                tick.moveTo(10.5f, 15.1f);
                tick.lineTo(10.5f + arm, 15.1f - arm);
            }
        }
    }
}
