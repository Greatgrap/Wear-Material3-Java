package dev.javawear.demo;

import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import dev.javawear.md3.WearButton;
import dev.javawear.md3.WearListHeader;
import dev.javawear.md3.WearNavigator;

/** Only inflate the rows in and near the viewport. Rebind without retaining old destinations. */
final class HomeMenu extends BaseAdapter implements View.OnClickListener {
    private static final int TITLE = 0, SECTION = 1, PRIMARY = 2, ITEM = 3;

    private static final class Row {
        final String label, route, detail;
        final int icon;
        Row(String label) { this(label, null, 0, null); }
        Row(String label, String route, int icon, String detail) {
            this.label = label;
            this.route = route;
            this.icon = icon;
            this.detail = detail;
        }
    }

    private static final Row[] ROWS = {
        new Row("组件库"),
        new Row("动态底部按钮", "edgeDemo", R.drawable.ic_edge, "随列表滚动展开"),
        new Row("日期与时间", "pickerMenu", R.drawable.ic_clock, "时间、日期与时长"),
        new Row("对话框", "dialogs", R.drawable.ic_dialog, "确认、成功与失败"),
        new Row("导航与手势"),
        new Row("主题与布局", "layoutMenu", R.drawable.ic_pages, "弧形文字、分页与右滑"),
        new Row("单手手势", "gestures", R.drawable.ic_touch, "双捏与转腕提示"),
        new Row("独立滚动条", "scrollOverlay", R.drawable.ic_pages, "原生列表 · 反向预览"),
        new Row("横向分页", "horizontal", R.drawable.ic_pages, "左右滑动 · 弧形页码"),
        new Row("纵向分页", "vertical", R.drawable.ic_pages, "上下滑动 · 侧边页码"),
        new Row("左滑操作", "reveal", R.drawable.ic_reveal, "常用、收藏与撤销"),
        new Row("操作与选择"),
        new Row("按钮与卡片", "buttons", R.drawable.ic_touch, "样式与点击反馈"),
        new Row("选择控件", "selection", R.drawable.ic_select, "开关、复选与单选"),
        new Row("滑块与进度", "progress", R.drawable.ic_tune, null),
        new Row("滚轮选择器", "picker", R.drawable.ic_tune, null),
        new Row("步进器", "stepper", R.drawable.ic_tune, "长按查看形状变化"),
        new Row("列表与显示"),
        new Row("字体动画", "animatedText", R.drawable.ic_tune, "字号、字重与字宽"),
        new Row("长列表", "longList", R.drawable.ic_list, "1,000 行 · 下拉刷新"),
        new Row("环境模式预览", "ambient", R.drawable.ic_clock, "黑底时钟 · 点按退出"),
        new Row("关于", "about", R.drawable.ic_info, "项目主页、下载与反馈")
    };
    private final WearNavigator navigator;

    HomeMenu(WearNavigator navigator) { this.navigator = navigator; }

    @Override public int getCount() { return ROWS.length; }
    @Override public Object getItem(int position) { return ROWS[position]; }
    @Override public long getItemId(int position) { return position; }
    @Override public boolean areAllItemsEnabled() { return false; }
    @Override public boolean isEnabled(int position) { return ROWS[position].route != null; }
    @Override public int getViewTypeCount() { return 4; }
    @Override public int getItemViewType(int position) {
        if (ROWS[position].route == null) return position == 0 ? TITLE : SECTION;
        return position == 1 ? PRIMARY : ITEM;
    }

    @Override public View getView(int position, View old, ViewGroup parent) {
        Row item = ROWS[position];
        int type = getItemViewType(position);
        if (type == TITLE || type == SECTION) {
            WearListHeader heading = old == null
                    ? new WearListHeader(parent.getContext()).setSubHeader(type == SECTION)
                    : (WearListHeader) old;
            heading.setText(item.label);
            return heading;
        }
        WearButton button = (WearButton) old;
        if (button == null) {
            button = new WearButton(parent.getContext()).setVariant(
                    type == PRIMARY ? WearButton.Variant.FILLED : WearButton.Variant.TONAL);
            button.setOnClickListener(this);
        }
        if (button.getTag() != item) {
            button.setTag(item);
            button.setLabel(item.label).setIcon(item.icon).setSecondaryLabel(item.detail);
        }
        return button;
    }

    @Override public void onClick(View v) {
        String route = ((Row) v.getTag()).route;
        // Avoid compositing two full-height lists on tall phone displays.
        boolean tall = navigator.getHeight() > navigator.getWidth() * 1.4f;
        navigator.navigate(route, new android.os.Bundle(), !tall || !"scrollOverlay".equals(route));
    }
}
