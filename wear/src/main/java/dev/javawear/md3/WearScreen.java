package dev.javawear.md3;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ListAdapter;
import android.widget.TextView;
import java.util.ArrayList;

/** A scrolling screen. Use add() for small, fixed menus or setAdapter() for datasets. */
public class WearScreen extends FrameLayout {
    private final WearList list;
    private final TimeText clock;
    private EdgeButton edge;
    private int edgeGap;
    private boolean scrolling;
    private final ViewTreeObserver.OnPreDrawListener syncEdge = this::updateEdge;
    private final ArrayList<View> rows = new ArrayList<>();
    private final BaseAdapter fixed = new BaseAdapter() {
        @Override public int getCount() { return rows.size(); }
        @Override public View getItem(int i) { return rows.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public int getItemViewType(int i) { return IGNORE_ITEM_VIEW_TYPE; }
        @Override public View getView(int i, View old, ViewGroup parent) { return getItem(i); }
    };

    public WearScreen(Context c) { this(c, null); }
    public WearScreen(Context c, AttributeSet attrs) {
        super(c, attrs);
        setBackgroundColor(WearTheme.color(c, R.color.wear_background));
        // Keep rows alive beyond the visible circle while transformed neighbors shrink.
        int extra = getResources().getConfiguration().isScreenRound()
                ? Math.round(getResources().getDisplayMetrics().heightPixels * .18f) : 0;
        list = new WearList(c, null, extra);
        LayoutParams bounds = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        bounds.topMargin = bounds.bottomMargin = -extra;
        addView(list, bounds);
        clock = new TimeText(c);
        addView(clock, new LayoutParams(LayoutParams.MATCH_PARENT, Ui.dp(c, 26)));
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView view, int state) {
                scrolling = state != SCROLL_STATE_IDLE;
            }
            @Override public void onScroll(AbsListView view, int first, int visible, int total) {
                float offset = first > 0 ? 1 : visible == 0 ? 0 :
                        Ui.clamp(-view.getChildAt(0).getTop() / (float) Ui.dp(c, 24));
                clock.setTranslationY(-offset * clock.getHeight());
                clock.setAlpha(1 - offset);
            }
        });
        list.setAdapter(fixed);
    }

    public WearList getList() { return list; }
    @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event) {
        if (RotaryInput.matches(event)) return list.dispatchGenericMotionEvent(event);
        return super.dispatchGenericMotionEvent(event);
    }
    public TimeText getClock() { return clock; }

    /** Keep an action at the screen edge, expanding it as the last row scrolls up. */
    public WearScreen setEdgeButton(EdgeButton button) {
        if (edge == button) return this;
        if (edge != null) {
            getViewTreeObserver().removeOnPreDrawListener(syncEdge);
            removeView(edge);
        }
        edge = button;
        if (edge != null) {
            edgeGap = Ui.dp(getContext(), 13); // 16dp total including the button's 3dp inset
            addView(edge, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
            getViewTreeObserver().addOnPreDrawListener(syncEdge);
        }
        list.reserveBottom(edge == null ? 0 : edge.preferredHeight() + edgeGap);
        return this;
    }

    private boolean updateEdge() {
        if (edge != null && isShown()) edge.fitBottom(list.spaceAfterContent() - edgeGap, scrolling);
        return true;
    }

    @Override protected void onMeasure(int width, int height) {
        if (edge != null) list.reserveBottom(edge.preferredHeight() + edgeGap);
        super.onMeasure(width, height);
    }

    @Override protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(syncEdge);
        super.onDetachedFromWindow();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (edge != null) {
            getViewTreeObserver().removeOnPreDrawListener(syncEdge);
            getViewTreeObserver().addOnPreDrawListener(syncEdge);
        }
    }

    public void setAdapter(ListAdapter adapter) {
        rows.clear();
        list.setAdapter(adapter == null ? fixed : adapter);
    }

    public WearScreen add(View row) {
        if (rows.isEmpty()) list.setAdapter(fixed);
        rows.add(row);
        fixed.notifyDataSetChanged();
        return this;
    }

    public WearScreen header(CharSequence title) {
        return add(createHeader(title));
    }

    public TextView createHeader(CharSequence title) {
        TextView text = Ui.text(getContext(), 16, R.color.wear_on_background);
        WearTheme.Font.TITLE.apply(text);
        text.setText(title);
        text.setGravity(Gravity.CENTER);
        text.setMinHeight(Ui.dp(getContext(), 48));
        int side = Ui.dp(getContext(), 14);
        text.setPadding(side, Ui.dp(getContext(), 16), side, Ui.dp(getContext(), 12));
        if (android.os.Build.VERSION.SDK_INT >= 28) text.setAccessibilityHeading(true);
        return text;
    }
}
