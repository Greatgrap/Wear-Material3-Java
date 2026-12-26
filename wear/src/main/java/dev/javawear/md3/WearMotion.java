// Based on Wear Foundation CompositionLocals.kt, Apache-2.0.
package dev.javawear.md3;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import java.util.ArrayList;

/** One settings observer per window. A detached row must never keep the window alive. */
final class WearMotion implements View.OnAttachStateChangeListener {
    private static final String KEY = "reduce_motion";
    interface Listener { void changed(boolean reduced); }
    private final Listener listener;
    private WindowObserver window;

    static boolean reduced(Context context) {
        if (WearTheme.reduced(context)) return true;
        if (android.os.Build.VERSION.SDK_INT < 17) return false;
        return read(context.getContentResolver());
    }

    private static boolean read(ContentResolver resolver) {
        if (android.os.Build.VERSION.SDK_INT < 17) return false;
        try {
            return Settings.Global.getInt(resolver, KEY, 0) == 1;
        } catch (SecurityException inaccessible) {
            return false;
        }
    }

    WearMotion(View owner, Listener listener) {
        this.listener = listener;
        owner.addOnAttachStateChangeListener(this);
        if (Compat.attached(owner)) onViewAttachedToWindow(owner);
    }

    @Override public void onViewAttachedToWindow(View v) {
        if (window != null) return;
        if (WearTheme.reduced(v.getContext())) { listener.changed(true); return; }
        if (android.os.Build.VERSION.SDK_INT < 17) return;
        View root = v.getRootView();
        WindowObserver shared = (WindowObserver) root.getTag(R.id.wear_motion_observer);
        if (shared == null) {
            shared = new WindowObserver(root);
            root.setTag(R.id.wear_motion_observer, shared);
        }
        window = shared;
        shared.clients.add(this);
        listener.changed(shared.value);
    }

    @Override public void onViewDetachedFromWindow(View v) {
        if (window == null) return;
        WindowObserver old = window;
        window = null;
        old.clients.remove(this);
        if (old.clients.isEmpty()) {
            old.root.setTag(R.id.wear_motion_observer, null);
            if (old.registered) old.resolver.unregisterContentObserver(old);
        }
    }

    private static final class WindowObserver extends ContentObserver {
        final ArrayList<WearMotion> clients = new ArrayList<>();
        final View root;
        final ContentResolver resolver;
        boolean registered, value;

        WindowObserver(View root) {
            super(new Handler(Looper.getMainLooper()));
            this.root = root;
            resolver = root.getContext().getContentResolver();
            if (android.os.Build.VERSION.SDK_INT < 17) return;
            try {
                resolver.registerContentObserver(Settings.Global.getUriFor(KEY), false, this);
                registered = true;
            } catch (SecurityException inaccessible) {
                // Fall back to a one-time read on restricted vendor builds.
            }
            value = read(resolver);
        }

        @Override public void onChange(boolean selfChange) {
            if (clients.isEmpty()) return;
            boolean next = read(resolver);
            if (next == value) return;
            value = next;
            // A callback can synchronously remove a view by ending an animation.
            for (WearMotion client : new ArrayList<>(clients))
                if (client.window == this) client.listener.changed(value);
        }
    }
}
