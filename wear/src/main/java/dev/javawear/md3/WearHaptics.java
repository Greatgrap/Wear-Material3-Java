package dev.javawear.md3;

import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.View;

/** Route semantic feedback through Android, including the user's touch feedback settings. */
final class WearHaptics {
    private WearHaptics() {}

    static void result(View view, boolean success) {
        int effect = Build.VERSION.SDK_INT >= 30
                ? (success ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.REJECT)
                : HapticFeedbackConstants.LONG_PRESS;
        play(view, effect, HapticFeedbackConstants.LONG_PRESS);
    }

    static void toggle(View view, boolean checked) {
        int effect = Build.VERSION.SDK_INT >= 34
                ? (checked ? HapticFeedbackConstants.TOGGLE_ON : HapticFeedbackConstants.TOGGLE_OFF)
                : Compat.tick();
        play(view, effect, Compat.tick());
    }

    static void step(View view, boolean edge) {
        int effect = Compat.tick();
        if (Build.VERSION.SDK_INT >= 34) {
            effect = edge ? HapticFeedbackConstants.GESTURE_END : HapticFeedbackConstants.SEGMENT_FREQUENT_TICK;
        } else if (edge && Build.VERSION.SDK_INT >= 30) {
            effect = HapticFeedbackConstants.GESTURE_END;
        }
        play(view, effect, Compat.tick());
    }

    // A vendor may reject a newer effect. Stop at the first accepted request.
    static void play(View view, int effect, int fallback) {
        if (!view.isHapticFeedbackEnabled()) return;
        if (view.performHapticFeedback(effect)) return;
        if (effect != fallback && view.performHapticFeedback(fallback)) return;
        int key = HapticFeedbackConstants.VIRTUAL_KEY;
        if (key != effect && key != fallback) view.performHapticFeedback(key);
    }
}
