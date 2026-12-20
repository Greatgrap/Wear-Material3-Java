package dev.javawear.md3;

/** Hosts attached ListViews so the system fling runnable actually runs. */
public final class PickerTestActivity extends android.app.Activity {
    WearTimePicker time;

    @Override protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        time = new WearTimePicker(this, null, WearTimePicker.Type.HOURS_MINUTES_SECONDS);
        setContentView(time);
    }
}
