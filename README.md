# Wear Material3 Java

[![Android build](https://github.com/Greatgrap/Wear-Material3-Java/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/Greatgrap/Wear-Material3-Java/actions/workflows/android.yml)
[![Release](https://img.shields.io/github/v/release/Greatgrap/Wear-Material3-Java)](https://github.com/Greatgrap/Wear-Material3-Java/releases/latest)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

[下载 AAR](https://github.com/Greatgrap/Wear-Material3-Java/releases/latest/download/Wear-Material3-Java.aar) · [下载签名演示 APK](https://github.com/Greatgrap/Wear-Material3-Java/releases/latest/download/Wear-Material3-Java-demo.apk) · [235 组视觉对照](docs/comparison.md) · [快速接入](#在自己的应用中使用)

面向 Android 4.0（API 14）及以上的 Java View 组件库。参考 AndroidX Wear Compose Material 3 的默认设计令牌，适配圆屏与方屏。应用运行时只依赖 Android SDK。示例为中文组件展示，开关、计时分钟等只保存示例偏好，不操作系统设置。

<img src="docs/screenshots/home-010.png" width="210" alt="圆屏首页"> <img src="docs/screenshots/metric.png" width="210" alt="分页数字"> <img src="docs/screenshots/wheel.png" width="210" alt="循环滚轮测试布局">

## 0.37.0 独立滚动条

高屏手机上，示例按窗口高度生成至少两屏编号内容，使用不透明背景并可从底部返回顶部。视口高度超过宽度 1.4 倍时，首页直接打开这个示例，避免两页叠加。手表常用比例保留进场动画。独立示例与脚手架共用表冠处理，反向开关仅改变滑块方向。

[问题复现与滚动条源码对比](docs/scroll-indicator.md) · [官方源码入口清单](docs/source-inventory.md) · [功能覆盖和限制](docs/coverage.md)

## 0.36.0 滑动返回和侧滑操作

右滑返回支持双指换手。页面滚动后，导航按控件当前的位置判断手势归属，左侧 12% 区域继续保留给返回。侧滑操作行在弹簧回弹中再次拖动时保留拉伸距离。开启减少动态效果后，侧滑松手立即归位，撤销操作直接显示。

## 0.35.0 动态底部按钮

四档按钮分别限制为 1、2、2、3 行，超长文字末尾显示省略号。透明角落的触摸可传给下层列表。按钮在按压过程中收起至不可操作时，本次点击取消。键盘和方向键导航可启用沿按钮轮廓绘制的焦点环。

[7 组底部按钮对照](docs/visual-report.md)的 RGB 平均绝对误差由 1.642 降至 1.500，5 组改善，2 组不变。其余 228 组参考图对照结果与 0.34.0 相同。

## 0.34.0 选择器排版

日期、时间和时长滚轮将行距与文字缩放分开计算。API 28 起，数字、月份、时段和冒号共用测得的文字基线。旧系统继续使用字体回退和字形居中校正。

与 0.33.0 使用同一批官方参考图对比，33 组选择器的 RGB 平均绝对误差从 1.742 降到 1.011，另外 202 组逐像素不变。详见[逐图统计](docs/visual-report.md)和[选择器对照](docs/comparison.md#日期时间和时长的补充对照)。

## 0.33.0 滑动和空闲反馈

双指接替翻页或侧滑时保留已拖动的距离。拖住页面或滚动内容时保持指示器可见，结束并静止两秒后再隐藏。开启减少动态效果时分页直接就位。演示页采用 35% 的慢拖翻页阈值，已有应用保留 50% 默认值，可调用 `pager.setSnapPositionalThreshold(.35f)` 调整。

[分项对比报告](docs/visual-report.md)按 48 组上游组件列出 235 张参考图的误差和覆盖缺口。[交互核对记录](docs/coverage.md#0330-交互核对)列出了源码依据、测试入口和还需真机核验的部分。

## 0.32.0 启动、滚动与页面恢复

首页按需创建和复用菜单项，同一窗口的组件共享系统「减少动态效果」监听器。隐藏页面的时钟停止接收分钟广播。数字动画直接绘制数字、冒号和小数点，混排文字保留 Android 文本布局。日期滚轮复用文字边界与颜色，减少动态效果开启时松手直接对齐。

命名路由保存当前页码以及每个分页下的 `WearScreenScaffold` 滚动偏移和 `WearScreen` 列表状态。分页内容按索引恢复，需要保持页面顺序一致。演示应用还会恢复独立滚动条的方向和位置，以及右滑示例是否已经关闭。销毁 Activity 时清理演示弹窗。

在 API 30 圆屏模拟器上，首页启动后进程内 View 数量从 119 降至 45。动态底部按钮页的系统减弱动画监听器从 9 个降至 1 个。[审查方法、测量结果与限制](docs/audit-032.md)

## 0.31.0 主题、文字与页面布局

<img src="docs/screenshots/arc031.png" width="210" alt="上弧分段颜色和下弧目标文字"> <img src="docs/screenshots/pages031.png" width="210" alt="分页概览和共享时钟"> <img src="docs/screenshots/edge031.png" width="210" alt="分时记录和动态底部操作">

演示应用的「导航与手势 → 主题与布局」包含局部主题、步数圆环、分时记录与双层右滑关闭。数据仅供预览。按[功能清单](docs/coverage.md)的统计口径，48 组均有 Java 入口。清单末尾列出了与官方实现的差异和未验证场景。

### 局部主题与文字

在创建对应的 View 时传入局部 Context。子主题沿用未覆盖的值。同一 Activity 中的其他页面保留原有样式。

```java
WearTheme.Scope theme = new WearTheme.Scope(this)
        .colorOverride(dev.javawear.md3.R.color.wear_primary, 0xff91edcf)
        .textStyle(WearText.Style.TITLE_MEDIUM)
        .cornerLarge(20);
WearText title = new WearText(theme);
title.setText("分时记录");
title.setLineLimit(2, true);

WearCurvedText arc = new WearCurvedText(theme);
arc.setAnchorDegrees(90);
arc.setClockwise(false);
arc.setMaxSweepDegrees(WearCurvedText.STATIC_SWEEP);
arc.setText("距离目标还差 1,580 步");
```

弧形文字铺满父容器。角度从三点钟方向顺时针计算，顶部为 −90°，底部为 90°。默认最大角度 70°，静态内容可设 120°。传入带 `ForegroundColorSpan` 的 `SpannableString` 可分段设色，修改后重新调用 `setText`。

### 共享时钟与滚动页面

```java
WearAppScaffold app = new WearAppScaffold(theme);
WearPagerScaffold pages = new WearPagerScaffold(theme);
WearScreenScaffold detail = new WearScreenScaffold(theme);
detail.setContent(title);
pages.getPager().addPage(arc).addPage(detail);
app.setContent(pages);
setContentView(app);
```

- `WearAppScaffold` 跟踪导航器和分页器的当前页面。滚动时隐藏时钟，停止约两秒后恢复。已有 `WearScreen` 保留自己的时钟。
- `WearScreenScaffold` 默认使用原生 ScrollView。通过 `setEdgeButton` 添加动态底部操作，`setContentPadding` 和 `setEdgeSpacingPx` 接收像素。自带滚动容器的页面可用 `setScrollable(false)` 关闭外层滚动。固定模式下无需滚动就可看到底部操作。
- `WearPagerScaffold` 默认空闲时淡出页码。通过 `setAutoHide(false)` 保持常显，用 `getPager().setVertical(true)` 切换到纵向分页。
- `WearSwipeToDismissBox` 用 `setLayers(background, foreground)` 安装两层 View。手势完成后移除前景并调用 `setOnDismissed` 注册的回调，滑动取消时保留前景。可用 `setSwipeEnabled(false)` 禁止用户滑动，或用 `dismiss()` 主动关闭。

## 0.30.0 对话框、确认动画与图标

<img src="docs/screenshots/connection030.png" width="210" alt="手机未连接"> <img src="docs/screenshots/curved030.png" width="210" alt="弧形确认"> <img src="docs/screenshots/linear030.png" width="210" alt="多行确认">

进入「对话框」可预览成功、通用错误、连接失败、弧形和多行确认。原有 `Result.FAILURE` 保留通用错误图标，连接中断使用 `Result.CONNECTION_FAILURE`。运动提醒只演示界面，不会创建定时任务。自定义确认图标使用 `WearIcon`，下例的最后一个参数为 `true` 时正文最多三行，传 `false` 时使用圆屏弧形短标签，方屏在底部横排。

```java
WearIcon icon = new WearIcon(this, R.drawable.ic_clock, null);
WearConfirmationDialog.Content result = new WearConfirmationDialog.Content(
        this, icon, "将在十分钟后提醒你继续运动", true);
new WearConfirmationDialog(result).setDurationMillis(4000).show();
```

- `WearConfirmationDialog.Content` 也可以直接添加到页面。独立内容由宿主控制退出。可用 `setColors(icon, container, text)` 自定义三种颜色。
- `new WearDialog(this, view).show()` 打开全屏窗口，调用 `setCancelable(false)` 可禁止返回键和右滑取消。单独嵌入 `WearAlertDialog.Content` 时，应用通过 `getConfirmButton()` 和 `getDismissButton()` 绑定事件。单个底部操作模式下后者返回 `null`。
- `WearIcon` 继承 `ImageView`，无固有尺寸时默认 24dp。使用 `setTintColor()` 着色或 `clearColorFilter()` 恢复原色。纯装饰图标描述可传 `null`，有独立含义的图标应给出文字说明。旧系统请提供能被对应 Android 版本加载的资源。

## 0.29.0 独立滚动条、页码与步进器刻度

<img src="docs/screenshots/scroll029.png" width="210" alt="正常滚动方向"> <img src="docs/screenshots/reverse029.png" width="210" alt="反向显示，滑块起点位于底部">

演示应用的「导航与手势 → 独立滚动条」展示原生 `ScrollView`。切换「反向显示」可调换滑块起点。将指示器作为同一 `FrameLayout` 的最后一个子控件，宽高均设为 `match_parent`，避免被内容遮住。

```java
WearScrollIndicator bar = new WearScrollIndicator(context);
scrollView.setVerticalScrollBarEnabled(false);
root.addView(bar, -1, -1);
bar.bind(scrollView);
```

- 独立滚动条在内容超过一屏时常显。API 26 起，页面可在 `dispatchGenericMotionEvent` 中先调用 `bar.handleRotaryEvent(event)`，返回 true 时直接消费事件，避免重复滚动。每次绘制前读取位置，不占用滚动监听器。调用 `bar.bind(null)` 解除绑定。自定义容器可用 `bar.setScroll(position, fraction)` 切换到手动模式，分别传入已滚动距离占可滚动距离的比例、可见高度占内容高度的比例。两项都在 0 到 1 之间。内置滚动条仍会自动淡出。
- 在分页器上层放置 `WearPageIndicator dots`，调用 `pager.setPageIndicator(dots)` 同步方向和拖动进度，传入 `null` 恢复内置页码。独立使用时，`dots.setPages(8, 1.5f)` 表示共八页、滑到第二和第三页之间。`setVertical(true)` 将页码放到侧边。页码与滚动条都支持 `setColors(...)` 设置 ARGB 颜色。
- 在步进器上层放置 `WearLevelIndicator gauge`，调用 `stepper.setLevelIndicator(gauge)` 同步数值、范围和启用状态。传入 `null` 停止同步，保留刻度的最后状态。应用仍可单独设置数值监听器。

## 0.28.0 单手手势提示

<img src="docs/screenshots/gesture-click028.png" width="210" alt="双捏确认"> <img src="docs/screenshots/gesture-page028.png" width="210" alt="横向翻页提示"> <img src="docs/screenshots/gesture-scroll028.png" width="210" alt="滚动条提示">

「导航与手势 → 单手手势」可预览双捏确认、转腕关闭、横纵翻页和滚动列表。切换「佩戴在右手」后重播，手形会左右镜像。触摸列表或分页器、转动表冠时，提示会让出位置。播放滚动提示只改变滑块的绘制位置，列表内容保持原位。

```java
WearGestureIndicator hint = button.getGestureIndicator();
hint.setRightWrist(false);
hint.show(WearGestureIndicator.Action.PRIMARY); // 双捏
// 关闭操作可用 WearGestureIndicator.Action.DISMISS
```

`WearPager` 和 `WearList` 同样提供 `getGestureIndicator()`。可在页面挂载前调用 `show()`，重复调用从头播放，`cancel()` 立即结束。按钮支持 `setCompact(true)` 缩小手形。系统减少动态效果或显式设置 `hint.setReduceMotion(true)` 时显示静态提示。应用负责决定何时提示和执行动作，库没有接入系统手势识别或厂商动画资源。详见[功能覆盖清单](docs/coverage.md)。

## 0.27.0 手机接续提示与字体动画

<img src="docs/screenshots/phone-027.png" width="210" alt="手机接续提示和环形计时"> <img src="docs/screenshots/animated-text-027.png" width="210" alt="在滑块上预览字号、字重与字宽变化">

「对话框 → 请查看手机」演示 `WearOpenOnPhoneDialog`。默认显示 4 秒，可右滑或按返回键关闭。API 29 起按系统无障碍建议延长显示时间。弹窗只负责提示，宿主应用自行发起手机端操作。需要嵌入页面时可使用 `WearOpenOnPhoneDialog.Content`，由页面控制退出。

```java
new WearOpenOnPhoneDialog(context).setDurationMillis(4000).show();
```

「列表与显示 → 字体动画」支持拖动滑块和往返播放。单行文字以两个端点的较大宽高预留空间，默认居中。开启减少动态效果后直接显示结束字形。

```java
WearAnimatedText sample = new WearAnimatedText(context);
sample.setText("08:31");
sample.setFontRange(24, 46, 250, 850, 78, 118);
sample.setProgressFraction(.5f);
```

`setFontRange` 依次接收起止字号（sp）、字重（100–1000）、字宽（25–151）。API 26 起使用内置可变字体，未收录的字符由系统字体回退，字重及字宽可能不变。API 14–25 使用字号、水平缩放和常规／粗体近似显示。用动画逐帧设置滑块进度时，可调用 `WearSlider.setProgressAnimationEnabled(false)` 避免重复过渡。

[功能覆盖清单](docs/coverage.md) · [测试范围与限制](docs/comparison.md#手机接续与字体动画)

## 0.26.0 下拉刷新

在首页「列表与显示 → 长列表」回到顶部，下拉并松手，或点按首行。演示应用模拟 1.5 秒的本地刷新，完成后显示累计次数，不请求网络。

<img src="docs/screenshots/refresh-active.png" width="210" alt="长列表刷新中"> <img src="docs/screenshots/refresh-done.png" width="210" alt="首行显示刷新次数">

`WearPullToRefresh` 继承 `WearScreen`，支持原有的 `add`、`setAdapter` 和 `getList`。回调内调用 `setRefreshing(true)` 接受刷新，完成或失败后在主线程调用 `setRefreshing(false)`。直接切换状态不会触发回调。

```java
WearPullToRefresh screen = new WearPullToRefresh(context);
screen.setAdapter(adapter);
screen.setOnRefreshListener(() -> {
    screen.setRefreshing(true);
    // 此处用延时模拟异步任务
    screen.postDelayed(() -> screen.setRefreshing(false), 1500);
});
```

默认阈值为 34dp，扣除触摸容差后手指需下拉超过约 68dp，松手才触发。可用 `setThresholdDp` 调整，用 `getDistanceFraction()` 读取当前比例。超过阈值后继续下拉会逐渐增加阻力。此实现面向内置列表，未支持任意嵌套滚动内容或自定义指示器插槽。

## 0.25.0 加载占位与扫光

在「滑块与进度 → 加载占位」中点按「显示内容」和「重新加载」，可以反复切换状态。演示数据保存在本地，无需联网。

<img src="docs/screenshots/placeholder-loading.png" width="210" alt="扫光经过两行占位"> <img src="docs/screenshots/placeholder-ready.png" width="210" alt="显示散步距离和用时">

`WearPlaceholder` 默认处于加载状态。每个图标或文本区域用一个容器包裹，同一窗口中的占位共享扫光时序。子视图在加载期间参与测量，建议提供接近最终尺寸的示例文字或明确的宽高。

```java
WearPlaceholder slot = new WearPlaceholder(context);
TextView distance = new TextView(context);
distance.setText("0.0 公里");
slot.addView(distance, -2, -2);
// 将 slot 加入布局，数据到达后在主线程更新
distance.setText("3.2 公里");
slot.setLoading(false);
```

用 `setLoading(true)` 重新加载，`setCornerRadiusDp(0)` 改为直角，`setShimmerEnabled(false)` 仅关闭扫光。开启系统减少动态效果或调用 `setReduceMotion(true)` 后，直接切换静态占位和内容。等待时不会触发子控件的点击操作。

[功能覆盖清单](docs/coverage.md) · [验证范围](docs/comparison.md#加载占位)

## 0.24.1 逐行展开标签

[功能覆盖清单](docs/coverage.md) 按 48 组上游功能列出对应组件和剩余缺口。

在「按钮与卡片」底部点按「明日天气」展开或收起预报。卡片默认立即更新。开启正文动画后，文字换行会改变卡片高度，新增行在露出一半后逐渐显现。系统开启减少动态效果时直接显示结果。

<img src="docs/screenshots/forecast240.png" width="210" alt="展开后的天气卡片">

```java
WearCard card = new WearCard(context).setTitle("明日天气")
        .setBodyAnimationEnabled(true).setBody("晴，18 至 25 °C");
card.setOnClickListener(v -> {
    v.setSelected(!v.isSelected());
    card.setBody(v.isSelected() ? "晴，18 至 25 °C\n午后有微风" : "晴，18 至 25 °C");
});
```

也可以单独使用 `WearExpandingLabel`。设定稳定的宽度和 `wrap_content` 高度，通过 `setText` 更新。首次布局、宽度变化和固定高度不播放展开动画。

## 0.23.3 滚动条与选择控件

- 列表和长消息弹窗的滚动条直接跟随当前画面的滚动位置，停止后仍会淡出。修复快速滑动或反向滑动时滑块滞后的问题。
- 校准整行开关和分区开关的轨道位置、选择控件的文字起点及从右向左排列的标签。没有点击操作的分区文字不再单独占用键盘焦点。
- 修复先设置选中状态、再切换为选择控件时标记与状态不一致的问题。

### 0.23.2 列表、弹窗和选择器

<img src="docs/screenshots/home-idle-023.png" width="200" alt="停止滚动后显示时钟"> <img src="docs/screenshots/picker-values-023.png" width="200" alt="选择器菜单中的已保存值"> <img src="docs/screenshots/alert-scroll-023.png" width="200" alt="长消息滚动到底部">

- 列表主标题和分组标题分别采用 18sp 和 16sp 行高。调整文字起点时保持图标位置不变，改善多行和从右向左布局的对齐。
- 修复 Android 4.x 成功提示可能缺少勾号的问题。[查看 Android 4.4 实测截图](docs/comparison.md#android-44-成功提示)
- 首页按导航与手势、操作与选择、列表与显示分组。顶部时钟随列表缩小、淡出。滚动停止两秒后，已经隐藏或大部分移出的时钟会重新出现。应用可以给 `getList()` 设置自己的滚动监听器，时钟和底部按钮仍会跟随列表。
- 「日期与时间」的七个入口分别记住最后确认的值。直接返回保留原值。第一次进入「限时训练」仍从 00:00 开始，演示范围外的值如何在滚动后修正。时间、日期和时长只保存在演示应用中。
- 长消息弹窗支持触摸和 API 26 以上的旋转表冠。圆屏使用弧形滚动指示器，方屏使用直线。底部按钮文字淡入不足一半时不接受点击。
- 滚轮向无障碍服务提供实际选项总数和当前值。API 16 起可逐项向前或向后调节。对非活动列执行点击可切列，对活动列执行点击可前进。

[交互检查和验证范围](docs/comparison.md#列表时钟弹窗与选择器)

## 0.22.0 列表标题和分组标题

<img src="docs/screenshots/list-headers-round.png" width="210" alt="圆屏列表中的分组标题"> <img src="docs/screenshots/list-headers-android-4.4.png" width="210" alt="Android 4.4 方屏分组标题">

打开「按钮与卡片」，向下滚动到「按压展开」。页面标题居中，分组标题靠起始边排列，可带 24dp 图标。两种标题都最多显示三行，超长时在末尾显示省略号。API 17 起图标可随布局方向换边，API 28 起标记为无障碍标题。

```java
WearScreen screen = new WearScreen(context)
        .header("设置")
        .subHeader("提醒方式", R.drawable.ic_clock)
        .add(reminderButton)
        .subHeader("重复")
        .add(repeatButton);
```

自定义适配器可直接使用 `new WearListHeader(context).setSubHeader(true)`，通过 `setText()` 更新文字，`setIcon(0)` 清除图标及间隔。原有 `createHeader()` 仍返回 `TextView`。查看 [7 组标题对照](docs/comparison.md#列表标题)。

## 0.21.1 滚轮多指误触修复

时间、日期和时长选择器在一次手势中只跟随最先按下的手指。如果另一根手指仍在屏幕上，第一指离开时滚轮会停止并对齐，不会把滑动交给另一根手指，也不会触发点按前进。全部松开后可立即开始下一次操作。

[滚轮跨界与切列测试](docs/comparison.md#滚轮跨界与切列)

## 0.21.0 圆形切换按钮

<img src="docs/screenshots/toggles-android-4.4.png" width="210" alt="Android 4.4 圆形切换按钮"> <img src="docs/screenshots/cards-android-4.4.png" width="210" alt="Android 4.4 卡片内边距修复后">

打开「按钮与卡片 → 圆形切换按钮」。从左到右依次为固定圆形、按压时改变圆角、选中后保持圆角矩形。示例会记住三项选择。它们仅演示交互，不修改系统音效、闹钟和振动。

```java
WearToggleButton toggle = new WearToggleButton(context);
toggle.setText("振动");
toggle.setShape(WearToggleButton.Shape.VARIANT);
toggle.setInsetFocusRing(true);
toggle.setChecked(true);
toggle.setOnCheckedChangeListener((button, checked) -> {
    // 在此保存选择
});
```

用 `setIcon(R.drawable.ic_clock)` 切换为图标，需另设 `setContentDescription("闹钟")`。传入 `setIcon(0)` 可重新显示文字。容器直径为 48、52、60、72dp，默认 52dp。设置稳定的 View ID 后，可通过 Android 视图层级保存和恢复选中状态。

[焦点和按压对照](docs/comparison.md#圆形切换按钮) · 本版也修正了旧版 Android 上卡片内边距被背景覆盖的问题。

## 0.20.0 支持 Android 4.0，新增 WearCard

<img src="docs/screenshots/android-4.0.png" width="210" alt="Android 4.0.2 首页"> <img src="docs/screenshots/android-4.4.png" width="210" alt="Android 4.4.2 首页">

组件库和演示 APK 的最低版本均为 API 14。示例仍以 API 36 为目标。旧系统会使用相应的兼容实现。

- API 14–16 按从左到右排列。API 23 以下采用方屏布局。
- API 21 以下使用按压着色、系统字体和构建时生成的位图图标。息屏预览可手动切换。
- `TimeText` 改为继承 `TextView`，按分钟刷新，保留 12/24 小时格式及时区设置。升级时请重新编译，原先把它当作 `TextClock` 使用的代码需调整类型。

打开「按钮与卡片 → 卡片」，可试用带应用信息的日程卡片和带副标题的描边卡片。[查看 26 组卡片对照](docs/comparison.md#卡片)。

```java
WearCard card = new WearCard(context)
        .setAppName("日程").setTime("刚刚")
        .setTitle("户外散步").setBody("下午 4 点，湖边公园");
screen.add(card);
```

## 0.19.0 按钮组

<img src="docs/screenshots/button-group-rest.png" width="210" alt="静止按钮组"> <img src="docs/screenshots/button-group-pressed.png" width="210" alt="按住中间按钮">

[布局与交互测试](docs/comparison.md#按钮组)

打开「按钮与卡片 → 按压展开」。按住中间按钮时，两侧对称收窄，中心位置保持不变。按住最左或最右按钮时，只有相邻按钮让出空间。快速点按也会显示展开和回弹。

```java
WearButtonGroup group = new WearButtonGroup(context);
// WearScreen 列表已经提供屏幕两侧的留白
group.setPadding(0, 0, 0, 0);
for (String label : new String[]{"−", "暂停", "+"}) {
    WearTextButton action = new WearTextButton(context);
    action.setText(label);
    action.setVariant(WearTextButton.Variant.TONAL);
    action.setShapeAnimationEnabled(false);
    group.addButton(action, "暂停".equals(label) ? 2 : 1, 48);
}
```

- `addButton(view, weight, minWidthDp)` 按权重分配宽度，初始最小宽度默认 48dp。宽度不足时按权重缩小。权重为 0 的按钮在空间充足时保留最小宽度。
- 全屏使用时，默认左右各留屏宽的 5.2%。`setSpacingDp` 设定间距，默认 4dp。`setExpansionWidthDp` 设定按压展开量，默认 24dp。
- XML 中组容器使用 `app:wearGroupSpacing`、`app:wearGroupExpansion`。子项使用 `android:layout_weight` 和 `app:wearGroupMinWidth`。每个子项保留自己的点击处理和无障碍语义。
- 系统减少动态效果或 `group.setReduceMotion(true)` 会关闭宽度动画。子按钮自己的圆角动画可单独设置。

## 0.18.0 圆形按钮

在演示应用中打开「按钮与卡片」，滚动到底部可以试用圆形文字按钮。默认直径 52dp，另有 48dp 和 60dp 两档。图标按钮的特小尺寸保留 48dp 点击区域，内部圆面为 32dp。

<img src="docs/screenshots/round-buttons.png" width="210" alt="圆形文字和图标按钮">

```java
WearTextButton action = new WearTextButton(context);
action.setText("A");
action.setVariant(WearTextButton.Variant.TONAL);
action.setInsetFocusRing(true);

IconButton icon = new IconButton(context);
icon.setImageResource(android.R.drawable.ic_media_next);
icon.setContentDescription("下一页");
icon.setSize(IconButton.Size.EXTRA_SMALL);
icon.setInsetFocusRing(true);
```

两类按钮支持填充、色调、描边、透明和另一种填充配色。调用 `setReduceMotion(true)` 可直接切换按压形状，`setShapeAnimationEnabled(false)` 保持圆形。焦点环在控件获得焦点时显示。[查看对照图](docs/comparison.md#按钮补充对照)。

从旧版升级时，将本地 AAR 替换为 `Wear-Material3-Java.aar` 并更新文件依赖。Java 包名仍为 `dev.javawear.md3`，示例应用 ID 仍为 `dev.javawear.demo`。

## 0.17.0 选择控件

开关的勾随滑块缩放，复选框的勾在选中时旋转绘入，取消时反向收起。两类按钮均响应系统减少动态效果设置，也可以调用 `setReduceMotion(true)`。为整行选择按钮设置唯一的 View ID 后，Android 可以自动恢复选中状态。

## 进度指示器

0.16.0 在「滑块与进度」页增加了跨圈进度与独立分段。点击百分比按钮可在 75% 和 220% 之间往返，动画中再次点击会从当前画面反向。系统或控件开启减少动态效果时直接显示目标值。

```java
WearProgress ring = new WearProgress(context);
ring.setAngles(120, 60);              // 从三点钟方向顺时针量角，保留底部 60° 开口
ring.setAllowProgressOverflow(true);
ring.setProgressFraction(1.2f);       // 第二圈的 20%
ring.setProgressFraction(2f, false);  // 两整圈，立即显示满环

WearProgress tasks = new WearProgress(context);
tasks.setSegmentStates(true, false, true, false, true, false);
tasks.setSegmentCount(6);             // 切回连续进度
tasks.setProgress(50);
```

- `getProgressFraction()` 返回设定的非负比例，`getProgress()` 返回当前圈在原生整数范围中的位置。直线和未开启跨圈的圆环在 100% 封顶。
- `setStrokeWidthDp`、`setGapSizeDp` 可调整描边与间隙。`setColors` 与 `setDisabledColors` 依次接收进度、轨道、跨圈轨道三种 ARGB 颜色。
- XML 可设置 `app:wearStartAngle`、`app:wearEndAngle`、`app:wearAllowProgressOverflow` 和 `app:wearSegmentCount`。加载弧线使用独立的 `setLoadingArcAngles(start, end, clockwise)`。
- [查看 38 张进度指示器对照图和误差](docs/comparison.md#进度指示器)

## 滑块

0.15.0 起，`WearSlider` 默认使用两端按钮调节。点按一步，按住 500 毫秒后开始连调，间隔 60 毫秒。达到边界、手指移出按钮、系统取消或控件禁用时停止。右到左布局会交换两端的方向。

**从旧版本升级**时，需要保留中间拖动的滑块请调用 `setTrackDraggable(true)`，或在 XML 中设置 `app:wearTrackDraggable="true"`。演示页「滑块与进度」中的主进度滑块保留拖动，分段和播放速度示例使用按钮。

```java
WearSlider speed = new WearSlider(this);
speed.setValueRange(0.5f, 2f, 5);
speed.setValue(1.25f);
speed.setInsetFocusRing(true);
```

- `setValueRange(start, end, steps)` 的第三个参数是两端之间的可选值数量。上例有 7 个值，间隔 0.25。`setValue` 会吸附到最近一步，超界值取边界。`getValue()` 返回换算后的数值，`getProgress()` 和原生 `OnSeekBarChangeListener` 的参数仍为整数位置。未设置映射时直接使用原生整数范围。
- `setStepCount(4)` 对应 1 至 4，最小时显示第一段。使用 `setShowMinimumSegment` 单独控制首段可见性，`setSegments(WearSlider.Segments.AUTO)` 恢复自动分段。也可选择 `ON` 或 `OFF`。
- `setIcons(increase, decrease)` 分别设置增减图标，传 0 恢复默认。`setColors(enabled, disabled)` 使用两组 `WearSlider.Colors`，顺序为容器、图标、选中轨道、未选轨道、选中刻度和未选刻度。
- XML 支持 `wearSegments`、`wearShowMinimumSegment`、`wearTrackDraggable`、`wearInsetFocusRing`、`wearIncreaseIcon` 和 `wearDecreaseIcon`。

[查看滑块对照与测试](docs/comparison.md#滑块补充对照)

## 页面恢复、表冠与环境模式

<img src="docs/screenshots/level-011.png" width="210" alt="步进器和边缘数值指示器"> <img src="docs/screenshots/ambient-011.png" width="210" alt="低位色环境模式预览">

在 Activity 创建时先注册页面工厂，再恢复页面栈。工厂负责重新绑定监听器，遇到已移除的路由返回 `null`。恢复会停在最后一个可识别的页面。只有通过 `navigate` 进入的连续页面参与恢复，`push(View)` 适合临时页面。

```java
@Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    navigator = new WearNavigator(this);
    navigator.setPageFactory((route, args) -> {
        if ("home".equals(route)) {
            WearButton open = new WearButton(this).setLabel("选择日期");
            open.setOnClickListener(v -> navigator.navigate("date"));
            return new WearScreen(this).header("首页").add(open);
        }
        if ("date".equals(route)) {
            WearDatePicker date = new WearDatePicker(this);
            date.setOnDatePickedListener((y, m, d) -> navigator.pop());
            return date;
        }
        return null;
    });
    if (!navigator.restoreStack(state == null ? null : state.getBundle("nav")))
        navigator.navigate("home");
    WearAmbientLayout host = new WearAmbientLayout(this);
    host.setContent(navigator);
    setContentView(host);
}

@Override protected void onSaveInstanceState(Bundle out) {
    out.putBundle("nav", navigator.saveStack());
    super.onSaveInstanceState(out);
}
```

页面根节点为 `WearScreen`、`WearPager`、`WearPicker` 或 `WearPickerGroup` 时会保存列表位置、页码或选中值及活动列。其他控件可以在回调中更新页面工厂收到的 `args`。其中只存少量可序列化数据，避免把 View、图片或整个列表写入 Bundle。对话框、侧滑撤销和进行中的动画不参与恢复。

`WearAmbientLayout` 在屏幕进入 DOZE 或 DOZE_SUSPEND 时隐藏交互内容，显示黑底分钟时钟。已接入 Wear OS 环境生命周期的宿主也可直接调用 `enterAmbient(lowBitDisplay, burnInProtection)`、`updateAmbient()`、`exitAmbient()`。低位色模式关闭文字抗锯齿，防烧屏模式每分钟偏移时钟。这个容器不主动申请常亮，也不能保证应用在息屏后仍由系统保留。示例菜单提供“环境模式预览”，点按退出。

API 26 起，列表按设备滚动系数处理表冠输入；连续转动保留弹簧速度，触摸时停止。滚轮和纵向分页按速度调整吸附阈值，低分辨率表圈逐格移动。横向分页通过 `setRotaryEnabled(true)` 开启。导航、列表、分页及对话框读取 Wear OS 的 `reduce_motion` 偏好。手动设置 `setReduceMotion(true)` 可进一步减少导航与分页动效。

## 进场与时间选择

`WearNavigator` 等待新页面完成布局后开始进场，保留上一页直到新页覆盖。采用 Wear Navigation 的 400ms 时间轴，前 100ms 调整透明度、前 300ms 从 75% 放大至全屏。白色叠层从第 100ms 起由 7% 淡出，圆屏使用圆形裁切。`setReduceMotion(true)` 可关闭进场，返回或取消时立即就位。

<img src="docs/screenshots/time-hour.png" width="200" alt="小时列"> <img src="docs/screenshots/time-minute.png" width="200" alt="分钟列">

`WearTimePicker` 默认显示 24 小时制。点按非活动列可切换焦点，点按活动列前进，旋转表冠调节当前列。切列时上一列立即停在最近的数字，松手后当前列自动居中。分、秒独立循环，59 后回到 00，不向前一列进位。三参数构造函数可选择 `Type.HOURS_MINUTES_SECONDS` 或 `Type.HOURS_MINUTES_AM_PM`。回调一律返回 0–23 时，带秒时使用 `setOnTimeWithSecondsPickedListener`。

日期与时长也使用 `WearPickerGroup`。日期默认按系统格式排列年月日，依次居中，最后一列显示确认按钮。可用三参数构造函数指定 `WearDatePicker.Type.YEAR_MONTH_DAY`、`MONTH_DAY_YEAR` 或 `DAY_MONTH_YEAR`。年份默认范围为 1900–2100，月份从 1 开始。

```java
WearDatePicker date = new WearDatePicker(this, null, WearDatePicker.Type.YEAR_MONTH_DAY);
date.setRange(2028, 2, 20, 2028, 3, 10);
date.setDate(2028, 2, 29);
```

日期范围包含两端，支持公历 1–9999 年。收窄范围时，当前日期若超界就移到对应边界。直接调用 `setDate` 设置非法日期或超界值会抛出 `IllegalArgumentException`。滚动中越界的选项会变暗，`isDateValid()` 返回当前有效性。滚轮停稳后先修正月份，再按月长和起止日修正日期。演示入口为「日期与时间 → 训练日期」。

12 小时制按系统格式确定时段位置和小时起点。API 28 及以上会用数字和本地文字共同测量行高和基线。较旧系统使用固定行高和文字边界校正。时段列保留读屏描述，选中时顶部标题留空。

时长以整秒计，默认可选 1–86399 秒，可用 `setRange` 限制。另有 `Type.HOURS_MINUTES` 和 `Type.MINUTES_SECONDS`。

时分秒模式的上限可扩展到 99:59:59。时分模式把范围向内取整到整分钟，分秒模式最大 59:59。首列只有一个或两个选项时不循环。范围外的数字以降低的透明度显示。初始值可以越界，此时不能确认。第一次滚动结束后，按小时、分钟、秒依次修正越界的列。循环列走较短方向，距离相等时取同侧边界。

```java
WearDurationPicker timer = new WearDurationPicker(this, null, WearDurationPicker.Type.MINUTES_SECONDS);
timer.setRange(90, 330);
timer.setInitialDuration(0);
timer.setOnDurationPickedListener(seconds -> saveTimer(seconds));
```

`setDuration` 仍要求传入合法值，`isDurationValid()` 可读取当前状态。演示入口为「日期与时间 → 限时训练」。中文日期切列截图和成功提示动画采样见[交互检查](docs/comparison.md#中文滚轮和确认动画)。

```java
WearDatePicker date = new WearDatePicker(this);
date.setDate(2028, 2, 29);
date.setOnDatePickedListener((year, month, day) -> navigator.pop());
navigator.push(date);
```

以下示例演示原有的两列时间选择。

```java
WearTimePicker time = new WearTimePicker(this);
time.setTime(8, 30);
time.setOnTimePickedListener((hour, minute) -> {
    getPreferences(0).edit().putInt("time", 60 * hour + minute).apply();
    navigator.pop();
});
navigator.push(time);
```

## 动态 EdgeButton

<img src="docs/screenshots/edge-hidden.png" width="190" alt="隐藏"> <img src="docs/screenshots/edge-partial.png" width="190" alt="部分展开"> <img src="docs/screenshots/edge-full.png" width="190" alt="完全展开">

```java
WearScreen screen = new WearScreen(this).header("设置");
// 使用 add(...) 或 setAdapter(...) 添加列表内容
EdgeButton save = new EdgeButton(this);
save.setSize(EdgeButton.Size.SMALL);
save.setInsetFocusRing(true);
save.setText("完成");
save.setOnClickListener(v -> finish());
setContentView(screen.setEdgeButton(save));
```

`WearScreen.setEdgeButton()` 根据最后一行变换后的底边实时更新按钮轮廓。内高 4–30dp 淡入背景，30–38dp 淡入文字；文字完全隐藏时不接收点击。`EXTRA_SMALL`、`SMALL`、`MEDIUM`、`LARGE` 的最大内高为 46、56、70、96dp，另有上下各 3dp 留白。传 `null` 可移除。普通 `FrameLayout` 中仍能使用固定按钮。

焦点环默认关闭。调用 `setInsetFocusRing(true)` 启用，`setFocusRingColor(int)` 设置外圈颜色。

默认仍为 `SMALL`。示例用 `setSize(EdgeButton.Size.adaptive(this))` 按屏宽选尺寸：小于 225dp 选小，225–279dp 选中，280dp 起选大。这是本项目的可选适配规则。`setCheckIcon()` 显示对勾，`setIcon(resource)` 使用自定义图标（需提供 `contentDescription`），`setIcon(0)` 恢复文字。四档分别支持 1、2、2、3 行文字。滚动时高度跟手，较大的非滚动布局变化用弹簧过渡。

## 0.7.0 对话框

<img src="docs/screenshots/alert.png" width="200" alt="确认对话框"> <img src="docs/screenshots/success.png" width="200" alt="成功"> <img src="docs/screenshots/failure.png" width="200" alt="失败">

在 Activity 中调用，使用原生 Dialog 窗口，不需要把页面推入 `WearNavigator`：

```java
new WearAlertDialog(this, "保存设置？", "下次打开时使用此设置。", () -> {
    getPreferences(0).edit().putBoolean("saved", true).apply();
    new WearConfirmationDialog(this, WearConfirmationDialog.Result.SUCCESS, "设置已保存").show();
}).show();
```

- `WearAlertDialog` 只有点击确认才执行回调。取消键、系统返回和右滑走 `OnCancelListener`。传入第 4 个参数作为按钮文字，例如 `new WearAlertDialog(this, title, message, "知道了", null)`，即可使用单个动态底部按钮。长消息滚动到末尾时按钮展开。
- `WearConfirmationDialog.Result.SUCCESS` 和 `FAILURE` 分别展示成功、通用错误动画。默认显示 4000ms，`setDurationMillis()` 可在显示前调整。API 29 及以上根据无障碍设置延长超时。圆屏底部文案沿弧线显示，建议使用简短文本。
- 原有 `ConfirmationScreen` 是手动关闭的普通页面。示例里的“保存运动记录”只在本地偏好中记下确认时间。

## 视觉校准

见 [AndroidX 官方截图与 Java 版并排对照、复现步骤](docs/comparison.md)。测试 APK 独立于示例应用。

`WearTheme.applyDynamicColorsIfAvailable(this)` 在 Activity 创建控件之前调用。按上游 `DynamicColorScheme.kt` 检查 API 35 和 `dynamic_color_theme_enabled`，符合条件时读取当前组件用到的系统色，否则保留 `wear.xml`。改变表盘配色后重建 Activity 并重新调用。时钟和滚动条使用固定中性灰。当前 API 30 模拟器只验证了回退路径。

API 26 以上使用随库分发的 Roboto Flex 字体子集，保留 `wght` 和 `wdth` 两轴，覆盖基本拉丁字符和数字；其他字符由系统字体补齐。API 14–25 使用系统字体。字体依据 SIL OFL 1.1 发布，许可在 `wear/src/main/assets/javawear/OFL.txt`。

## 上游源码基准

自 0.4.0 起锁定 Google Maven 的 **AndroidX Wear Compose 1.8.0-beta01**，不再以浮动的 `androidx-main` 作为版本标记。此前版本只参考过部分开发分支文件。`wear-reference.properties` 记录四个源码包和 Material 3 AAR 的版本与 SHA-256，AAR 用于核对确认勾动画，`./gradlew wearReference` 可单独下载并校验至 `build/wear-reference/1.8.0-beta01/`。常规编译不执行该任务，也不打包上游代码或引入 Kotlin 依赖。

- [compose-material3 源码](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-material3/1.8.0-beta01/compose-material3-1.8.0-beta01-sources.jar)：令牌、列表标题、时钟、按钮、滑块、进度指示器、边缘轮廓与滚动指示器。
- [compose-material-core 源码](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-material-core/1.8.0-beta01/compose-material-core-1.8.0-beta01-sources.jar)：选择控件绘制和屏幕尺寸分界。
- [compose-foundation 源码](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-foundation/1.8.0-beta01/compose-foundation-1.8.0-beta01-sources.jar)：列表、分页和手势的参考实现。
- [compose-navigation 源码](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-navigation/1.8.0-beta01/compose-navigation-1.8.0-beta01-sources.jar)：`BasicSwipeToDismissBoxNavHost` 的进场曲线和时间轴。

0.4.0 对齐了 48dp 标题、15sp 时间、选择控件尺寸、圆弧和椭圆拼接的底部按钮、12/4dp 双轨滑块及进度条末端圆点。`WearSlider` 的中间步数不超过 8 时显示圆点刻度。截图为 Java 版模拟器画面。

## 直接试用

从仓库根目录编译并安装中文示例，环境要求见[从源码构建](#从源码构建)。

```sh
./gradlew :app:assembleDebug :wear:assembleRelease
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.javawear.demo/.MainActivity
```

在首页上下滑动，点击进入各组件页面。右滑或系统返回键返回上一级。长列表有 1,000 行，首行可点按刷新，点击其余行可核对选中的编号。

## 在自己的应用中使用

将 `wear/build/outputs/aar/wear-release.aar` 重命名为 `Wear-Material3-Java.aar`，复制到 `app/libs`，在 `app/build.gradle` 中加入：

```groovy
dependencies {
    implementation files('libs/Wear-Material3-Java.aar')
}
```

本仓库示例直接用 `implementation project(':wear')`。两种方式任选其一。

```java
import android.app.Activity;
import android.os.Bundle;
import dev.javawear.md3.*;

public class SettingsActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WearButton notify = new WearButton(this)
                .setVariant(WearButton.Variant.SWITCH)
                .setLabel("消息通知");
        notify.setChecked(getPreferences(0).getBoolean("notify", true));
        notify.setOnClickListener(v -> getPreferences(0).edit()
                .putBoolean("notify", notify.isChecked()).apply());
        setContentView(new WearScreen(this).header("设置").add(notify));
    }
}
```

按钮也支持 XML：

```xml
<dev.javawear.md3.WearButton
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    app:wearLabel="蓝牙"
    app:wearVariant="switchButton"
    android:checked="true" />
```

## 组件与行为

- `WearPager` 使用 `addPage(View)` 添加常驻页面，`setCurrentPage(index, true)` 动画切换。横向分页在底部显示页码，`setVertical(true)` 改用纵向分页和侧边页码。拖动时围绕相邻边缩放，叠加暗色遮罩，选中圆点在两页间伸缩。`setReduceMotion(true)` 关闭缩放。屏幕最左侧 12% 区域保留给 `WearNavigator`。
- `SwipeToReveal` 默认左滑展开、点按执行，右滑收起。系统或局部主题启用减少动态效果时关闭回弹及撤销淡入，也可单独调用 `setReduceMotion(true)`。单操作与双操作锚点分别按 64dp、130dp 占屏宽的比例换算。通过 `setSecondaryAction` 添加次操作，通过 `setUndoAction` 和 `setSecondaryUndoAction` 分别注册撤销回调。启用 `setFullSwipeEnabled(true)` 后，越过屏宽 75% 减去单侧留白的阈值再松开，会触发主操作。示例使用“常用”和“收藏”，只改变本地偏好。

- `WearScreen` 组合 `TimeText`、`WearList` 和滚动指示器。短菜单用 `header()`、`subHeader()`、`add()`；长列表用 `setAdapter()` 和 `convertView`，不要预创建所有行。后者会替换固定菜单。列表额外含顶部和底部留白，使用 ListView 原始位置时注意 header 偏移。
- `WearList` 在圆屏按屏宽（192–240dp 插值）、行高和可见位置调整缩放与透明度。`WearScreen` 预留上下屏外区域，缩小的行把空出的高度让给相邻行。`setTransformEnabled(false)` 可关闭。API 26 起处理旋转表冠的 `AXIS_SCROLL` 事件。
- `WearNavigator.push/pop` 管理页面栈。使用它时在 Activity 主题设置 `android:windowSwipeToDismiss=false`，避免 Wear OS 抢先关闭整个 Activity。系统返回、根页退出处理见 [MainActivity](app/src/main/java/dev/javawear/demo/MainActivity.java)。
- `WearNavigator` 右滑时固定前景页右缘，按进度从 100% 缩小到 70%，圆屏裁成圆形，方屏保留矩形。慢拖过半或达到 800dp/s 的右滑速度才返回。确认后再滑出，否则恢复原页。已展开的操作行可先右滑收起。
- `WearButton` 支持填充、色调、描边、文字、卡片、开关、复选、单选。点击回调执行前更新选中状态；互斥单选由调用方管理。`IconButton` 按下时从圆形变为 8dp 圆角，松开后弹回。`setShapeAnimationEnabled(false)` 可禁用，示例见步进器。
- `WearSplitButton` 将说明和选择控件分为两个点击区域。用 `setOnLabelClickListener` 打开详情，`setOnCheckedChangeListener` 接收开关、复选框或单选按钮的变化，`setControlDescription` 设置读屏描述。演示路径为「选择控件 → 分区按钮」。
- `WearButton.Variant.COMPACT` 在 48dp 触控区内显示 32dp 高的单行按钮。`IconButton` 提供四档尺寸和填充、色调、描边、无底色及变体填充样式。默认容器由 48dp 改为 52dp，原尺寸可用 `setSize(IconButton.Size.SMALL)`。
- `WearProgress` 支持直线、圆环、分段圆环（`setSegmentCount(8)`）。`setIndeterminate(true)` 开启 5 秒周期的加载圆环，配合 `setLoadingArc(true)` 改为 2 秒周期的底部弧线。
- `WearPicker` 默认有界，`setRepeatOptions(true)` 开启循环滚动。支持边缘缩放、渐隐、中心吸附与表冠步进。`WearStepper` 长按 500ms 后每 60ms 调节一步，到达边界自动停止。`setCenterContent` 可替换中央数字，`showNumericValue()` 恢复数字。全屏叠放 `WearLevelIndicator` 并调用 `setLevel(0.75f)` 可显示边缘数值弧线，支持反向和 RTL。
- `CurvedLayout` 沿圆周排列子 View，`TimeText` 在圆屏沿弧线绘制时钟。`EdgeButton` 放到全屏 `FrameLayout` 底部并占满宽度；`ConfirmationScreen` 提供带底部操作的确认页面。
- 颜色与主要尺寸资源位于 [wear.xml](wear/src/main/res/values/wear.xml)，可在应用资源中定义同名 `wear_*` 项来覆盖。

## 从源码构建

使用 Gradle Wrapper 9.6.0、Android Gradle Plugin 9.5.3、Android SDK 36 和 Build Tools 36.0.0。本地构建使用 JDK 25。将 `ANDROID_HOME` 指向 SDK，或在 `local.properties` 配置 `sdk.dir`。

```sh
./gradlew :app:assembleDebug :wear:assembleRelease :app:lintDebug :wear:lintDebug
./gradlew :app:dependencies --configuration debugRuntimeClasspath
```

构建产物：`app/build/outputs/apk/debug/app-debug.apk` 和 `wear/build/outputs/aar/wear-release.aar`。仓库不跟踪本地 `dist/` 快照。

## 自动构建与发布

[GitHub Actions](.github/workflows/android.yml) 在推送至 `main` 或提交 PR 时构建 AAR 和 APK、编译设备测试并运行 Lint。模拟器交互与截图对照在本地运行，详见[复现步骤](docs/comparison.md#复现)。

维护者将 `app/build.gradle` 的版本号更新并提交后，推送对应的 `v主版本.次版本.修订号` 标签即可发布。工作流检查标签和 `versionName`，在独立的 `release` 环境签名 APK，验签后发布 AAR、APK 和 `SHA256SUMS`。可在下载目录运行 `sha256sum -c SHA256SUMS` 检查文件。

自行部署时，将 `release` 环境的部署来源限制为 `v*` 标签，设置环境密钥 `ANDROID_KEYSTORE_BASE64`、`ANDROID_STORE_PASSWORD`、`ANDROID_KEY_ALIAS` 和 `ANDROID_KEY_PASSWORD`。密钥库使用单行 Base64 编码。请勿将签名文件或密码提交到仓库。

## 验证范围与差异

已在 Android 8.1 API 27 [方形模拟器](docs/screenshots/home2.png) 和 Android 11 API 30 Wear OS 圆形模拟器上进行运行与交互检查。另在 Android 4.0.2（API 14，ARM）和 4.4.2（API 19，x86）模拟器上验证了 36 个演示页面的创建、布局和绘制。尚未覆盖所有 4.x 小版本和实体设备。未测量与 Compose 的帧耗时、启动速度或功耗差异。

这是独立的 View 实现。圆屏列表使用 `ResponsiveTransformationSpec` 默认参数、最近中心锚点与向上取整的变换高度，通过 View 属性移动相邻行。滚动范围、回收和滚轮惯性仍由原生 ListView 管理，不能等同于完整 Compose 测量和物理模型。尚未逐帧对照官方应用。表冠测试用合成输入，低位色和防烧屏使用模拟器预览，真实表冠惯性、硬件触觉、常亮功耗及厂商环境回调仍需真表验证。

许可证见 [LICENSE](LICENSE) 和 [NOTICE](NOTICE)。
