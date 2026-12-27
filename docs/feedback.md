# 进场与反馈对照

参考 [AndroidX Wear Compose 1.8.0-beta01 源码包](../README.md#上游源码基准)。可以运行 `./gradlew wearReference` 获取带校验的源码。

| 场景 | 参考源码与 Java 实现 |
| --- | --- |
| 打开页面 | `BasicSwipeToDismissBoxNavHost.kt` 区分初始内容、入栈和返回。示例首页各入口都走 `WearNavigator.navigate`。进场缩放从 0.75 到 1，透明度从 0.1 到 1，总时长 400 ms。首次显示首页和恢复页面栈时直接显示内容。 |
| 打开弹窗 | `Dialog.kt` 使用独立的缩放和透明度曲线。`WearDialog` 在第一次绘制前启动 280 ms 动画，窗口创建和布局时间不计入动画。 |
| 提交操作 | 选择日期、时间时，按钮上的静态勾表示可以确认。点按后显示结果。 |
| 显示成功结果 | `ConfirmationDialog.kt` 的 `SuccessIcon` 延迟为 `DurationShort2`，即 100 ms。Java 版采用同一条路径绘制 267 ms 的勾线。手动关闭页通过 `ConfirmationScreen.setSuccessMessage` 复用成功弹窗的 `Content`，保留标题、消息和「完成」按钮。`setMessage` 仅显示普通消息。 |
| 减少动态效果 | 页面和弹窗直接呈现最终状态。成功结果显示完整勾。系统动画时长倍率也会影响实际播放速度。 |
| 成功和失败反馈 | 官方成功和失败弹窗分别请求 Confirm 和 Reject。Java 版等窗口得到焦点、内容可见时再请求一次。Android 11 以下优先采用系统长按反馈。自定义提醒图标不触发成功或失败反馈。 |
| 切换与步进 | Android 14 起优先使用开关、密集刻度等语义效果。旧系统使用时钟刻度或虚拟按键。系统明确拒绝请求时尝试兼容效果，接受后停止。程序设置开关值不会触发点击反馈。 |

触觉反馈由 `View.performHapticFeedback` 提供，不绕过系统设置。手表和手机的马达、系统触觉开关、厂商实现都可能影响结果。系统接受请求不保证用户能感受到振动。「选择控件」的振动提醒开关仅用于演示。模拟器测试检查请求、回退和禁用逻辑，无法测量实际振感。

## 演示页与测试

| 圆屏手动确认 | 方屏手动确认 | 自动消失的成功弹窗 |
| --- | --- | --- |
| <img src="screenshots/manual-round-040.png" width="192" alt="圆屏填充按钮确认"> | <img src="screenshots/manual-040.png" width="192" alt="方屏填充按钮确认"> | <img src="screenshots/dialog-040.png" width="192" alt="同步成功弹窗"> |

上图为 Java 示例画面。手动确认页是项目扩展。[应用测试](../app/src/androidTest/java/dev/javawear/demo/LegacySmoke.java)检查高屏首页各入口的初始状态、减少动画和确认页布局。[弹窗测试](../wear/src/androidTest/java/dev/javawear/md3/DialogChecks.java)检查重开、超时和反馈回退。[勾线测试](../wear/src/androidTest/java/dev/javawear/md3/GoldenCapture.java)在 61 个进度点检查笔画连通性。以上测试未与官方动画逐帧对拍。
