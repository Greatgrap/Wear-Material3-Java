# Wear Material 3 功能覆盖清单

0.31.0 对照 [AndroidX Wear Compose Material 3 1.8.0-beta01 源码包](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-material3/1.8.0-beta01/compose-material3-1.8.0-beta01-sources.jar)。按下表的 48 组统计，48 组均已提供相应的 Java View 入口。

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
| EdgeButton | 对应 | EdgeButton |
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
| SwipeToReveal | 对应 | SwipeToReveal |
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

## 仍需验证或存在差异的行为

- 局部主题在创建 View 时读取。动态变更需要重建对应视图。当前开放大圆角和减少动态效果，未实现可替换的整套 Compose 形状及弹簧参数。API 26 以下使用系统字体回退，API 21 以下无法精确指定字距。
- 弧形文字支持影响字形和前景色的 CharacterStyle，按片段排版。复杂双向混排、跨片段连字及图片跨度没有逐项对照。圆屏与方屏都可显式绘制弧形。
- 脚手架使用原生 View 的滚动、触摸和导航。没有接入 Wear OS 系统状态栏控制器。共享时钟跟踪直接嵌套的库组件，内置 WearScreen 继续使用自己的时钟。右滑返回使用已有手势引擎。
- 235 组静态对照不包含全部新入口。实体表冠、无障碍阅读顺序、帧耗时、触觉和低功耗模式仍需真机验证。

三项单手手势只统计可见提示。应用决定播放时机，库使用内置路径，不读取厂商动画，也不提供传感器识别、系统动作注册、优先级仲裁或教学频率管理。
