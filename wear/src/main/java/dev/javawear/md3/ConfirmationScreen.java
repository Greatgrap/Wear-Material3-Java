package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Confirmation with a curved status line and an explicit bottom action. */
public class ConfirmationScreen extends FrameLayout {
    private final TextView title, message;
    private final EdgeButton action;
    private WearConfirmationDialog.Content success;
    private final CurvedLayout arc;

    public ConfirmationScreen(Context c) { this(c, null); }
    public ConfirmationScreen(Context c, AttributeSet attrs) {
        super(c, attrs);
        setBackgroundColor(WearTheme.color(c, R.color.wear_background));
        arc = new CurvedLayout(c);
        arc.setPadding(0, Ui.dp(c, 7), 0, 0);
        addView(arc, new LayoutParams(-1, -1));
        title = Ui.text(c, 15, R.color.wear_primary);
        title.setGravity(Gravity.CENTER);
        title.setMinHeight(Ui.dp(c, 32));
        arc.addView(title, new LayoutParams(-2, -2));
        message = Ui.text(c, 19, R.color.wear_on_surface);
        message.setGravity(Gravity.CENTER);
        int pad = Ui.dp(c, 16);
        message.setPadding(pad, 0, pad, pad);
        addView(message, new LayoutParams(-1, -2, Gravity.CENTER));
        action = new EdgeButton(c);
        addView(action, new LayoutParams(-1, -2, Gravity.BOTTOM));
    }

    public void setTitle(CharSequence text) { title.setText(text); }
    public void setMessage(CharSequence text) {
        if (success != null) {
            removeView(success);
            success = null;
        }
        message.setText(text);
    }

    /** Keep the explicit Done action, but use the same success animation as a result dialog. */
    public void setSuccessMessage(CharSequence text) {
        if (success == null) {
            success = new WearConfirmationDialog.Content(getContext(),
                    WearConfirmationDialog.Result.SUCCESS, "");
            if (android.os.Build.VERSION.SDK_INT >= 16)
                success.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(success, 0, new LayoutParams(0, 0));
        }
        message.setText(text);
    }

    @Override protected void onMeasure(int width, int height) {
        super.onMeasure(width, height);
        if (success == null) return;
        int available = getMeasuredHeight() - title.getMeasuredHeight() - arc.getPaddingTop()
                - action.getMeasuredHeight();
        int side = Math.max(0, Math.min(Ui.dp(getContext(), 112),
                Math.min(getMeasuredWidth(), available - message.getMeasuredHeight())));
        int exact = MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY);
        success.measure(exact, exact);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (success == null) return;
        int start = title.getMeasuredHeight() + arc.getPaddingTop();
        int size = success.getMeasuredWidth();
        int x = (getWidth() - size) / 2;
        int y = start + Math.max(0, (action.getTop() - start - size - message.getMeasuredHeight()) / 2);
        success.layout(x, y, x + size, y + size);
        message.offsetTopAndBottom(y + size - message.getTop());
    }

    public void setAction(CharSequence text, OnClickListener listener) {
        action.setText(text);
        action.setOnClickListener(listener);
    }
}
