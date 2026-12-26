# 组件与行为

- `WearPager` 使用 `addPage(View)` 添加常驻页面，`setCurrentPage(index, true)` 动画切换。横向分页在底部显示页码，`setVertical(true)` 改用纵向分页和侧边页码。拖动时围绕相邻边缩放，叠加暗色遮罩，选中圆点在两页间伸缩。`setReduceMotion(true)` 关闭缩放。屏幕最左侧 12% 区域保留给 `WearNavigator`。
- `SwipeToReveal` 默认左滑展开、点按执行，右滑收起。系统或局部主题启用减少动态效果时关闭回弹及撤销淡入，也可单独调用 `setReduceMotion(true)`。单操作与双操作锚点分别按 64dp、130dp 占屏宽的比例换算。通过 `setSecondaryAction` 添加次操作，通过 `setUndoAction` 和 `setSecondaryUndoAction` 分别注册撤销回调。启用 `setFullSwipeEnabled(true)` 后，越过屏宽 75% 减去单侧留白的阈值再松开，会触发主操作。示例使用“常用”和“收藏”，只改变本地偏好。

- `WearScreen` 组合 `TimeText`、`WearList` 和滚动指示器。短菜单用 `header()`、`subHeader()`、`add()`；长列表用 `setAdapter()` 和 `convertView`，不要预创建所有行。后者会替换固定菜单。列表额外含顶部和底部留白，使用 ListView 原始位置时注意 header 偏移。
- `WearList` 在方屏和手机上默认平直。在圆屏上按屏宽（192–240dp 插值）、行高和可见位置调整缩放与透明度。`WearScreen` 仅在圆屏上预留上下屏外区域。方屏可通过 `setTransformEnabled(true)` 开启缩放。`setTransformEnabled(false)` 可关闭。需要更精确的读数时调用 `setScrollPercentageEnabled(true)`。API 26 起处理旋转表冠的 `AXIS_SCROLL` 事件。
- `WearNavigator.push/pop` 管理页面栈。使用它时在 Activity 主题设置 `android:windowSwipeToDismiss=false`，避免 Wear OS 抢先关闭整个 Activity。系统返回、根页退出处理见 [MainActivity](../app/src/main/java/dev/javawear/demo/MainActivity.java)。
- `WearNavigator` 右滑时固定前景页右缘，按进度从 100% 缩小到 70%，圆屏裁成圆形，方屏保留矩形。慢拖过半或达到 800dp/s 的右滑速度才返回。确认后再滑出，否则恢复原页。已展开的操作行可先右滑收起。
- `WearButton` 支持填充、色调、描边、文字、卡片、开关、复选、单选。点击回调执行前更新选中状态；互斥单选由调用方管理。`IconButton` 按下时从圆形变为 8dp 圆角，松开后弹回。`setShapeAnimationEnabled(false)` 可禁用，示例见步进器。
- `WearSplitButton` 将说明和选择控件分为两个点击区域。用 `setOnLabelClickListener` 打开详情，`setOnCheckedChangeListener` 接收开关、复选框或单选按钮的变化，`setControlDescription` 设置读屏描述。演示路径为「选择控件 → 分区按钮」。
- `WearButton.Variant.COMPACT` 在 48dp 触控区内显示 32dp 高的单行按钮。`IconButton` 提供四档尺寸和填充、色调、描边、无底色及变体填充样式。默认容器由 48dp 改为 52dp，原尺寸可用 `setSize(IconButton.Size.SMALL)`。
- `WearProgress` 支持直线、圆环、分段圆环（`setSegmentCount(8)`）。`setIndeterminate(true)` 开启 5 秒周期的加载圆环，配合 `setLoadingArc(true)` 改为 2 秒周期的底部弧线。
- `WearPicker` 默认有界，`setRepeatOptions(true)` 开启循环滚动。支持边缘缩放、渐隐、中心吸附与表冠步进。`WearStepper` 长按 500ms 后每 60ms 调节一步，到达边界自动停止。`setCenterContent` 可替换中央数字，`showNumericValue()` 恢复数字。全屏叠放 `WearLevelIndicator` 并调用 `setLevel(0.75f)` 可显示边缘数值弧线，支持反向和 RTL。
- `CurvedLayout` 沿圆周排列子 View，`TimeText` 在圆屏沿弧线绘制时钟。`EdgeButton` 放到全屏 `FrameLayout` 底部并占满宽度；`ConfirmationScreen` 提供带底部操作的确认页面。
- 颜色与主要尺寸资源位于 [wear.xml](../wear/src/main/res/values/wear.xml)，可在应用资源中定义同名 `wear_*` 项来覆盖。
