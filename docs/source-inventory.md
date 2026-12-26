# AndroidX Material 3 源码入口对照

读取并核验 [Google Maven 1.8.0-beta01 源码包](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-material3/1.8.0-beta01/compose-material3-1.8.0-beta01-sources.jar) 的 SHA-256。扫描 146 个 Kotlin 文件，其中 63 个文件包含 175 条显式公开顶层函数声明（含重载）。[功能清单](coverage.md)按 48 个组件文件分组，另有 15 个文件单列。

按文件列出函数名，× 表示同名声明数。右栏链接到清单所列 Java 文件，检查文件是否存在，没有据此判定参数、状态、动画或无障碍行为等价。统计仅含行首 public fun 或 public inline fun，不计成员函数、属性、类型定义、隐式可见性和其他 Maven 模块。

运行 `./gradlew wearReference` 后执行 `python3 tools/source_inventory.py` 可复算。另见[独立滚动条行为核对](scroll-indicator.md)和[逐图对照](visual-report.md)。

| 官方文件 | 公开顶层函数 | Java 实现 |
| --- | --- | --- |
| AnimatedText.kt | `AnimatedText`、`rememberAnimatedTextFontRegistry` | [WearAnimatedText](../wear/src/main/java/dev/javawear/md3/WearAnimatedText.java) |
| ArcProgressIndicator.kt | `ArcProgressIndicator` | [WearProgress](../wear/src/main/java/dev/javawear/md3/WearProgress.java) |
| Button.kt | `Button` ×4、`FilledTonalButton` ×2、`OutlinedButton` ×2、`ChildButton` ×2、`CompactButton` ×2 | [WearButton](../wear/src/main/java/dev/javawear/md3/WearButton.java) |
| ButtonGroup.kt | `ButtonGroup` ×2 | [WearButtonGroup](../wear/src/main/java/dev/javawear/md3/WearButtonGroup.java) |
| Card.kt | `Card` ×2、`AppCard`、`TitleCard` ×2、`OutlinedCard` | [WearCard](../wear/src/main/java/dev/javawear/md3/WearCard.java) |
| CheckboxButton.kt | `CheckboxButton`、`SplitCheckboxButton` | [WearButton](../wear/src/main/java/dev/javawear/md3/WearButton.java)、[WearSplitButton](../wear/src/main/java/dev/javawear/md3/WearSplitButton.java) |
| CircularProgressIndicator.kt | `CircularProgressIndicator` ×2、`drawCircularProgressIndicator` ×2 | [WearProgress](../wear/src/main/java/dev/javawear/md3/WearProgress.java) |
| DatePicker.kt | `DatePicker` | [WearDatePicker](../wear/src/main/java/dev/javawear/md3/WearDatePicker.java) |
| DurationPicker.kt | `DurationPicker` | [WearDurationPicker](../wear/src/main/java/dev/javawear/md3/WearDurationPicker.java) |
| EdgeButton.kt | `EdgeButton` | [EdgeButton](../wear/src/main/java/dev/javawear/md3/EdgeButton.java) |
| FadingExpandingLabel.kt | `FadingExpandingLabel` | [WearExpandingLabel](../wear/src/main/java/dev/javawear/md3/WearExpandingLabel.java) |
| IconButton.kt | `IconButton`、`FilledIconButton`、`FilledTonalIconButton`、`OutlinedIconButton` | [IconButton](../wear/src/main/java/dev/javawear/md3/IconButton.java) |
| IconToggleButton.kt | `IconToggleButton` | [WearToggleButton](../wear/src/main/java/dev/javawear/md3/WearToggleButton.java) |
| LinearProgressIndicator.kt | `LinearProgressIndicator` | [WearProgress](../wear/src/main/java/dev/javawear/md3/WearProgress.java) |
| ListHeader.kt | `ListHeader`、`ListSubHeader` | [WearListHeader](../wear/src/main/java/dev/javawear/md3/WearListHeader.java) |
| NonClickableCard.kt | `Card` ×2、`AppCard`、`TitleCard` ×2、`OutlinedCard` | [WearCard](../wear/src/main/java/dev/javawear/md3/WearCard.java) |
| OpenOnPhoneDialog.kt | `OpenOnPhoneDialog`、`OpenOnPhoneDialogContent`、`openOnPhoneDialogCurvedText` | [WearOpenOnPhoneDialog](../wear/src/main/java/dev/javawear/md3/WearOpenOnPhoneDialog.java) |
| Picker.kt | `Picker`、`rememberPickerState` | [WearPicker](../wear/src/main/java/dev/javawear/md3/WearPicker.java) |
| PickerGroup.kt | `PickerGroup` | [WearPickerGroup](../wear/src/main/java/dev/javawear/md3/WearPickerGroup.java) |
| Placeholder.kt | `placeholder`、`placeholderShimmer`、`rememberPlaceholderState` | [WearPlaceholder](../wear/src/main/java/dev/javawear/md3/WearPlaceholder.java) |
| PullToRefresh.kt | `PullToRefreshBox`、`PullToRefreshState` | [WearPullToRefresh](../wear/src/main/java/dev/javawear/md3/WearPullToRefresh.java) |
| RadioButton.kt | `RadioButton`、`SplitRadioButton` | [WearButton](../wear/src/main/java/dev/javawear/md3/WearButton.java)、[WearSplitButton](../wear/src/main/java/dev/javawear/md3/WearSplitButton.java) |
| SegmentedCircularProgressIndicator.kt | `SegmentedCircularProgressIndicator` ×2 | [WearProgress](../wear/src/main/java/dev/javawear/md3/WearProgress.java) |
| Slider.kt | `Slider` ×5 | [WearSlider](../wear/src/main/java/dev/javawear/md3/WearSlider.java) |
| Stepper.kt | `Stepper` ×2 | [WearStepper](../wear/src/main/java/dev/javawear/md3/WearStepper.java) |
| SwipeToReveal.kt | `SwipeToReveal` ×3、`rememberRevealState` | [SwipeToReveal](../wear/src/main/java/dev/javawear/md3/SwipeToReveal.java) |
| SwitchButton.kt | `SwitchButton`、`SplitSwitchButton` | [WearButton](../wear/src/main/java/dev/javawear/md3/WearButton.java)、[WearSplitButton](../wear/src/main/java/dev/javawear/md3/WearSplitButton.java) |
| TextButton.kt | `TextButton` | [WearTextButton](../wear/src/main/java/dev/javawear/md3/WearTextButton.java) |
| TextToggleButton.kt | `TextToggleButton` | [WearToggleButton](../wear/src/main/java/dev/javawear/md3/WearToggleButton.java) |
| TimePicker.kt | `TimePicker` ×2 | [WearTimePicker](../wear/src/main/java/dev/javawear/md3/WearTimePicker.java) |
| TimeText.kt | `TimeText`、`timeTextCurvedText`、`timeTextSeparator` | [TimeText](../wear/src/main/java/dev/javawear/md3/TimeText.java) |
| OneHandedGestureClickIndicator.kt | `OneHandedGestureClickIndicator` | [WearButton](../wear/src/main/java/dev/javawear/md3/WearButton.java) |
| OneHandedGesturePageIndicator.kt | `OneHandedGestureHorizontalPageIndicator`、`OneHandedGestureVerticalPageIndicator` | [WearPager](../wear/src/main/java/dev/javawear/md3/WearPager.java) |
| OneHandedGestureScrollIndicator.kt | `OneHandedGestureScrollIndicator` ×2 | [WearList](../wear/src/main/java/dev/javawear/md3/WearList.java) |
| LevelIndicator.kt | `LevelIndicator`、`StepperLevelIndicator` ×2 | [WearLevelIndicator](../wear/src/main/java/dev/javawear/md3/WearLevelIndicator.java) |
| PageIndicator.kt | `HorizontalPageIndicator`、`VerticalPageIndicator` | [WearPageIndicator](../wear/src/main/java/dev/javawear/md3/WearPageIndicator.java) |
| ScrollIndicator.kt | `ScrollIndicator` ×4 | [WearScrollIndicator](../wear/src/main/java/dev/javawear/md3/WearScrollIndicator.java)、[ScrollIndicator](../wear/src/main/java/dev/javawear/md3/ScrollIndicator.java) |
| AlertDialog.kt | `AlertDialog` ×6、`AlertDialogContent` ×6 | [WearAlertDialog](../wear/src/main/java/dev/javawear/md3/WearAlertDialog.java) |
| ConfirmationDialog.kt | `ConfirmationDialog` ×2、`ConfirmationDialogContent` ×2、`SuccessConfirmationDialog`、`SuccessConfirmationDialogContent`、`FailureConfirmationDialog`、`FailureConfirmationDialogContent`、`confirmationDialogCurvedText` | [WearConfirmationDialog](../wear/src/main/java/dev/javawear/md3/WearConfirmationDialog.java) |
| Dialog.kt | `Dialog` | [WearDialog](../wear/src/main/java/dev/javawear/md3/WearDialog.java) |
| Icon.kt | `Icon` ×3 | [WearIcon](../wear/src/main/java/dev/javawear/md3/WearIcon.java) |
| AppScaffold.kt | `AppScaffold` ×2 | [WearAppScaffold](../wear/src/main/java/dev/javawear/md3/WearAppScaffold.java) |
| CurvedText.kt | `curvedText` | [WearCurvedText](../wear/src/main/java/dev/javawear/md3/WearCurvedText.java) |
| MaterialTheme.kt | `MaterialTheme` | [WearTheme](../wear/src/main/java/dev/javawear/md3/WearTheme.java) |
| PagerScaffold.kt | `HorizontalPagerScaffold`、`VerticalPagerScaffold`、`AnimatedPage` | [WearPagerScaffold](../wear/src/main/java/dev/javawear/md3/WearPagerScaffold.java) |
| ScreenScaffold.kt | `ScreenScaffold` ×18 | [WearScreenScaffold](../wear/src/main/java/dev/javawear/md3/WearScreenScaffold.java) |
| SwipeToDismissBox.kt | `SwipeToDismissBox` ×2 | [WearSwipeToDismissBox](../wear/src/main/java/dev/javawear/md3/WearSwipeToDismissBox.java)、[WearNavigator](../wear/src/main/java/dev/javawear/md3/WearNavigator.java) |
| Text.kt | `Text` ×2、`ProvideTextStyle` | [WearText](../wear/src/main/java/dev/javawear/md3/WearText.java) |

## 组件分组之外的文件

这些入口包括修饰符、手势配置和颜色工具等。表中保留官方名称，未逐项建立 Java API 映射。

| 官方文件 | 公开顶层函数 |
| --- | --- |
| AnimateTick.kt | `animateTick`、`directionVector` |
| ColorScheme.kt | `contentColorFor` ×2 |
| DrawCurvedToEdge.kt | `drawCurvedToEdge` |
| DynamicColorScheme.kt | `dynamicColorScheme` |
| InteractiveComponentSize.kt | `minimumInteractiveComponentSize` |
| OneHandedGestureConfiguration.kt | `rememberOneHandedGestureConfiguration` |
| OneHandedGestureModifier.kt | `oneHandedGesture` ×2 |
| RangeSemantics.kt | `rangeSemantics` |
| ResponsiveTransformationSpec.kt | `rememberTransformationSpec` ×2 |
| Ripple.kt | `ripple` ×4 |
| ScrollAway.kt | `scrollAway` |
| SurfaceTransformation.kt | `SurfaceTransformation` |
| TouchTargetAwareSize.kt | `touchTargetAwareSize` |
| TransformationSpec.kt | `transformedHeight`、`lerp` |
| TransformingLazyColumnFirstLayoutItemProvider.kt | `rememberTransformingLazyColumnFirstLayoutItemProvider`、`layoutItemInfoOf` |
