// Based on Wear Foundation CompositionLocals.kt, Apache-2.0.
package dev.javawear.md3;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;

/** Observe the Wear system preference only while a component is attached. */
final class WearMotion extends ContentObserver implements View.OnAttachStateChangeListener {
    private static final String KEY = "reduce_motion";
    interface Listener { void changed(boolean reduced); }
    private final ContentResolver resolver;
    private final Listener listener;
    private boolean registered;
    private final boolean local;

    static boolean reduced(Context context) {
        if (WearTheme.reduced(context)) return true;
        if (android.os.Build.VERSION.SDK_INT < 17) return false;
        try {
            return Settings.Global.getInt(context.getContentResolver(), KEY, 0) == 1;
        } catch (SecurityException inaccessible) {
            return false;
        }
    }

    WearMotion(View owner, Listener listener) {
        super(new Handler(Looper.getMainLooper()));
        local = WearTheme.reduced(owner.getContext());
        resolver = owner.getContext().getContentResolver();
        this.listener = listener;
        owner.addOnAttachStateChangeListener(this);
    }

    @Override public void onViewAttachedToWindow(View v) {
        if (local) { listener.changed(true); return; }
        if (android.os.Build.VERSION.SDK_INT < 17) return;
        try {
            resolver.registerContentObserver(Settings.Global.getUriFor(KEY), false, this);
            registered = true;
        } catch (SecurityException inaccessible) {
            // Some vendor builds permit a one-time read only.
        }
        listener.changed(reduced(v.getContext()));
    }

    @Override public void onChange(boolean selfChange) {
        if (android.os.Build.VERSION.SDK_INT < 17) return;
        if (!registered) return;
        try {
            listener.changed(Settings.Global.getInt(resolver, KEY, 0) == 1);
        } catch (SecurityException inaccessible) {
            listener.changed(false);
        }
    }

    @Override public void onViewDetachedFromWindow(View v) {
        if (registered) resolver.unregisterContentObserver(this);
        registered = false;
    }
}
