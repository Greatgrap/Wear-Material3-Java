# 独立滚动条与官方源码对照

## 复现与修复

在 Android 8.1 手机模拟器上将显示尺寸调至 720 × 2160，保持 320 dpi。v0.36.0 的可用高度为 2064px，最后一项底边在 1732px，加上 96px 底部留白，内容仍短于窗口。系统报告 `scrollable=false`。同样的手势在手表上能滚动。

- [示例页面](../app/src/main/java/dev/javawear/demo/MainActivity.java)使用不透明主题背景。按可用高度生成至少两屏的编号文字，至少 15 行，行距按字体指标和 50dp 取较大值。编号示例合并到一个文本布局，窗口高度变化后重新计算。底部可以直接返回顶部。
- [首页入口](../app/src/main/java/dev/javawear/demo/HomeMenu.java)从 0.40.0 起与其他页面共用进场动画。0.37.0 至 0.39.0 曾在视口高宽比大于 1.4 时直接打开此页，下文的帧数来自当时的测试。
- [页面回归](../app/src/androidTest/java/dev/javawear/demo/LegacySmoke.java)覆盖不透明背景、恢复滚动位置与反向状态、旋转输入、同一页面在 720 × 2064 和 320 × 320 间切换、底部回到顶部。[组件回归](../wear/src/androidTest/java/dev/javawear/md3/OverlayChecks.java)另测内边距、解绑重绑、滚动端点、短轨道、RTL 与反向组合。

在同一模拟器上复测，系统报告 `scrollable=true`，向上滑动可到达底部按钮，点按后回到起点。用 `dumpsys gfxinfo` 在点击前重置统计，点击约一秒后读取。旧版正式包单次记录 20 帧中 11 帧超时，修改后的测试包为 10 帧中 4 帧超时。两次采样的构建类型和动画帧数不同，样本很小，无法据此推断真机提速幅度。仍有慢帧。

## 源码依据

基准为 [Google Maven 1.8.0-beta01](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-material3/1.8.0-beta01/compose-material3-1.8.0-beta01-sources.jar)。行号对应源码包内 `androidx/wear/compose/material3/ScrollIndicator.kt`，另注明文件名的除外。Java 入口分为[绑定与方向](../wear/src/main/java/dev/javawear/md3/WearScrollIndicator.java)、[绘制](../wear/src/main/java/dev/javawear/md3/ScrollIndicator.java)、[页面可见性](../wear/src/main/java/dev/javawear/md3/WearScreenScaffold.java)。

| 项目 | AndroidX | Java View 实现和差异 |
| --- | --- | --- |
| 数据源 | 120、175、238、296 行分别接收 ScrollState、ScalingLazyListState、TransformingLazyColumnState、LazyListState | 独立控件接收原生 ScrollView 或手动比例。WearList 另算可见行，不提供上述三个 Compose 列表状态适配器。 |
| 位置 | 670–705 行按已滚距离除以最大距离。600 行附近将滑块起点限制在剩余轨道范围内 | 可视高度扣除 ScrollView 上下内边距。位置限制到 0–1 后乘以剩余轨道比例。反向仅改变滑块，不改变手势方向。 |
| 长度与空内容 | 355–368、670–705 行采用可视高度占比，限制为 30%–70%。无滚动范围时位置取零 | 比例限制相同。独立绑定在无内容或未超一屏时主动隐藏，手动模式传入 1 也隐藏。官方独立适配器仍可给出 70%，页面脚手架另判断能否滚动。 |
| 轨道与间隔 | 359–370、530–540 行，50dp 高、5dp 或 6dp 宽、3dp 间隔、2dp 边距。按弦长换算角度 | 保留浮点像素精度。圆屏以控件实测宽度代替配置屏宽，按宽度缓存角度。方屏沿用直轨。 |
| 短轨道 | 1089–1127 行，当分段小于间隔时同步缩小圆点半径和透明度 | 圆屏与方屏均保留渐缩端点，避免接近起点或终点时整段突然消失。 |
| 方向 | 505–510、589–607 行，左侧弧线需要额外翻转 | Java 对画布做水平镜像，垂直方向不变。测试正向、反向与左右布局的四种组合。 |
| 色彩 | 372–381 行从 OnBackground 派生明度 80、20 | Java 默认使用中性色令牌，可用 setColors 覆盖，未实现任意主题色动态明度转换。 |
| 跟随 | 348–354、544–581 行，首帧直接就位，默认 500ms 补间，支持 snap | 默认每次绘制前直接读取最新位置。保留之前针对滚动条延迟的处理，未复刻默认补间和单手提示联动。 |
| 越界 | 1216 行起，视越界效果和减少动态效果配置，滑块最多缩短 0.1 | 原生滚动越界时限制在端点。没有等价的 Compose overscrollFraction，未模拟弹性缩短。 |
| 空闲 | ScreenScaffold.kt 1575 行附近和 Scaffold.kt 116–124 行管理显隐 | 独立示例滚动时和停止后均显示。脚手架可滚动时空闲两秒再淡出。 |
| 表冠 | 官方指示器消费状态，输入由滚动容器处理 | 示例与脚手架显式转发表冠事件，按系统垂直滚动系数累积小数像素。指示器不截获触摸、不获取焦点。 |

完整源码入口见[源码清单](source-inventory.md)。现有[视觉对照](visual-report.md)没有独立滚动条的官方参考图。合成事件与模拟器画面用于核对 Java 行为，不能代替实体表冠、硬件帧耗时或 Compose 同机对照。

## 千行列表与方屏缩放

AndroidX Wear Compose 1.8.0-beta01 的 `ScrollIndicator.kt` 第 355–356 行将滑块长度比例限制在 0.3–0.7。千行列表每移动一行，在 50dp 轨道上的位移约为 0.04dp。滑块长度会保持下限，位置随滚动变化。示例开启 `WearList.setScrollPercentageEnabled(true)`，用同一位置比例绘制百分比，精确到 0.1%。读数是本项目的可选扩展，默认关闭。

`ResponsiveTransformationSpec.kt` 的 `rememberTransformationSpec()` 读取屏宽和 `LocalReduceMotion`，没有按圆屏与方屏分支。启用变换的列表在两种屏幕上都能看到靠近边缘的行缩小、变淡。从 0.39.0 起，Java 版仅在圆屏默认开启边缘缩放并在 `WearScreen` 上下额外布局行。方屏和手机默认平直，取消屏外预布局。开发者可调用 `screen.getList().setTransformEnabled(true)` 手动开启缩放。调用 `screen.getList().setTransformEnabled(false)` 或启用减少动态效果会恢复等比例显示。独立滚动条示例使用普通 ScrollView，添加指示器不会开启缩放。

[设备测试](../app/src/androidTest/java/dev/javawear/demo/LegacySmoke.java)对第 1、500、1,000 项处绘制的滑块取样，检查其中心依次下移且中点接近屏幕中心。
