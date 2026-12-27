# Wear Material3 Java

[![Android build](https://github.com/Greatgrap/Wear-Material3-Java/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/Greatgrap/Wear-Material3-Java/actions/workflows/android.yml)
[![Release](https://img.shields.io/github/v/release/Greatgrap/Wear-Material3-Java)](https://github.com/Greatgrap/Wear-Material3-Java/releases/latest)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

用 Java 和 Android View 构建手表界面，支持 **Android 4.0（API 14）及以上**的圆屏和方屏设备。组件设计参考 AndroidX Wear Compose Material 3 1.8.0-beta01，运行时只依赖 Android SDK。

**[下载演示 APK](https://github.com/Greatgrap/Wear-Material3-Java/releases/latest/download/Wear-Material3-Java-demo.apk)** · **[下载 AAR](https://github.com/Greatgrap/Wear-Material3-Java/releases/latest/download/Wear-Material3-Java.aar)** · [快速接入](#在自己的应用中使用) · [版本记录](CHANGELOG.md) · [反馈问题](https://github.com/Greatgrap/Wear-Material3-Java/issues)

| 圆屏首页 | 千行列表 | 关于与下载 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home-038.png" width="210" alt="圆屏组件目录"> | <img src="docs/screenshots/list-039.png" width="210" alt="方屏滚动时显示百分比"> | <img src="docs/screenshots/about-039.png" width="210" alt="方屏关于页面"> |

## 先试一试

安装签名 APK，点按首页条目进入示例，右滑或按系统返回键退出当前页。开关和计时等偏好仅保存在示例应用中。首页末尾的「关于」可以打开仓库、下载页面和问题反馈。

- **日期与时间**　将秒数从 59 滚到 00，分钟保持不变。切换到分钟列时，秒数会自动居中。
- **长列表**　上下滑动 1,000 行，观察顶部百分比和侧边滑块。回到首行下拉或点按刷新。
- **按钮与卡片**　滑到「明日天气」，点按展开详细预报，再点一次收起。

## 文档

| 想了解什么 | 入口 |
| --- | --- |
| 组件用法与交互 | [常用 API](docs/components.md) · [中文示例源码](app/src/main/java/dev/javawear/demo/MainActivity.java) |
| 与 AndroidX 的差异 | [覆盖范围与限制](docs/coverage.md) · [上游源码清单](docs/source-inventory.md) · [滚动与缩放规则](docs/scroll-indicator.md) |
| 视觉效果 | [235 组并排截图与复现步骤](docs/comparison.md) · [逐图误差](docs/visual-report.md) |
| 动画与触觉 | [页面进场、确认勾和系统反馈](docs/feedback.md) |
| 性能 | [方屏列表测试条件和逐轮帧耗时](docs/performance-039.md) |
| 本地开发 | [构建](#从源码构建) · [签名与发布](#自动构建与发布) |

## 在自己的应用中使用

将 [Wear-Material3-Java.aar](https://github.com/Greatgrap/Wear-Material3-Java/releases/latest/download/Wear-Material3-Java.aar) 放入 `app/libs/`，在应用模块的 `build.gradle` 中添加本地依赖。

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

也可以在 XML 中声明按钮。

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

## 从源码构建

使用 Gradle Wrapper 9.6.0、Android Gradle Plugin 9.5.3、Android SDK 36 和 Build Tools 36.0.0。本地构建使用 JDK 25。将 `ANDROID_HOME` 指向 SDK，或在 `local.properties` 配置 `sdk.dir`。

```sh
./gradlew :app:assembleDebug :wear:assembleRelease :app:lintDebug :wear:lintDebug
./gradlew :app:dependencies --configuration debugRuntimeClasspath
```

构建产物为 `app/build/outputs/apk/debug/app-debug.apk` 和 `wear/build/outputs/aar/wear-release.aar`。仓库不跟踪本地 `dist/` 快照。

通过 ADB 安装调试版并启动示例。

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.javawear.demo/.MainActivity
```

## 自动构建与发布

[GitHub Actions](.github/workflows/android.yml) 在推送至 `main` 或提交 PR 时构建 AAR 和 APK、编译设备测试并运行 Lint。模拟器交互与截图对照在本地运行，详见[复现步骤](docs/comparison.md#复现)。

维护者将 `app/build.gradle` 的版本号更新并提交后，推送对应的 `v主版本.次版本.修订号` 标签即可发布。工作流检查标签和 `versionName`，在独立的 `release` 环境签名 APK，验签后发布 AAR、APK 和 `SHA256SUMS`。可在下载目录运行 `sha256sum -c SHA256SUMS` 检查文件。

自行部署时，将 `release` 环境的部署来源限制为 `v*` 标签，设置环境密钥 `ANDROID_KEYSTORE_BASE64`、`ANDROID_STORE_PASSWORD`、`ANDROID_KEY_ALIAS` 和 `ANDROID_KEY_PASSWORD`。密钥库使用单行 Base64 编码。请勿将签名文件或密码提交到仓库。

## 验证范围与差异

已在 Android 8.1 API 27 [方形模拟器](docs/screenshots/home2.png) 和 Android 11 API 30 Wear OS 圆形模拟器上进行运行与交互检查。另在 Android 4.0.2（API 14，ARM）和 4.4.2（API 19，x86）模拟器上验证了 37 个演示页面的创建、布局和绘制。尚未覆盖所有 4.x 小版本和实体设备。未测量与 Compose 的帧耗时、启动速度或功耗差异。

这是独立的 View 实现。方屏与手机上的列表默认保持原始尺寸和不透明度，调用 `screen.getList().setTransformEnabled(true)` 可开启边缘缩放。圆屏列表使用 `ResponsiveTransformationSpec` 默认参数、最近中心锚点与向上取整的变换高度，通过 View 属性移动相邻行。滚动范围、回收和滚轮惯性仍由原生 ListView 管理，不能等同于完整 Compose 测量和物理模型。尚未逐帧对照官方应用。表冠测试用合成输入，低位色和防烧屏使用模拟器预览，真实表冠惯性、硬件触觉、常亮功耗及厂商环境回调仍需真表验证。

许可证见 [LICENSE](LICENSE) 和 [NOTICE](NOTICE)。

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
