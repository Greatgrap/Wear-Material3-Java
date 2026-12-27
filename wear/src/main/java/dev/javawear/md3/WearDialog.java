// Copyright 2024 The Android Open Source Project, Apache-2.0.
// Full-screen View adaptation of Wear Material 3 Dialog.
package dev.javawear.md3;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;

/** A modal window using the same circular dismissal gesture as the page stack. */
public class WearDialog extends Dialog {
    private final WearNavigator host;
    private final ValueAnimator entrance = ValueAnimator.ofFloat(0, 1);
    private boolean reduceMotion;
    private boolean cancelable = true;
    private final android.view.ViewTreeObserver.OnPreDrawListener firstFrame = this::startEntrance;

    private boolean startEntrance() {
        host.getViewTreeObserver().removeOnPreDrawListener(firstFrame);
        if (reduceMotion || WearMotion.reduced(host.getContext())) applyEntrance(1);
        else entrance.start();
        return true;
    }

    public WearDialog(Context c, View content) {
        super(c, R.style.WearDialogTheme);
        host = new WearNavigator(c);
        host.setBackgroundColor(Color.TRANSPARENT);
        host.setOnRootDismiss(this::cancel);
        host.push(content);
        entrance.setDuration(280);
        entrance.setInterpolator(new LinearInterpolator());
        entrance.addUpdateListener(a -> applyEntrance(a.getAnimatedFraction()));
        new WearMotion(host, reduced -> {
            if (reduced && entrance.isStarted()) entrance.end();
        });
        setContentView(host);
        setCanceledOnTouchOutside(false);
        getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    public void setReduceMotion(boolean enabled) {
        reduceMotion = enabled;
        host.setReduceMotion(enabled);
        if (enabled && entrance.isStarted()) entrance.end();
    }

    // Dialog.kt speeds up the two critically damped effects springs by 50%.
    private void applyEntrance(float fraction) {
        double seconds = .28 * 1.5 * fraction;
        float scale = 1 + .25f * residual(seconds, 500, fraction);
        host.setScaleX(scale);
        host.setScaleY(scale);
        host.setAlpha(1 - residual(seconds, 1400, fraction));
    }

    private static float residual(double seconds, int stiffness, float fraction) {
        double t = seconds * Math.sqrt(stiffness);
        return fraction >= 1 ? 0 : (float) ((1 + t) * Math.exp(-t));
    }

    @Override public void setCancelable(boolean enabled) {
        super.setCancelable(enabled);
        cancelable = enabled;
        if (host != null) host.setOnRootDismiss(enabled ? this::cancel : null);
    }

    @Override protected void onStart() {
        super.onStart();
        host.setOnRootDismiss(cancelable ? this::cancel : null);
        // Dialog.onStart runs before the window is attached. Never spend the
        // transition waiting for an expensive first measure or window creation.
        if (reduceMotion || WearMotion.reduced(host.getContext())) applyEntrance(1);
        else {
            applyEntrance(0);
            host.getViewTreeObserver().addOnPreDrawListener(firstFrame);
        }
    }

    @Override protected void onStop() {
        host.getViewTreeObserver().removeOnPreDrawListener(firstFrame);
        entrance.cancel();
        super.onStop();
    }
}
