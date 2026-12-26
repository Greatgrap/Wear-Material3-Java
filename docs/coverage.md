# Wear Material 3 功能覆盖清单

0.38.0 对照 [AndroidX Wear Compose Material 3 1.8.0-beta01 源码包](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-material3/1.8.0-beta01/compose-material3-1.8.0-beta01-sources.jar)。按下表的 48 组统计，48 组均已提供相应的 Java View 入口。

[源码入口清单](source-inventory.md)列出锁定源码包内的显式公开顶层函数和 Java 文件链接。独立滚动条详见[逐项对比](scroll-indicator.md)。

## 统计方法

运行 `./gradlew wearReference` 获取锁定版本。按源码文件合并同名重载、样式变体、内容函数和状态函数。计入声明大写开头的公开顶层组件或工厂函数的 46 个 Kotlin 文件，另列以扩展函数提供的 CurvedText 和 Placeholder。包括实验性功能。Card 和 NonClickableCard 分开计数，横纵分页合并计数。未逐项统计修饰符、主题令牌、参数和底层 Foundation、Navigation API。

这里只评价入口和主要行为。各组工作量不同，48/48 表示有对应实现的范围，不能换算成剩余工时或视觉一致率。原生 ListView 的惯性和测量、逐帧动画、实体表冠、TalkBack、低功耗和厂商差异需要独立验证。[视觉对照](comparison.md)使用另一份固定的参考图集，235 张图并未覆盖表中每一项。

| 上游文件名（省略 .kt） | 范围 | Java 对应或缺口 |
| --- | --- | --- |
| AnimatedText | 对应 | WearAnimatedText，单行字号、字重和字宽，旧系统使用近似字形 |
| ArcProgressIndicator | 对应 | WearProgress 弧形加载 |
| Button | 对应 | WearButton 填充、色调、描边、文字和紧凑 |
| ButtonGroup | 对应 | WearButtonGroup |
| Card | 对应 | WearCard 可点击卡片、应用卡片及标题卡片 |
| CheckboxButton | 对应 | WearButton、WearSplitButton |
| CircularProgressIndicator | 对应 | WearProgress |
| DatePicker | 对应 | WearDatePicker |
| DurationPicker | 对应 | WearDurationPicker |
| EdgeButton | 对应 | EdgeButton，动态高度、分档行数、省略号、轮廓点击和可选焦点环 |
| FadingExpandingLabel | 对应 | WearExpandingLabel |
| IconButton | 对应 | IconButton |
| IconToggleButton | 对应 | WearToggleButton |
| LinearProgressIndicator | 对应 | WearProgress |
| ListHeader | 对应 | WearListHeader |
| NonClickableCard | 对应 | WearCard 不设置点击监听 |
| OpenOnPhoneDialog | 对应 | WearOpenOnPhoneDialog 和独立 Content，仅提供界面 |
| Picker | 对应 | WearPicker |
| PickerGroup | 对应 | WearPickerGroup |
| Placeholder | 对应 | WearPlaceholder，按内容区域占位并同步扫光 |
| PullToRefresh | 对应 | WearPullToRefresh，限 WearScreen 列表，未提供通用嵌套滚动容器 |
| RadioButton | 对应 | WearButton、WearSplitButton |
| SegmentedCircularProgressIndicator | 对应 | WearProgress |
| Slider | 对应 | WearSlider |
| Stepper | 对应 | WearStepper |
| SwipeToReveal | 对应 | SwipeToReveal，主次操作、全滑、撤销、减少动态效果 |
| SwitchButton | 对应 | WearButton、WearSplitButton |
| TextButton | 对应 | WearTextButton |
| TextToggleButton | 对应 | WearToggleButton |
| TimePicker | 对应 | WearTimePicker |
| TimeText | 对应 | TimeText |
| OneHandedGestureClickIndicator | 对应 | WearButton.getGestureIndicator()，双捏或转腕 |
| OneHandedGesturePageIndicator | 对应 | WearPager.getGestureIndicator()，横纵分页 |
| OneHandedGestureScrollIndicator | 对应 | WearList.getGestureIndicator()，滚动条提示 |
| LevelIndicator | 对应 | WearLevelIndicator，可绑定 WearStepper 或手动传入比例 |
| PageIndicator | 对应 | WearPageIndicator，可绑定 WearPager 或传入小数页位置 |
| ScrollIndicator | 对应 | WearScrollIndicator，支持原生 ScrollView 和手动比例，WearList 与对话框保留内置滚动条 |
| AlertDialog | 对应 | WearAlertDialog 及可单独嵌入的 Content，支持双按钮或单个底部操作 |
| ConfirmationDialog | 对应 | WearConfirmationDialog 及 Content，成功、通用错误、连接失败、自定义图标、弧形和多行文本 |
| Dialog | 对应 | WearDialog，承载自定义 View，支持右滑关闭、返回键及禁止取消 |
| Icon | 对应 | WearIcon，按比例适配、着色，支持资源、Drawable 和位图 |
| AppScaffold | 对应 | WearAppScaffold，沿导航和分页查找当前页面，共享时钟 |
| CurvedText | 对应 | WearCurvedText，上下弧、最大角度、文字截断、分段颜色及字形 |
| MaterialTheme | 对应 | WearTheme.Scope，局部配色、默认文字、字体、大圆角与减少动态效果 |
| PagerScaffold | 对应 | WearPagerScaffold，横纵分页、活动页面、空闲隐藏页码 |
| ScreenScaffold | 对应 | WearScreenScaffold，可滚动或固定内容、内边距、时钟策略和底部操作 |
| SwipeToDismissBox | 对应 | WearSwipeToDismissBox，独立前后景、遮罩颜色、禁用、取消和完成回调 |
| Text | 对应 | WearText，21 套字号、字重、字宽与间距规格，支持 Android 富文本 |

## 0.36.0 滑动回归

[ScaffoldChecks](../wear/src/androidTest/java/dev/javawear/md3/ScaffoldChecks.java) 在滚动后的容器中检查子控件能否继续接收横向拖动，并在屏幕边缘分别验证导航拦截前后换手、反向移动和取消。侧滑操作行覆盖二次拖动、反向甩动、中途禁用、局部主题下立即归位及撤销。测试向 Java View 派发合成事件，未测量实体手表输入延时或与 Compose 的逐帧差异。

## 0.33.0 交互核对

[235 组图的逐项统计](visual-report.md)覆盖 23 组主测组件。0.34.0 复测后，时间、日期、时长选择器的非黑区域中，分别有 7.09%、6.38%、5.27% 的像素存在通道差值超过 16。中日文时段字重和超小底部按钮的字宽仍有差异。

| 上游依据 | Java 行为和边界 |
| --- | --- |
| Scaffold.kt 的 IDLE_DELAY、ScreenScaffold.kt 的 AnimatedIndicator | 列表和滚动页面改为静止 2000 ms 后淡出。拖动中暂停时保持滚动条，页面时钟等待松手。原生 ScrollView 通过触摸期间的位置变化判断拖动，惯性阶段继续跟踪位置。 |
| PagerScaffold.kt 的 isScrollInProgress | 按住半页、分页动画或手势提示期间保持页码。结束后重新计时。 |
| PagerScaffoldDefaults.snapWithSpringFlingBehavior | 演示页采用 0.35 的慢拖阈值，快速甩动按方向最多翻一页。库默认仍为 0.5。普通动画仍用 280 ms 插值，未复刻 Compose 弹簧曲线。 |
| PagerScaffold.kt 的 LocalReduceMotion | 官方关闭缩放。Java 同时让放手归位和程序翻页立即完成，属于额外的减少动态效果策略。 |

以下为缺少独立参考图的 25 组入口所能查到的[本地测试](../wear/src/androidTest/java/dev/javawear/md3/)。这些断言验证 Java 端行为，未在 Compose 上回放同一组事件。

| 入口 | 测试与局限 |
| --- | --- |
| AnimatedText、OpenOnPhoneDialog | PhoneAndTextChecks 检查文字插值、结束帧、重复展示和超时。 |
| FadingExpandingLabel、Placeholder、Picker、PickerGroup、SwipeToReveal | GoldenCapture 检查展开、占位内容切换、滚轮居中、跨列切换和侧滑操作。滚轮另有组合场景参考图。 |
| PullToRefresh | RefreshChecks 检查中途反向拖动、非顶部刷新和请求次数。 |
| 三个 OneHandedGesture 指示器 | GestureChecks 检查关键帧、镜像、重播和触摸中断。 |
| LevelIndicator、PageIndicator、ScrollIndicator | OverlayChecks 检查绑定状态、内外置页码和滚动方向。 |
| Dialog、Icon | DialogChecks 检查禁止取消、图标尺寸和着色。 |
| AppScaffold、PagerScaffold、ScreenScaffold、TimeText | ScaffoldChecks 检查共享时钟、长按暂停、换手、取消、空闲及恢复。时钟字形未单测。 |
| CurvedText、MaterialTheme、Text、SwipeToDismissBox | ScaffoldChecks 覆盖样式继承、弧形文字和侧滑取消与完成。 |
| NonClickableCard | CardChecks 的点击型卡片和禁用态无法替代无点击语义的独立对照。 |

## 仍需验证或存在差异的行为

- 局部主题在创建 View 时读取。动态变更需要重建对应视图。当前开放大圆角和减少动态效果，未实现可替换的整套 Compose 形状及弹簧参数。API 26 以下使用系统字体回退，API 21 以下无法精确指定字距。
- 弧形文字支持影响字形和前景色的 CharacterStyle，按片段排版。复杂双向混排、跨片段连字及图片跨度没有逐项对照。圆屏与方屏都可显式绘制弧形。
- 脚手架使用原生 View 的滚动、触摸和导航。没有接入 Wear OS 系统状态栏控制器。共享时钟跟踪直接嵌套的库组件，内置 WearScreen 继续使用自己的时钟。右滑返回使用已有手势引擎。
- 235 组静态对照不包含全部新入口。实体表冠、无障碍阅读顺序、帧耗时、触觉和低功耗模式仍需真机验证。

三项单手手势只统计可见提示。应用决定播放时机，库使用内置路径，不读取厂商动画，也不提供传感器识别、系统动作注册、优先级仲裁或教学频率管理。
