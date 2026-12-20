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
    public void setMessage(CharSequence text) { message.setText(text); }
    public void setAction(CharSequence text, OnClickListener listener) {
        action.setText(text);
        action.setOnClickListener(listener);
    }
}
