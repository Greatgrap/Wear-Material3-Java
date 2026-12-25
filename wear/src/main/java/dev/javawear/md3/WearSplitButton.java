// Copyright 2024 The Android Open Source Project, Apache-2.0.
// SplitSwitchButton, SplitCheckboxButton and SplitRadioButton adapted for Views.
package dev.javawear.md3;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.View;
import android.widget.Checkable;
import android.widget.LinearLayout;

/** Two independent touch and accessibility targets. Only the end section changes the value. */
public final class WearSplitButton extends LinearLayout implements Checkable {
    public interface OnCheckedChangeListener {
        void onCheckedChanged(WearSplitButton button, boolean checked);
    }

    private final WearButton label, control;
    private WearButton.Variant variant;
    private OnCheckedChangeListener listener;
    private boolean notifying;
    private CharSequence title, description;

    public WearSplitButton(Context c) { this(c, null); }

    public WearSplitButton(Context c, AttributeSet attrs) {
        super(c, attrs);
        setOrientation(HORIZONTAL);
        setBaselineAligned(false);
        if (android.os.Build.VERSION.SDK_INT >= 16) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        label = new WearButton(c);
        setOnLabelClickListener(null);
        label.configureSplit(true, WearButton.Variant.TONAL);
        control = new WearButton(c);
        addView(label, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
        LayoutParams end = new LayoutParams(0, LayoutParams.MATCH_PARENT);
        if (android.os.Build.VERSION.SDK_INT >= 17) end.setMarginStart(Ui.dp(c, 2));
        else end.leftMargin = Ui.dp(c, 2);
        addView(control, end);
        control.setOnClickListener(v -> syncChecked(control.isChecked()));
        TypedArray a = c.obtainStyledAttributes(attrs, R.styleable.WearSplitButton);
        try {
            int type = a.getInt(R.styleable.WearSplitButton_wearSplitControl, 0);
            setVariant(type == 1 ? WearButton.Variant.CHECKBOX :
                    type == 2 ? WearButton.Variant.RADIO : WearButton.Variant.SWITCH);
            setLabel(a.getText(R.styleable.WearSplitButton_wearLabel));
            setSecondaryLabel(a.getText(R.styleable.WearSplitButton_wearSecondaryLabel));
            setControlDescription(a.getText(R.styleable.WearSplitButton_wearControlDescription));
            setChecked(a.getBoolean(R.styleable.WearSplitButton_android_checked, false));
        } finally { a.recycle(); }
        setEnabled(isEnabled());
    }

    public WearSplitButton setVariant(WearButton.Variant type) {
        if (type != WearButton.Variant.SWITCH && type != WearButton.Variant.CHECKBOX &&
                type != WearButton.Variant.RADIO) throw new IllegalArgumentException("Expected a selection control");
        variant = type;
        control.configureSplit(false, type);
        control.getLayoutParams().width = Ui.dp(getContext(), type == WearButton.Variant.SWITCH ? 60 : 52);
        requestLayout();
        return this;
    }

    public WearSplitButton setLabel(CharSequence text) {
        title = text;
        label.setLabel(text);
        if (description == null) control.setContentDescription(text);
        return this;
    }

    public WearSplitButton setSecondaryLabel(CharSequence text) {
        label.setSecondaryLabel(text);
        return this;
    }

    public void setReduceMotion(boolean enabled) {
        label.setReduceMotion(enabled);
        control.setReduceMotion(enabled);
    }

    public void setControlDescription(CharSequence text) {
        description = text;
        control.setContentDescription(text == null ? title : text);
    }

    public void setOnLabelClickListener(View.OnClickListener callback) {
        label.setOnClickListener(callback == null ? null : v -> callback.onClick(this));
        label.setClickable(callback != null);
        label.setFocusable(callback != null);
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener callback) { listener = callback; }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (label != null) label.setEnabled(enabled);
        if (control != null) control.setEnabled(enabled);
    }

    @Override public boolean isChecked() { return control.isChecked(); }

    @Override public void toggle() {
        setChecked(variant == WearButton.Variant.RADIO || !isChecked());
    }

    @Override public void setChecked(boolean checked) {
        control.setChecked(checked);
        syncChecked(checked);
    }

    private void syncChecked(boolean checked) {
        if (checked == label.isChecked()) return;
        label.setChecked(checked);
        if (listener == null || notifying) return;
        notifying = true;
        try { listener.onCheckedChanged(this, checked); }
        finally { notifying = false; }
    }

    @Override protected Parcelable onSaveInstanceState() {
        Bundle state = new Bundle();
        state.putParcelable("parent", super.onSaveInstanceState());
        state.putBoolean("checked", isChecked());
        return state;
    }

    @SuppressWarnings("deprecation")
    @Override protected void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof Bundle)) { super.onRestoreInstanceState(state); return; }
        Bundle saved = (Bundle) state;
        super.onRestoreInstanceState(saved.getParcelable("parent"));
        boolean checked = saved.getBoolean("checked");
        control.setChecked(checked);
        label.setChecked(checked);
    }
}
