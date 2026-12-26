package dev.javawear.demo;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import dev.javawear.md3.*;
import static dev.javawear.md3.WearButton.Variant.*;

public class MainActivity extends Activity {
    private WearNavigator navigator;
    private int level;
    private WearDialog modal;

    private void present(WearDialog dialog) {
        if (isFinishing() || (modal != null && modal.isShowing())) return;
        modal = dialog;
        dialog.setOnDismissListener(closed -> {
            if (modal == dialog) modal = null;
        });
        dialog.show();
    }

    @Override protected void onDestroy() {
        if (modal != null) {
            modal.setOnDismissListener(null);
            modal.dismiss();
            modal = null;
        }
        super.onDestroy();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WearTheme.applyDynamicColorsIfAvailable(this);
        navigator = new WearNavigator(this);
        navigator.setOnRootDismiss(this::finish);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> {
                        if (!navigator.pop()) finish();
                    });
        }
        WearAmbientLayout host = new WearAmbientLayout(this);
        host.setContent(navigator);
        setContentView(host);
        level = getPreferences(0).getInt("level", 6);
        navigator.setPageFactory(this::createPage);
        if (!navigator.restoreStack(state == null ? null : state.getBundle("navigation")))
            navigator.navigate("home");
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putBundle("navigation", navigator.saveStack());
        super.onSaveInstanceState(out);
    }

    View createPage(String route, Bundle state) {
        switch (route) {
            case "layoutMenu": return layoutMenu();
            case "activityArc": return activityArc();
            case "activityPages": return activityPages();
            case "dismissBox": return dismissBox(state);
            case "home": return home();
            case "edgeDemo": return edgeDemo(state);
            case "pickerMenu": return pickerMenu();
            case "timePicker": return showTime("time", WearTimePicker.Type.HOURS_MINUTES);
            case "seconds": return showTime(route, WearTimePicker.Type.HOURS_MINUTES_SECONDS);
            case "period": return showTime(route, WearTimePicker.Type.HOURS_MINUTES_AM_PM);
            case "date":
            case "boundedDate": return showDate(route);
            case "duration":
            case "boundedDuration": return showDuration(route);
            case "inlineAlert": return inlineAlert();
            case "linearResult": return reminder(true);
            case "connectionResult": return new WearConfirmationDialog.Content(this,
                    WearConfirmationDialog.Result.CONNECTION_FAILURE, "手机未连接");
            case "dialogs": return dialogs();
            case "scrollOverlay": return scrollOverlay(state);
            case "gestures": return gestures();
            case "gestureHorizontal": return gesturePager(false);
            case "gestureVertical": return gesturePager(true);
            case "gestureScroll": return gestureScroll();
            case "horizontal": return pager(false);
            case "vertical": return pager(true);
            case "reveal": return reveal();
            case "buttons": return buttons(state);
            case "about": return about();
            case "split": return splitButtons();
            case "selection": return selection();
            case "progress": return progress(state);
            case "longList": return longList(state);
            case "animatedText": return animatedText(state);
            case "picker": return picker(state);
            case "stepper": return stepper();
            case "ambient":
                WearAmbientLayout preview = new WearAmbientLayout(this);
                preview.enterAmbient(true, true);
                preview.setOnClickListener(v -> navigator.pop());
                return preview;
            case "confirmation": return confirmation(state);
            default: return null;
        }
    }

    private View home() {
        WearScreen menu = new WearScreen(this);
        menu.setAdapter(new HomeMenu(navigator));
        return menu;
    }

    private WearButton button(String label, WearButton.Variant style, View.OnClickListener click) {
        WearButton b = WearButton.create(this, style).setLabel(label);
        b.setOnClickListener(click);
        return b;
    }

    private View edgeDemo(Bundle state) {
        WearScreen page = new WearScreen(this).header("动态底部按钮");
        EdgeButton action = edge("完成", v -> feedback(true, "已确认"));
        EdgeButton.Size initial = EdgeButton.Size.valueOf(state.getString("size", EdgeButton.Size.adaptive(this).name()));
        action.setSize(initial);
        if (state.getBoolean("icon", true)) action.setCheckIcon();
        page.add(button("向上滑动", CARD, v -> page.getList().smoothScrollBy(dp(48), 350))
                .setSecondaryLabel("慢慢滚到底部，观察按钮形状"));
        WearButton icon = button("显示对勾", SWITCH, v -> {
            state.putBoolean("icon", ((WearButton) v).isChecked());
            if (state.getBoolean("icon")) action.setCheckIcon();
            else {
                action.setIcon(0);
                action.setContentDescription(null);
            }
        });
        icon.setChecked(state.getBoolean("icon", true));
        page.add(icon);
        page.subHeader("按钮尺寸");
        String[] labels = {"特小 · 46dp", "小 · 56dp", "中 · 70dp", "大 · 96dp"};
        EdgeButton.Size[] sizes = EdgeButton.Size.values();
        WearButton[] options = new WearButton[sizes.length];
        for (int i = 0; i < sizes.length; i++) {
            EdgeButton.Size size = sizes[i];
            WearButton option = button(labels[i], RADIO, v -> {
                for (WearButton item : options) item.setChecked(item == v);
                state.putString("size", size.name());
                action.setSize(size);
                page.getList().post(() -> page.getList().smoothScrollBy(page.getHeight(), 420));
            });
            option.setChecked(size == initial);
            options[i] = option;
            page.add(option);
        }
        return page.setEdgeButton(action);
    }

    private View pickerMenu() {
        WearScreen screen = new WearScreen(this).header("日期与时间");
        screen.add(pickerRow("时、分", "time", FILLED));
        screen.add(pickerRow("时、分、秒", "seconds", TONAL));
        screen.add(pickerRow("12 小时制", "period", TONAL));
        screen.subHeader("日期与时长", R.drawable.ic_clock);
        screen.add(pickerRow("日期", "date", TONAL));
        screen.add(pickerRow("时长", "duration", TONAL));
        screen.subHeader("范围限制");
        screen.add(pickerRow("训练日期", "boundedDate", TONAL));
        screen.add(pickerRow("限时训练", "boundedDuration", TONAL));
        return screen;
    }

    private WearButton pickerRow(String label, String key, WearButton.Variant variant) {
        WearButton row = button(label, variant, v -> navigator.navigate(key.equals("time") ? "timePicker" : key));
        row.setTag(key);
        return row.setSecondaryLabel(PickerValues.summary(key, PickerValues.read(getPreferences(0), key)));
    }

    private void picked(String key, int value) {
        getPreferences(0).edit().putInt(key, value).apply();
        // Refresh the existing row, preserving the menu's current scroll position.
        int depth = navigator.getChildCount();
        View previous = depth < 2 ? null : navigator.getChildAt(depth - 2);
        if (previous instanceof WearScreen) {
            android.widget.ListAdapter rows = ((WearScreen) previous).getList().getAdapter();
            for (int i = 0; i < rows.getCount(); i++) {
                Object item = rows.getItem(i);
                if (item instanceof WearButton && key.equals(((WearButton) item).getTag())) {
                    ((WearButton) item).setSecondaryLabel(PickerValues.summary(key, value));
                    break;
                }
            }
        }
        navigator.pop();
        feedback(true, "已保存 " + PickerValues.format(key, value));
    }

    private View showTime(String key, WearTimePicker.Type type) {
        WearTimePicker time = new WearTimePicker(this, null, type);
        int value = PickerValues.read(getPreferences(0), key);
        boolean seconds = type == WearTimePicker.Type.HOURS_MINUTES_SECONDS;
        int minutes = seconds ? value / 60 : value;
        time.setTime(minutes / 60, minutes % 60, seconds ? value % 60 : 0);
        time.setOnTimeWithSecondsPickedListener((h, m, s) ->
                picked(key, seconds ? h * 3600 + m * 60 + s : h * 60 + m));
        return time;
    }

    private View showDate(String key) {
        boolean bounded = key.equals("boundedDate");
        WearDatePicker date = bounded ? new WearDatePicker(this, null, WearDatePicker.Type.YEAR_MONTH_DAY)
                : new WearDatePicker(this);
        if (bounded) date.setRange(2028, 2, 20, 2028, 3, 10);
        int value = PickerValues.read(getPreferences(0), key);
        date.setDate(value / 10000, value / 100 % 100, value % 100);
        date.setOnDatePickedListener((y, m, d) -> picked(key, 10000 * y + 100 * m + d));
        return date;
    }

    private View showDuration(String key) {
        boolean bounded = key.equals("boundedDuration");
        WearDurationPicker timer = bounded ? new WearDurationPicker(this, null,
                WearDurationPicker.Type.MINUTES_SECONDS) : new WearDurationPicker(this);
        if (bounded) timer.setRange(90, 330);
        timer.setInitialDuration(PickerValues.read(getPreferences(0), key));
        timer.setOnDurationPickedListener(seconds -> picked(key, seconds));
        return timer;
    }

    private void replay(WearGestureIndicator hint, WearGestureIndicator.Action action) {
        hint.setRightWrist(getPreferences(0).getBoolean("佩戴在右手", false));
        hint.show(action);
    }

    private View gestures() {
        WearScreen screen = new WearScreen(this).header("单手手势");
        WearButton primary = button("双捏确认", FILLED, null);
        WearButton dismiss = button("转腕关闭", TONAL, null);
        primary.setOnClickListener(v -> {
            dismiss.getGestureIndicator().cancel();
            replay(primary.getGestureIndicator(), WearGestureIndicator.Action.PRIMARY);
        });
        dismiss.setOnClickListener(v -> {
            primary.getGestureIndicator().cancel();
            replay(dismiss.getGestureIndicator(), WearGestureIndicator.Action.DISMISS);
        });
        screen.add(primary).add(dismiss).add(preference("佩戴在右手", SWITCH, false));
        screen.subHeader("提示预览");
        screen.add(button("横向翻页", TONAL, v -> navigator.navigate("gestureHorizontal")));
        screen.add(button("纵向翻页", TONAL, v -> navigator.navigate("gestureVertical")));
        return screen.add(button("滚动列表", TONAL, v -> navigator.navigate("gestureScroll")));
    }

    private View scrollOverlay(Bundle state) {
        WearScrollIndicator indicator = new WearScrollIndicator(this);
        // The sample labels are non-interactive. One layout avoids inflating dozens of rows
        // during navigation on a tall phone. Keep a constant pitch across window resizes.
        TextView items = label("", 16);
        items.setIncludeFontPadding(false);
        int lineHeight = items.getPaint().getFontMetricsInt(null);
        int pitch = Math.max(dp(50), lineHeight);
        items.setLineSpacing(pitch - lineHeight, 1);
        FrameLayout root = new FrameLayout(this) {
            private int count;

            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int viewport = MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED
                        ? 0 : MeasureSpec.getSize(heightSpec);
                int needed = Math.max(15, (2 * viewport + pitch - 1) / pitch);
                if (count != needed) {
                    count = needed;
                    StringBuilder text = new StringBuilder();
                    for (int i = 1; i <= count; i++) {
                        if (i > 1) text.append('\n');
                        text.append("第 ").append(i).append(" 项");
                    }
                    items.setText(text);
                    items.setMinHeight(count * pitch);
                }
                super.onMeasure(widthSpec, heightSpec);
            }

            @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event) {
                return indicator.handleRotaryEvent(event) || super.dispatchGenericMotionEvent(event);
            }
        };
        root.setBackgroundColor(WearTheme.color(this, dev.javawear.md3.R.color.wear_background));
        android.widget.ScrollView scroll = new android.widget.ScrollView(this) {
            private boolean restored;
            @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
                super.onLayout(changed, l, t, r, b);
                if (!restored) {
                    restored = true;
                    scrollTo(0, state.getInt("offset"));
                }
            }
            @Override protected void onScrollChanged(int x, int y, int oldX, int oldY) {
                super.onScrollChanged(x, y, oldX, oldY);
                if (restored) state.putInt("offset", Math.max(0, y));
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        android.widget.LinearLayout rows = new android.widget.LinearLayout(this);
        rows.setOrientation(android.widget.LinearLayout.VERTICAL);
        int side = Math.max(dp(22), Math.round(getResources().getDisplayMetrics().widthPixels * .13f));
        rows.setPadding(side, dp(24), side, dp(48));
        rows.addView(label("独立滚动条", 15), -1, dp(40));
        WearButton reverse = button("反向显示", SWITCH, v -> {
            boolean enabled = ((WearButton) v).isChecked();
            state.putBoolean("reverse", enabled);
            indicator.setReverseDirection(enabled);
        });
        reverse.setSecondaryLabel("仅改变滑块方向");
        reverse.setChecked(state.getBoolean("reverse"));
        indicator.setReverseDirection(reverse.isChecked());
        rows.addView(reverse, -1, -2);
        rows.addView(items, -1, -2);
        rows.addView(button("回到顶部", TONAL, v -> scroll.scrollTo(0, 0)), -1, -2);
        scroll.addView(rows, -1, -2);
        root.addView(scroll, -1, -1);
        root.addView(indicator, -1, -1);
        indicator.bind(scroll);
        return root;
    }

    private View gesturePager(boolean vertical) {
        WearPager pager = new WearPager(this);
        pager.setVertical(vertical);
        pager.setSnapPositionalThreshold(.35f);
        WearGestureIndicator hint = pager.getGestureIndicator();
        for (int i = 1; i <= 3; i++) {
            TextView page = label("第 " + i + " 页\n点按重播", 16);
            page.setGravity(Gravity.CENTER);
            page.setOnClickListener(v -> replay(hint, WearGestureIndicator.Action.PRIMARY));
            pager.addPage(page);
        }
        replay(hint, WearGestureIndicator.Action.PRIMARY);
        return pager;
    }

    private View gestureScroll() {
        WearScreen screen = new WearScreen(this).header("滚动列表");
        WearGestureIndicator hint = screen.getList().getGestureIndicator();
        for (int i = 1; i <= 10; i++) {
            screen.add(button("第 " + i + " 项", TONAL, v -> replay(hint, WearGestureIndicator.Action.PRIMARY))
                    .setSecondaryLabel("点按重播"));
        }
        replay(hint, WearGestureIndicator.Action.PRIMARY);
        return screen;
    }

    private View pager(boolean vertical) {
        WearPager pager = new WearPager(this);
        pager.setVertical(vertical);
        pager.setSnapPositionalThreshold(.35f);
        pager.addPage(metric("步数", "6,420", "目标 8,000 步", 80));
        pager.addPage(metric("活动时间", "32", "目标 60 分钟", 53));
        pager.addPage(metric("站立", "9", "目标 12 小时", 75));
        return pager;
    }

    private WearTheme.Scope walkingTheme() {
        return new WearTheme.Scope(this)
                .colorOverride(dev.javawear.md3.R.color.wear_primary, 0xff91edcf)
                .colorOverride(dev.javawear.md3.R.color.wear_on_primary, 0xff00382c)
                .colorOverride(dev.javawear.md3.R.color.wear_surface_container, 0xff162c28)
                .textStyle(WearText.Style.LABEL_MEDIUM).cornerLarge(20);
    }

    private View layoutMenu() {
        WearTheme.Scope theme = walkingTheme();
        WearScreen menu = new WearScreen(theme).header("主题与布局");
        String[] labels = {"弧形文字", "分页与时钟", "右滑关闭"};
        String[] routes = {"activityArc", "activityPages", "dismissBox"};
        for (int i = 0; i < labels.length; i++) {
            String route = routes[i];
            WearButton row = new WearButton(theme).setLabel(labels[i]).setVariant(i == 0 ? FILLED : TONAL);
            row.setOnClickListener(v -> navigator.navigate(route));
            menu.add(row);
        }
        return menu;
    }

    private View activityArc() {
        WearTheme.Scope theme = walkingTheme();
        int mint = WearTheme.color(theme, dev.javawear.md3.R.color.wear_primary);
        FrameLayout face = new FrameLayout(theme);
        face.setBackgroundColor(0xff071511);
        WearProgress ring = new WearProgress(theme);
        ring.setCircular(true);
        ring.setStrokeWidthDp(5);
        ring.setSegmentCount(20);
        ring.setColors(mint, 0xff234139, mint);
        ring.setProgressFraction(.8f, false);
        int size = Math.round(getResources().getDisplayMetrics().widthPixels * .68f);
        face.addView(ring, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        android.widget.LinearLayout center = new android.widget.LinearLayout(theme);
        center.setOrientation(android.widget.LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        WearText steps = new WearText(theme, "6,420", WearText.Style.NUMERAL_MEDIUM);
        steps.setGravity(Gravity.CENTER);
        if (steps.getPaint().measureText("6,420") > size * .74f)
            steps.setTextStyle(WearText.Style.NUMERAL_SMALL);
        steps.setTextColor(mint);
        center.addView(steps);
        WearText goal = new WearText(theme);
        goal.setGravity(Gravity.CENTER);
        goal.setText("今日步数");
        center.addView(goal);
        face.addView(center, -1, -1);
        WearCurvedText top = new WearCurvedText(theme);
        top.setInsetPx(dp(6));
        android.text.SpannableString head = new android.text.SpannableString("步行  ·  80%");
        head.setSpan(new android.text.style.ForegroundColorSpan(mint), 6, head.length(),
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        top.setText(head);
        face.addView(top, -1, -1);
        WearCurvedText bottom = new WearCurvedText(theme);
        bottom.setInsetPx(dp(6));
        bottom.setAnchorDegrees(90);
        bottom.setClockwise(false);
        bottom.setMaxSweepDegrees(WearCurvedText.STATIC_SWEEP);
        bottom.setText("距离目标还差 1,580 步");
        face.addView(bottom, -1, -1);
        return face;
    }

    private View activityPages() {
        WearTheme.Scope theme = walkingTheme();
        WearAppScaffold app = new WearAppScaffold(theme);
        WearPagerScaffold pages = new WearPagerScaffold(theme);
        WearPager pager = pages.getPager();
        pager.setSnapPositionalThreshold(.35f);
        pager.addPage(metric(theme, "今日步数", "6,420", "左滑查看分时记录", 80));
        WearScreenScaffold details = new WearScreenScaffold(theme);
        android.widget.LinearLayout rows = new android.widget.LinearLayout(theme);
        rows.setOrientation(android.widget.LinearLayout.VERTICAL);
        int[] counts = {860, 1270, 480, 640, 1530, 760, 880};
        rows.addView(label("分时记录", 16), -1, dp(38));
        for (int i = 0; i < counts.length; i++) {
            WearText row = new WearText(theme);
            row.setGravity(Gravity.CENTER);
            row.setText(getString(R.string.hourly_steps, 8 + 2 * i, counts[i]));
            rows.addView(row, -1, dp(44));
        }
        details.setContent(rows);
        EdgeButton overview = new EdgeButton(theme);
        overview.setInsetFocusRing(true);
        overview.setText("回到概览");
        overview.setOnClickListener(v -> pager.setCurrentPage(0, true));
        details.setEdgeButton(overview);
        pager.addPage(details);
        app.setContent(pages);
        return app;
    }

    private View dismissBox(Bundle state) {
        WearSwipeToDismissBox box = new WearSwipeToDismissBox(this);
        TextView back = label("已关闭 · 点按返回", 16);
        back.setBackgroundColor(0xff072920);
        back.setOnClickListener(v -> navigator.pop());
        if (state.getBoolean("dismissed")) return back;
        TextView front = label("向右滑动关闭", 18);
        front.setBackgroundColor(0xff291c46);
        front.setOnClickListener(v -> box.dismiss());
        box.setLayers(back, front);
        box.setOnDismissed(() -> {
            state.putBoolean("dismissed", true);
            back.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED);
        });
        return box;
    }

    private View dialogs() {
        WearScreen screen = new WearScreen(this).header("对话框");
        screen.add(button("确认操作", FILLED, v -> present(new WearAlertDialog(this,
                "保存运动记录？", "将这次散步加入运动历史。", () -> {
                    getPreferences(0).edit().putLong("last_walk", System.currentTimeMillis()).apply();
                    feedback(true, "记录已保存");
                }))));
        screen.add(button("成功反馈", TONAL, v -> feedback(true, "同步成功")));
        screen.add(button("失败反馈", TONAL, v -> feedback(false, "同步失败")));
        screen.add(button("连接失败", TONAL, v -> present(new WearConfirmationDialog(this,
                WearConfirmationDialog.Result.CONNECTION_FAILURE, "手机未连接"))));
        screen.add(button("多行确认", TONAL, v -> present(new WearConfirmationDialog(reminder(true)))));
        screen.add(button("弧形确认", TONAL, v -> present(new WearConfirmationDialog(reminder(false)))));
        screen.add(button("嵌入式警告", TONAL, v -> navigator.navigate("inlineAlert")));
        screen.add(button("自定义弹窗", TONAL, v -> {
            WearScreen panel = new WearScreen(this).header("运动提醒预览");
            WearDialog dialog = new WearDialog(this, panel);
            panel.add(button("十分钟后提醒", FILLED, action -> {
                dialog.dismiss();
                present(new WearConfirmationDialog(reminder(false)));
            }));
            panel.add(button("关闭", TONAL, action -> dialog.cancel()));
            present(dialog);
        }));
        screen.add(button("请查看手机", TONAL, v -> present(new WearOpenOnPhoneDialog(this)))
                .setSecondaryLabel("仅演示接续提示"));
        screen.add(button("长消息与底部按钮", TONAL, v -> present(new WearAlertDialog(this,
                "无法连接手机", "请检查手机和手表的蓝牙是否打开，并将两台设备靠近。\n\n"
                + "如果仍然无法连接，请在手机上打开配套应用，检查配对状态。"
                + "确认手机允许配套应用访问附近的设备，然后再次尝试连接。\n\n"
                + "离线期间，运动记录会保留在手表中。重新连接后，在手机上打开运动历史页面，向下滑动即可刷新记录。",
                "知道了", null))));
        return screen;
    }

    private WearConfirmationDialog.Content reminder(boolean linear) {
        return new WearConfirmationDialog.Content(this, new WearIcon(this, R.drawable.ic_clock, null),
                linear ? "十分钟后\n提醒你继续运动" : "提醒已设置", linear);
    }

    private View inlineAlert() {
        WearAlertDialog.Content page = new WearAlertDialog.Content(this,
                "结束预览？", "确认后返回对话框列表。", "返回列表");
        page.getConfirmButton().setOnClickListener(v -> navigator.pop());
        return page;
    }

    private void feedback(boolean success, String label) {
        present(new WearConfirmationDialog(this, success ? WearConfirmationDialog.Result.SUCCESS
                : WearConfirmationDialog.Result.FAILURE, label));
    }

    private View metric(String name, String value, String goal, int percent) {
        return metric(this, name, value, goal, percent);
    }

    private View metric(android.content.Context theme, String name, String value, String goal, int percent) {
        FrameLayout page = new FrameLayout(theme);
        int size = Math.round(getResources().getDisplayMetrics().widthPixels * .76f);
        WearProgress ring = new WearProgress(theme);
        ring.setProgress(percent);
        page.addView(ring, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        android.widget.LinearLayout text = new android.widget.LinearLayout(this);
        text.setOrientation(android.widget.LinearLayout.VERTICAL);
        text.setGravity(Gravity.CENTER);
        text.addView(label(name, 16));
        TextView number = label(value, 40);
        WearTheme.Font.NUMERAL.apply(number);
        number.setTextColor(WearTheme.color(this, dev.javawear.md3.R.color.wear_on_background));
        text.addView(number);
        TextView caption = label(goal, 13);
        caption.setTextColor(WearTheme.color(this, dev.javawear.md3.R.color.wear_on_surface_variant));
        text.addView(caption);
        page.addView(text, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        return page;
    }

    private View reveal() {
        WearScreen page = new WearScreen(this).header("向左滑动");
        for (String name : new String[]{"晨间散步", "户外跑步", "骑行", "泳池游泳", "瑜伽", "力量训练"}) {
            String key = "favorite_" + name;
            WearButton item = button(name, TONAL, v -> confirm("运动项目", name));
            SwipeToReveal row = new SwipeToReveal(this, item, "收藏", null);
            String pinned = "pin_" + name;
            Runnable refresh = () -> {
                boolean favorite = getPreferences(0).getBoolean(key, false);
                boolean pin = getPreferences(0).getBoolean(pinned, false);
                item.setSecondaryLabel(pin ? (favorite ? "常用 · 已收藏" : "常用")
                        : favorite ? "已收藏" : "左滑显示操作");
            };
            View.OnClickListener favorite = new View.OnClickListener() {
                @Override public void onClick(View view) {
                    boolean next = !getPreferences(0).getBoolean(key, false);
                    getPreferences(0).edit().putBoolean(key, next).apply();
                    row.setAction(next ? "取消" : "收藏", this);
                    refresh.run();
                }
            };
            View.OnClickListener pin = new View.OnClickListener() {
                @Override public void onClick(View view) {
                    boolean next = !getPreferences(0).getBoolean(pinned, false);
                    getPreferences(0).edit().putBoolean(pinned, next).apply();
                    row.setSecondaryAction(next ? "移除" : "常用", this);
                    refresh.run();
                }
            };
            row.setAction(getPreferences(0).getBoolean(key, false) ? "取消" : "收藏", favorite);
            row.setSecondaryAction(getPreferences(0).getBoolean(pinned, false) ? "移除" : "常用", pin);
            row.setUndoAction("撤销收藏变更", favorite);
            row.setSecondaryUndoAction("撤销常用变更", pin);
            row.setFullSwipeEnabled(true);
            refresh.run();
            page.add(row);
        }
        return page;
    }

    private View about() {
        return new WearScreen(this).header("关于")
                .add(new WearCard(this).setTitle("Wear Material3 Java")
                        .setBody("Java View 手表组件库").setSubtitle("v" + BuildConfig.VERSION_NAME + " · Apache 2.0"))
                .add(projectLink("项目主页", "GitHub · Greatgrap", ""))
                .add(projectLink("下载最新版本", "APK 与 AAR", "/releases/latest"))
                .add(projectLink("问题反馈", "GitHub Issues", "/issues"));
    }

    private WearButton projectLink(String title, String detail, String path) {
        String url = "https://github.com/Greatgrap/Wear-Material3-Java" + path;
        return button(title, TONAL, v -> {
            try {
                startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse(url)));
            } catch (android.content.ActivityNotFoundException | SecurityException unavailable) {
                android.content.ClipboardManager clipboard =
                        (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText(title, url));
                confirm("已复制链接", url);
            }
        }).setSecondaryLabel(detail);
    }

    private static void bindForecast(WearCard forecast, boolean expanded) {
        forecast.setBody(expanded ? "晴，18 至 25 °C\n午后有微风，适合户外散步。\n日落时间 18:35。"
                : "晴，18 至 25 °C").setSubtitle(expanded ? "收起预报" : "展开预报");
    }

    private View buttons(Bundle state) {
        WearScreen screen = new WearScreen(this).header("按钮与卡片");
        View.OnClickListener click = v -> confirm("已点击", ((WearButton) v).getContentDescription());
        String[] names = {"填充按钮", "色调按钮", "描边按钮", "文字按钮", "信息卡片"};
        WearButton.Variant[] styles = {FILLED, TONAL, OUTLINED, CHILD, CARD};
        for (int i = 0; i < styles.length; i++) {
            WearButton b = button(names[i], styles[i], click);
            b.setContentDescription(names[i]);
            if (styles[i] == CARD) b.setSecondaryLabel("右滑可返回上一页");
            screen.add(b);
        }
        screen.add(button("紧凑按钮", COMPACT, v -> feedback(true, "已点击")));
        android.widget.LinearLayout icons = new android.widget.LinearLayout(this);
        icons.setGravity(Gravity.CENTER);
        for (IconButton.Variant style : new IconButton.Variant[]{
                IconButton.Variant.FILLED, IconButton.Variant.TONAL, IconButton.Variant.OUTLINED}) {
            IconButton icon = new IconButton(this);
            icon.setSize(IconButton.Size.SMALL);
            icon.setInsetFocusRing(true);
            icon.setVariant(style);
            icon.setImageResource(R.drawable.ic_touch);
            icon.setContentDescription("点击");
            icon.setOnClickListener(v -> feedback(true, "已点击"));
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(dp(48), dp(48));
            lp.leftMargin = lp.rightMargin = dp(2);
            icons.addView(icon, lp);
        }
        screen.add(icons);
        WearButtonGroup actions = new WearButtonGroup(this);
        actions.setPadding(0, 0, 0, 0);
        String[] labels = {"−", "暂停", "+"};
        for (int i = 0; i < labels.length; i++) {
            WearTextButton action = new WearTextButton(this);
            action.setText(labels[i]);
            action.setVariant(i == 1 ? WearTextButton.Variant.FILLED : WearTextButton.Variant.TONAL);
            action.setShapeAnimationEnabled(false);
            action.setInsetFocusRing(true);
            action.setOnClickListener(v -> feedback(true, "已选择 " + action.getText()));
            actions.addButton(action, i == 1 ? 2 : 1, 48);
        }
        screen.subHeader("按压展开", R.drawable.ic_touch).add(actions);
        android.widget.LinearLayout letters = new android.widget.LinearLayout(this);
        letters.setGravity(Gravity.CENTER);
        WearTextButton.Variant[] variants = {WearTextButton.Variant.FILLED,
                WearTextButton.Variant.TONAL, WearTextButton.Variant.OUTLINED};
        for (int i = 0; i < variants.length; i++) {
            WearTextButton letter = new WearTextButton(this);
            letter.setSize(WearTextButton.Size.SMALL);
            letter.setText(String.valueOf((char) ('A' + i)));
            letter.setVariant(variants[i]);
            letter.setInsetFocusRing(true);
            letter.setOnClickListener(v -> feedback(true, "已选择 " + ((WearTextButton) v).getText()));
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(dp(48), dp(48));
            lp.leftMargin = lp.rightMargin = dp(2);
            letters.addView(letter, lp);
        }
        screen.subHeader("圆形文字按钮").add(letters);
        android.widget.LinearLayout toggles = new android.widget.LinearLayout(this);
        toggles.setGravity(Gravity.CENTER);
        String[] toggleLabels = {"音效", "闹钟", "振动"};
        for (int i = 0; i < toggleLabels.length; i++) {
            WearToggleButton toggle = new WearToggleButton(this);
            String key = "demo_toggle_" + i;
            toggle.setInsetFocusRing(true);
            toggle.setSize(WearToggleButton.Size.SMALL);
            toggle.setShape(WearToggleButton.Shape.values()[i]);
            if (i == 1) {
                toggle.setIcon(R.drawable.ic_clock);
                toggle.setContentDescription(toggleLabels[i]);
            } else toggle.setText(toggleLabels[i]);
            toggle.setChecked(getPreferences(0).getBoolean(key, i == 0));
            toggle.setOnCheckedChangeListener((v, checked) ->
                    getPreferences(0).edit().putBoolean(key, checked).apply());
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(dp(48), dp(48));
            lp.leftMargin = lp.rightMargin = dp(2);
            toggles.addView(toggle, lp);
        }
        screen.subHeader("圆形切换按钮").add(toggles);
        WearCard reminder = new WearCard(this).setAppName("日程").setTime("刚刚")
                .setAppIcon(dev.javawear.md3.R.drawable.wear_add)
                .setTitle("户外散步").setBody("下午 4 点，湖边公园");
        reminder.setOnClickListener(v -> feedback(true, "已添加日程"));
        WearCard activity = new WearCard(this).setTitle("每日活动").setTime("今天")
                .setBody("已完成 6,000 步").setSubtitle("目标 8,000 步").setOutlined(true);
        activity.setOnClickListener(v -> feedback(true, "已完成 75%"));
        screen.subHeader("卡片").add(reminder).add(activity);
        WearCard forecast = new WearCard(this).setTitle("明日天气")
                .setBodyAnimationEnabled(true);
        bindForecast(forecast, state.getBoolean("forecastExpanded"));
        forecast.setOnClickListener(v -> {
            boolean expanded = !state.getBoolean("forecastExpanded");
            state.putBoolean("forecastExpanded", expanded);
            bindForecast(forecast, expanded);
        });
        screen.add(forecast);
        WearButton disabled = button("不可用", FILLED, null);
        disabled.setEnabled(false);
        return screen.add(disabled);
    }

    private View selection() {
        WearScreen screen = new WearScreen(this).header("选择控件");
        screen.add(button("分区按钮", TONAL, v -> navigator.navigate("split"))
                .setSecondaryLabel("点文字查看，点右侧选择"));
        screen.add(preference("消息通知", SWITCH, true));
        screen.add(preference("振动提醒", CHECKBOX, false));
        screen.subHeader("提醒方式", R.drawable.ic_dialog);
        WearButton a = button("仅振动", RADIO, null);
        WearButton b = button("铃声与振动", RADIO, null);
        boolean sound = getPreferences(0).getBoolean("sound", false);
        a.setChecked(!sound);
        b.setChecked(sound);
        View.OnClickListener choose = v -> {
            a.setChecked(v == a);
            b.setChecked(v == b);
            getPreferences(0).edit().putBoolean("sound", v == b).apply();
        };
        a.setOnClickListener(choose);
        b.setOnClickListener(choose);
        return screen.add(a).add(b);
    }

    private WearSplitButton split(String title, String detail, WearButton.Variant type, boolean initial) {
        WearSplitButton row = new WearSplitButton(this).setVariant(type).setLabel(title)
                .setSecondaryLabel(detail);
        row.setControlDescription(title);
        row.setOnLabelClickListener(v -> confirm(title, detail));
        row.setChecked(initial);
        return row;
    }

    private View splitButtons() {
        WearScreen screen = new WearScreen(this).header("分区按钮");
        WearSplitButton alerts = split("活动提醒", "每小时提醒", SWITCH,
                getPreferences(0).getBoolean("hourly", true));
        alerts.setOnCheckedChangeListener((v, on) -> getPreferences(0).edit().putBoolean("hourly", on).apply());
        WearSplitButton quiet = split("夜间静音", "22:00 – 07:00", CHECKBOX,
                getPreferences(0).getBoolean("quiet", false));
        quiet.setOnCheckedChangeListener((v, on) -> getPreferences(0).edit().putBoolean("quiet", on).apply());
        boolean daily = getPreferences(0).getBoolean("daily", false);
        WearSplitButton weekdays = split("工作日", "周一至周五", RADIO, !daily);
        WearSplitButton all = split("每天", "含周末", RADIO, daily);
        WearSplitButton.OnCheckedChangeListener choose = (row, on) -> {
            if (!on) return;
            (row == all ? weekdays : all).setChecked(false);
            getPreferences(0).edit().putBoolean("daily", row == all).apply();
        };
        weekdays.setOnCheckedChangeListener(choose);
        all.setOnCheckedChangeListener(choose);
        WearSplitButton disabled = split("同步", "设备未连接", SWITCH, false);
        disabled.setEnabled(false);
        return screen.add(alerts).add(quiet).subHeader("重复", R.drawable.ic_clock).add(weekdays).add(all).add(disabled);
    }

    private WearButton preference(String label, WearButton.Variant kind, boolean initial) {
        WearButton b = button(label, kind, v -> getPreferences(0).edit()
                .putBoolean(label, ((WearButton) v).isChecked()).apply());
        b.setChecked(getPreferences(0).getBoolean(label, initial));
        return b;
    }

    private View progress(Bundle state) {
        WearScreen screen = new WearScreen(this);
        level = state.getInt("level", level);
        TextView title = screen.createHeader(getString(R.string.progress_label, level*10));
        screen.add(title);
        WearProgress circle = new WearProgress(this);
        WearProgress line = new WearProgress(this);
        WearProgress segmented = new WearProgress(this);
        segmented.setSegmentCount(8);
        WearProgress spinner = new WearProgress(this);
        spinner.setIndeterminate(true);
        WearProgress arc = new WearProgress(this);
        arc.setLoadingArc(true);
        arc.setIndeterminate(true);
        FrameLayout loading = new FrameLayout(this);
        loading.addView(arc, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        android.widget.LinearLayout status = new android.widget.LinearLayout(this);
        status.setOrientation(android.widget.LinearLayout.VERTICAL);
        status.setGravity(Gravity.CENTER);
        status.addView(spinner, dp(24), dp(24));
        TextView caption = label("加载中", 16);
        caption.setPadding(0, dp(12), 0, 0);
        status.addView(caption, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        loading.addView(status, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        circle.setProgress(level * 10);
        segmented.setProgress(level * 10);
        line.setProgress(level * 10);
        line.setCircular(false);
        WearSlider slider = new WearSlider(this);
        slider.setMax(10);
        slider.setTrackDraggable(true);
        slider.setContentDescription("调节进度");
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean user) {
                level = value;
                state.putInt("level", value);
                title.setText(getString(R.string.progress_label, level*10));
                circle.setProgress(level * 10);
                line.setProgress(level * 10);
                segmented.setProgress(level * 10);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        slider.setProgress(level);
        WearSlider stepped = new WearSlider(this);
        stepped.setMax(5);
        stepped.setShowMinimumSegment(true);
        stepped.setInsetFocusRing(true);
        stepped.setProgress(state.getInt("stepped", 3));
        stepped.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean user) {
                state.putInt("stepped", value);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        stepped.setContentDescription("分段滑块");
        WearSlider speed = new WearSlider(this);
        speed.setContentDescription("播放速度");
        speed.setValueRange(.5f, 2f, 5);
        speed.setValue(state.getFloat("speed", 1f));
        TextView speedLabel = screen.createHeader(getString(R.string.speed_label, speed.getValue()));
        speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int index, boolean user) {
                state.putFloat("speed", speed.getValue());
                speedLabel.setText(getString(R.string.speed_label, speed.getValue()));
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        WearProgress turns = new WearProgress(this);
        turns.setAngles(120, 60);
        turns.setAllowProgressOverflow(true);
        turns.setProgressFraction(state.getFloat("turns", .75f), false);
        WearProgress tasks = new WearProgress(this);
        boolean[] done = state.getBooleanArray("tasks");
        boolean[] completed = done == null ? new boolean[]{true, false, true, false, true, false} : done;
        tasks.setSegmentStates(completed);
        android.widget.LinearLayout preview = new android.widget.LinearLayout(this);
        preview.setOrientation(android.widget.LinearLayout.VERTICAL);
        preview.setGravity(Gravity.CENTER_HORIZONTAL);
        WearPlaceholder distance = new WearPlaceholder(this);
        WearPlaceholder duration = new WearPlaceholder(this);
        distance.addView(label("户外散步 · 3.2 公里", 15));
        duration.addView(label("用时 42 分钟", 13));
        preview.addView(distance, -2, -2);
        android.widget.LinearLayout.LayoutParams second = new android.widget.LinearLayout.LayoutParams(-2, -2);
        second.topMargin = dp(5);
        second.bottomMargin = dp(6);
        preview.addView(duration, second);
        boolean pending = state.getBoolean("placeholder", true);
        distance.setLoading(pending);
        duration.setLoading(pending);
        WearButton toggle = button(pending ? "显示内容" : "重新加载", TONAL, v -> {
            boolean next = !distance.isLoading();
            state.putBoolean("placeholder", next);
            distance.setLoading(next);
            duration.setLoading(next);
            ((WearButton) v).setLabel(next ? "显示内容" : "重新加载");
        });
        return screen.add(circle).add(slider).add(line)
                .subHeader("加载占位").add(preview).add(toggle)
                .subHeader("分段滑块", R.drawable.ic_tune).add(stepped)
                .add(speedLabel).add(speed).subHeader("分段进度").add(segmented)
                .subHeader("跨圈进度").add(turns)
                .add(button("75% ↔ 220%", TONAL, v -> {
                    float next = turns.getProgressFraction() > 1 ? .75f : 2.2f;
                    state.putFloat("turns", next);
                    turns.setProgressFraction(next);
                }))
                .subHeader("独立分段").add(tasks)
                .add(button("切换第二段", TONAL, v -> {
                    completed[1] = !completed[1];
                    state.putBooleanArray("tasks", completed);
                    tasks.setSegmentStates(completed);
                })).add(loading)
                .setEdgeButton(edge("保存", v -> {
            getPreferences(0).edit().putInt("level", level).apply();
            feedback(true, "已保存 " + level*10 + "%");
        }));
    }

    private View animatedText(Bundle state) {
        WearScreen screen = new WearScreen(this).header("字体动画");
        WearAnimatedText sample = new WearAnimatedText(this);
        sample.setText("08:31");
        sample.setFontRange(24, 46, 250, 850, 78, 118);
        sample.setTextColor(WearTheme.color(this, dev.javawear.md3.R.color.wear_primary));
        sample.setPadding(0, dp(4), 0, dp(4));
        WearSlider slider = new WearSlider(this);
        slider.setMax(100);
        slider.setTrackDraggable(true);
        slider.setProgressAnimationEnabled(false);
        slider.setContentDescription("字体动画进度");
        slider.setProgress(state.getInt("fontProgress", 50));
        sample.setProgressFraction(slider.getProgress() / 100f);
        android.animation.ValueAnimator preview = new android.animation.ValueAnimator();
        preview.addUpdateListener(a -> slider.setProgress((int) a.getAnimatedValue()));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean user) {
                if (user) preview.cancel();
                sample.setProgressFraction(value / 100f);
                state.putInt("fontProgress", value);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { preview.cancel(); }
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        screen.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) { preview.cancel(); }
        });
        return screen.add(sample).add(slider).add(button("播放动画", TONAL, v -> {
            preview.cancel();
            if (sample.isMotionReduced()) {
                slider.setProgress(100);
                return;
            }
            preview.setIntValues(0, 100, 0);
            preview.setDuration(2400);
            preview.start();
        }));
    }

    private View longList(Bundle state) {
        WearPullToRefresh screen = new WearPullToRefresh(this);
        class Rows extends BaseAdapter implements Runnable, View.OnClickListener {
            @Override public void onClick(View row) {
                int position = screen.getList().getPositionForView(row) - screen.getList().getHeaderViewsCount();
                if (position == 0) refresh();
                else if (position > 0 && position < getCount()) confirm("已选择", getItem(position));
            }
            void refresh() {
                if (screen.isRefreshing()) return;
                screen.setRefreshing(true);
                notifyDataSetChanged();
                screen.postDelayed(this, 1500);
            }
            @Override public void run() {
                state.putInt("refreshCount", state.getInt("refreshCount") + 1);
                screen.setRefreshing(false);
                notifyDataSetChanged();
            }
            @Override public int getCount() { return 1000; }
            @Override public String getItem(int i) { return "项目 " + (i+1); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View old, ViewGroup parent) {
                WearButton row = old == null ? WearButton.create(MainActivity.this, TONAL) : (WearButton) old;
                if (old == null) row.setOnClickListener(this);
                row.setLabel(getItem(i));
                if (i == 0) {
                    int count = state.getInt("refreshCount");
                    row.setSecondaryLabel(screen.isRefreshing() ? "正在刷新…" :
                            count == 0 ? "下拉或点按刷新" : "已刷新 " + count + " 次 · 点按刷新");
                } else row.setSecondaryLabel(null);
                return row;
            }
        }
        Rows rows = new Rows();
        screen.setAdapter(rows);
        screen.getList().setScrollPercentageEnabled(true);
        screen.setOnRefreshListener(rows::refresh);
        screen.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) {
                v.removeCallbacks(rows);
                screen.setRefreshing(false);
            }
        });
        return screen;
    }

    private View picker(Bundle state) {
        FrameLayout page = new FrameLayout(this);
        page.setBackgroundColor(WearTheme.color(this, dev.javawear.md3.R.color.wear_background));
        WearPicker picker = new WearPicker(this);
        picker.setRange(1, 60);
        picker.setRepeatOptions(true);
        picker.setValue(state.getInt("minutes", getPreferences(0).getInt("minutes", 15)));
        picker.setOnValueChangedListener(value -> state.putInt("minutes", value));
        FrameLayout.LayoutParams bounds = new FrameLayout.LayoutParams(-1, -1);
        bounds.topMargin = dp(40);
        bounds.bottomMargin = dp(62);
        page.addView(picker, bounds);
        TextView label = label("计时 · 分钟", 16);
        page.addView(label, new FrameLayout.LayoutParams(-1, dp(44), Gravity.TOP));
        page.addView(edge("确定", v -> {
            getPreferences(0).edit().putInt("minutes", picker.getValue()).apply();
            navigator.pop();
        }), new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        return page;
    }

    private View stepper() {
        WearStepper stepper = new WearStepper(this);
        stepper.setRange(0, 20);
        stepper.setValue(getPreferences(0).getInt("count", 5));
        WearLevelIndicator indicator = new WearLevelIndicator(this);
        stepper.setLevelIndicator(indicator);
        stepper.setListener(n -> getPreferences(0).edit().putInt("count", n).apply());
        FrameLayout page = new FrameLayout(this);
        page.addView(stepper, -1, -1);
        page.addView(indicator, -1, -1);
        return page;
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private TextView label(CharSequence text, int size) {
        TextView t = new TextView(this);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(WearTheme.color(this, dev.javawear.md3.R.color.wear_primary));
        WearTheme.Font.LABEL.apply(t);
        t.setTextSize(size);
        t.setText(text);
        return t;
    }

    private EdgeButton edge(String text, View.OnClickListener click) {
        EdgeButton b = new EdgeButton(this);
        b.setInsetFocusRing(true);
        b.setText(text);
        b.setOnClickListener(click);
        return b;
    }

    private void confirm(String title, CharSequence message) {
        Bundle args = new Bundle();
        args.putString("title", title);
        args.putCharSequence("message", message);
        navigator.navigate("confirmation", args);
    }

    private View confirmation(Bundle state) {
        String title = state.getString("title");
        CharSequence message = state.getCharSequence("message");
        ConfirmationScreen page = new ConfirmationScreen(this);
        page.setTitle(title);
        page.setMessage("✓\n" + message);
        page.setAction("完成", v -> navigator.pop());
        return page;
    }

    @android.annotation.SuppressLint("GestureBackNavigation") // API 23–32 fallback
    @Override public void onBackPressed() {
        if (!navigator.pop()) super.onBackPressed();
    }
}
