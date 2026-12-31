# Wear Material 3 视觉对照

[查看所有场景、各组件的误差分布和未单测项](visual-report.md)。另见[交互核对记录](coverage.md#0330-交互核对)。

每张图片**上方是 AndroidX 参考图，下方是 Java View 绘制结果**，中间隔 4 像素，原图未拉伸。参考图来自 [AndroidX support-golden 固定提交](https://android.googlesource.com/platform/frameworks/support-golden/+/44c0d53172424ac5dd21d15ad36e011feb8f638a/wear/compose/compose-material3/)，不是在模拟器上运行 Compose 生成的。它和 Google Maven 1.8.0-beta01 源码基准分别锁定，不保证来自同一个构建。

Android 11 模拟器，420 dpi，字体缩放 1，黑色背景，软件 Canvas。按参考图宽高约束 View，底部按钮裁掉上下各 8px 的外边距。数字是原图 RGB 三通道绝对差的平均值，范围 0–255，越低越好。背景面积也计入均值，不代表总体还原度。该测试不衡量固有尺寸、手势、动画或其他字体环境。

| 场景 | 尺寸 | RGB 平均绝对误差 |
| --- | --- | ---: |
| 填充按钮 | 307 × 137 | 1.311 |
| 禁用填充按钮 | 307 × 137 | 0.529 |
| 描边按钮 | 375 × 137 | 1.572 |
| 分段滑块（1/3） | 1080 × 137 | 0.164 |
| 底部按钮 | 504 × 147 | 2.288 |
| 底部按钮（可用高度 40dp） | 504 × 89 | 1.896 |
| 底部按钮（可用高度 30dp） | 504 × 63 | 0.334 |
| 底部按钮（可用高度 10dp，完全淡出） | 504 × 10 | 0.000 |
| 特小底部按钮 | 504 × 121 | 2.720 |
| 中底部按钮 | 504 × 184 | 1.899 |
| 大底部按钮 | 504 × 252 | 1.362 |
| 24 小时时间选择器 | 504 × 504 | 0.414 |
| 12 小时及 AM/PM | 504 × 504 | 0.664 |
| 24 小时含秒 | 504 × 504 | 0.470 |
| 日期（月、日、年） | 504 × 504 | 1.077 |
| 时长（时、分、秒） | 504 × 504 | 0.799 |
| 步进器（无中央内容） | 504 × 504 | 0.057 |
| 步进器（整体禁用） | 504 × 504 | 0.035 |
| 步进器（146dp 中央按钮） | 504 × 504 | 0.733 |
| 步进器（减号禁用） | 504 × 504 | 0.047 |
| 步进器（加号禁用） | 504 × 504 | 0.044 |
| 短标题确认对话框 | 504 × 504 | 0.744 |
| 成功反馈 | 504 × 504 | 1.286 |
| 通用失败反馈 | 504 × 504 | 0.966 |

![填充按钮](comparisons/button_enabled.png)
![禁用填充按钮](comparisons/button_disabled.png)
![描边按钮](comparisons/button_outlined_enabled.png)

![分段滑块](comparisons/slider_segmented.png)

![底部按钮](comparisons/edge_button_default.png)

![40dp](comparisons/edge_button_small_slightly_limited.png)
![30dp](comparisons/edge_button_small_space_limited.png)

<img src="comparisons/edge_button_large.png" width="320" alt="大底部按钮"> <img src="comparisons/timePicker24h_withoutSeconds_SMALL.png" width="240" alt="24 小时时间选择器">

<img src="comparisons/timePicker12h_SMALL.png" width="210" alt="12 小时制"> <img src="comparisons/timePicker24h_withSeconds_SMALL.png" width="210" alt="时分秒"> <img src="comparisons/datePicker_monthDayYear_SMALL.png" width="210" alt="日期"> <img src="comparisons/durationPicker_hoursMinutesSeconds_SMALL.png" width="210" alt="时长">

<img src="comparisons/stepper_no_content_SMALL.png" width="210" alt="空白步进器"> <img src="comparisons/stepper_with_content_SMALL.png" width="210" alt="中间带按钮"> <img src="comparisons/stepper_disabled_SMALL.png" width="210" alt="步进器禁用">

0.41.0 共对照 235 个场景，包含上表的 24 项、7 项列表标题、4 项圆形切换按钮、26 项卡片、4 项按钮组、39 项按钮补充场景、38 项进度指示器、17 项滑块补充场景、28 项选择器补充场景及 48 项选择控件。除明确标注的中文和日文场景，其余截图使用 en-US。

新增的主题、弧形文字、页面与手势入口由 `ScaffoldChecks` 单独检查，覆盖局部主题继承和隔离、21 套文字样式、上下弧的分段颜色、右滑取消与提交、时钟交接、空闲恢复和页码保存。它们没有增加官方参考图数量。

成功对勾按动画进度从 0 到 1 取 61 帧。除横向空列检查外，还对中心区域中可见笔画做八邻域连通性检查，防止斜线中出现断点。这里验证的是软件绘制的连通性，未与官方动画逐帧对齐。连接失败、自定义图标与多行确认也不计入上述 235 项。

独立指示器另用 `OverlayChecks` 检查。对照内置与独立页码在横纵分页拖动中的渲染，比较原生滚动容器快速反向与手动输入的滑块位置，检查内容清空、步进器固定范围和解除绑定。这些属于应用内部回归测试。

单手手势提示不在这 235 张参考图内。`GestureChecks` 单独检查双捏和转腕关键帧、左右手镜像、重播超时、离开页面清理和触摸打断。这些检查无法衡量动画与官方版本的逐帧差异。

## 列表标题

官方参考图只包含标题内容。对照时移除外层内边距和最小高度，保留图标及其与文字之间的 6dp 间隔。多行参考图均需恰好换成两行，且文字完整。下表链接到上下对照图。

| 标题 | 从左到右 | 从右到左 |
| --- | ---: | ---: |
| 主标题 | [0.027](comparisons/listheader.png) | — |
| 多行主标题 | [0.002](comparisons/listheader_multiline.png) | — |
| 分组标题 | [1.107](comparisons/listsubheader_textonly.png) | [2.048](comparisons/listsubheader_textonly_rtl.png) |
| 多行分组标题 | [0.819](comparisons/listsubheader_textonly_multiline.png) | — |
| 带图标的分组标题 | [0.873](comparisons/listsubheader_text_and_icon.png) | [1.331](comparisons/listsubheader_text_and_icon_rtl.png) |

另用 160dp 宽的完整控件检查最小高度、内边距、图标移除及长文字第三行的省略号。420 dpi、字体缩放为 1 时，主标题和分组标题相邻两行的基线距离分别为 48px 和 42px。对照工具会在任一标题的 RGB 平均绝对误差超过 2.5 时报告失败。仍有少量字形差异，尤其是从右向左排列的纯文字分组标题。

## 圆形切换按钮

每对控件左侧选中、右侧未选中。按压图的前一对使用 `ANIMATED`，后一对使用 `VARIANT`。每个控件单独获取焦点后并排绘制，按压截图固定在目标形状，未测量过渡时间。

| 内容 | 静止 | 按压 |
| --- | ---: | ---: |
| 图标 | [1.407](comparisons/icon_toggle_button_inset_focus_ring.png) | [1.857](comparisons/icon_toggle_button_animated_shapes_inset_focus_ring.png) |
| 文字 | [2.058](comparisons/text_toggle_button_inset_focus_ring.png) | [2.455](comparisons/text_toggle_button_animated_shapes_inset_focus_ring.png) |

![图标切换按钮按压对照](comparisons/icon_toggle_button_animated_shapes_inset_focus_ring.png)

设备测试还检查点击回调顺序、重复赋值、禁用、恢复选中状态、连续切换后开启减少动态效果。焦点环边缘、文字和按压着色仍有细微差异。

## 卡片

下表数值链接到对应的对照图。标题卡片有正文时，时间与标题并排。省略正文时，时间位于标题上方。应用卡片单独显示应用图标、名称和时间。禁用卡片保留配色，停止响应点击。

| 场景 | 从左到右 | 从右到左 |
| --- | ---: | ---: |
| title_card_Time_Subtitle_Content | [1.586](comparisons/title_card_Time_Subtitle_Content_Ltr.png) | [1.225](comparisons/title_card_Time_Subtitle_Content_Rtl.png) |
| title_card_Time_NoSubtitle_Content | [2.026](comparisons/title_card_Time_NoSubtitle_Content_Ltr.png) | [1.264](comparisons/title_card_Time_NoSubtitle_Content_Rtl.png) |
| title_card_NoTime_Subtitle_Content | [1.274](comparisons/title_card_NoTime_Subtitle_Content_Ltr.png) | [0.883](comparisons/title_card_NoTime_Subtitle_Content_Rtl.png) |
| title_card_NoTime_NoSubtitle_Content | [1.596](comparisons/title_card_NoTime_NoSubtitle_Content_Ltr.png) | [0.793](comparisons/title_card_NoTime_NoSubtitle_Content_Rtl.png) |
| title_card_Time_Subtitle_NoContent | [0.387](comparisons/title_card_Time_Subtitle_NoContent_Ltr.png) | [0.773](comparisons/title_card_Time_Subtitle_NoContent_Rtl.png) |
| title_card_Time_NoSubtitle_NoContent | [0.377](comparisons/title_card_Time_NoSubtitle_NoContent_Ltr.png) | [0.641](comparisons/title_card_Time_NoSubtitle_NoContent_Rtl.png) |
| title_card_NoTime_Subtitle_NoContent | [0.476](comparisons/title_card_NoTime_Subtitle_NoContent_Ltr.png) | [0.592](comparisons/title_card_NoTime_Subtitle_NoContent_Rtl.png) |
| title_card_NoTime_NoSubtitle_NoContent | [0.320](comparisons/title_card_NoTime_NoSubtitle_NoContent_Ltr.png) | [0.171](comparisons/title_card_NoTime_NoSubtitle_NoContent_Rtl.png) |
| app_card_Enabled | [1.890](comparisons/app_card_Enabled_Ltr.png) | [1.705](comparisons/app_card_Enabled_Rtl.png) |
| card_Enabled | [1.591](comparisons/card_Enabled_Ltr.png) | [1.430](comparisons/card_Enabled_Rtl.png) |
| app_card_Disabled | [1.890](comparisons/app_card_Disabled_Ltr.png) | [1.705](comparisons/app_card_Disabled_Rtl.png) |
| title_card_Disabled | [2.062](comparisons/title_card_Disabled_Ltr.png) | [1.286](comparisons/title_card_Disabled_Rtl.png) |
| card_Disabled | [1.591](comparisons/card_Disabled_Ltr.png) | [1.430](comparisons/card_Disabled_Rtl.png) |

## 按钮组

同一台圆屏模拟器，左图为静止，右图为按住中间按钮。按钮从 200px 增至 236px，左右各缩小 18px。放开后宽度复原。

<img src="screenshots/button-group-rest.png" width="210" alt="静止按钮组"> <img src="screenshots/button-group-pressed.png" width="210" alt="按压中间按钮">

对照图使用 504 × 49px 的布局，左右各留 26px，按钮之间间隔 11px。每项按权重独立取整，所以两个等宽项合计会比可分配宽度多 1px。以下四组对照只检查静止布局。标签采用系统默认字体，字形边缘仍有差异。

| 场景 | 按钮宽度（px） | RGB 平均绝对误差 |
|---|---|---:|
| [两个等宽](comparisons/button_group_2_items.png) | 221、221 | 0.965 |
| [两个，权重 1∶2](comparisons/button_group_2_items_different_sizes.png) | 147、294 | 0.965 |
| [三个等宽](comparisons/button_group_3_items.png) | 143、143、143 | 0.758 |
| [三个，权重 1∶2∶3](comparisons/button_group_3_items_different_sizes.png) | 72、143、215 | 1.393 |

API 27 方屏和 API 30 圆屏上的交互测试另行检查中间按钮中心、边缘按钮的相邻挤压、取消、快点回弹、减少动态效果、移出窗口后恢复。测量测试覆盖右到左布局、最小宽度、隐藏子项和极窄容器。

## 按钮补充对照

下表的 39 个数值链接到对应的 AndroidX 和 Java 截图。紧凑按钮裁掉透明的触摸边距。独立图标采用 24dp 的 home，纯图标和色调图标的启用态按参考图指定白色和灰紫色。焦点环截图并排显示四个独立获得焦点的控件。

| 按钮 | 启用 | 禁用 |
|---|---:|---:|
| 透明图标 | [0.029](comparisons/icon_button_enabled.png) | [0.011](comparisons/icon_button_disabled.png) |
| 填充图标 | [0.730](comparisons/filled_icon_button_enabled.png) | [0.124](comparisons/filled_icon_button_disabled.png) |
| 色调图标 | [0.170](comparisons/filled_tonal_icon_button_enabled.png) | [0.124](comparisons/filled_tonal_icon_button_disabled.png) |
| 描边图标 | [1.030](comparisons/outlined_icon_button_enabled.png) | [0.352](comparisons/outlined_icon_button_disabled.png) |
| 紧凑透明图标 | [0.107](comparisons/compact_icon_button_enabled.png) | [0.043](comparisons/compact_icon_button_disabled.png) |
| 紧凑填充图标 | [0.795](comparisons/filled_compact_icon_button_enabled.png) | [0.207](comparisons/filled_compact_icon_button_disabled.png) |
| 紧凑色调图标 | [0.218](comparisons/filled_tonal_compact_icon_button_enabled.png) | [0.207](comparisons/filled_tonal_compact_icon_button_disabled.png) |
| 紧凑描边图标 | [1.206](comparisons/outlined_compact_icon_button_enabled.png) | [0.428](comparisons/outlined_compact_icon_button_disabled.png) |
| 透明文字 | [0.887](comparisons/text_button_enabled.png) | [0.341](comparisons/text_button_disabled.png) |
| 填充文字 | [1.469](comparisons/filled_text_button_enabled.png) | [0.401](comparisons/filled_text_button_disabled.png) |
| 色调文字 | [0.855](comparisons/filled_tonal_text_button_enabled.png) | [0.401](comparisons/filled_tonal_text_button_disabled.png) |
| 描边文字 | [1.881](comparisons/outlined_text_button_enabled.png) | [0.680](comparisons/outlined_text_button_disabled.png) |
| 紧凑图文按钮 | [2.884](comparisons/compact_button_enabled.png) | [1.209](comparisons/compact_button_disabled.png) |

| 长按钮 | 图文起始对齐 | 纯文字居中 |
|---|---:|---:|
| 填充 | [0.793](comparisons/button_icon_and_label_start_aligned.png) | [0.566](comparisons/button_label_only_center_aligned.png) |
| 透明 | [0.900](comparisons/child_button_icon_and_label_start_aligned.png) | [0.662](comparisons/child_button_label_only_center_aligned.png) |
| 紧凑 | [0.964](comparisons/compact_button_icon_and_label_start_aligned.png) | [0.405](comparisons/compact_button_label_only_center_aligned.png) |
| 色调 | [0.716](comparisons/filled_tonal_button_icon_and_label_start_aligned.png) | [0.533](comparisons/filled_tonal_button_label_only_center_aligned.png) |
| 描边 | [0.962](comparisons/outlined_tonal_button_icon_and_label_start_aligned.png) | [0.723](comparisons/outlined_tonal_button_label_only_center_aligned.png) |

禁用描边按钮 [0.639](comparisons/button_outlined_disabled.png)，图标按钮焦点环 [1.592](comparisons/icon_button_inset_focus_ring.png)，文字按钮焦点环 [2.095](comparisons/text_button_inset_focus_ring.png)。焦点环的圆周、间隔和描边仍有偏差。0.41.0 中带中央按钮的步进器误差由 0.785 降到 0.733，禁用步进器由 0.065 降到 0.035。

<img src="comparisons/compact_button_enabled.png" width="320" alt="紧凑图文按钮"> <img src="comparisons/text_button_inset_focus_ring.png" width="360" alt="圆形文字按钮焦点环">

## 进度指示器

点击数值查看原图。直线用 599 × 599 画布，圆环按 192dp 和 228dp 屏宽分别绘制。80dp 紧凑分段环使用白底。静态图只检查加载弧的起始帧。

| 直线 | RGB 平均绝对误差 |
|---|---:|
| 1% | [0.006](comparisons/linear_progress_indicator_1_percent.png) |
| 50% 禁用 | [0.006](comparisons/linear_progress_indicator_50_percent_disabled.png) |
| 50% | [0.006](comparisons/linear_progress_indicator_50_percent.png) |
| 95% | [0.005](comparisons/linear_progress_indicator_95_percent.png) |
| 自定义颜色 | [0.003](comparisons/linear_progress_indicator_custom_color.png) |
| 空进度 | [0.004](comparisons/linear_progress_indicator_empty.png) |
| 满进度 | [0.004](comparisons/linear_progress_indicator_full.png) |
| 从右向左 | [0.006](comparisons/linear_progress_indicator_rtl.png) |

| 圆环和弧线 | 小屏 | 大屏 |
|---|---:|---:|
| 自定义颜色 | [0.048](comparisons/progress_indicator_custom_color_SMALL.png) | [0.056](comparisons/progress_indicator_custom_color_LARGE.png) |
| 禁用 | [0.050](comparisons/progress_indicator_disabled_SMALL.png) | [0.059](comparisons/progress_indicator_disabled_LARGE.png) |
| 全屏 | [0.085](comparisons/progress_indicator_fullscreen_SMALL.png) | [0.066](comparisons/progress_indicator_fullscreen_LARGE.png) |
| 120% | [0.132](comparisons/progress_indicator_overflow_SMALL.png) | [0.118](comparisons/progress_indicator_overflow_LARGE.png) |
| 120% 禁用 | [0.047](comparisons/progress_indicator_overflow_disabled_SMALL.png) | [0.050](comparisons/progress_indicator_overflow_disabled_LARGE.png) |
| 1% | [0.035](comparisons/progress_indicator_small_value_SMALL.png) | [0.028](comparisons/progress_indicator_small_value_LARGE.png) |
| 独立分段 | [0.588](comparisons/segmented_progress_indicator_on_off_SMALL.png) | [0.511](comparisons/segmented_progress_indicator_on_off_LARGE.png) |
| 独立分段禁用 | [0.235](comparisons/segmented_progress_indicator_on_off_disabled_SMALL.png) | [0.204](comparisons/segmented_progress_indicator_on_off_disabled_LARGE.png) |
| 分段 120% | [0.339](comparisons/segmented_progress_indicator_overflow_SMALL.png) | [0.291](comparisons/segmented_progress_indicator_overflow_LARGE.png) |
| 分段 120% 禁用 | [0.129](comparisons/segmented_progress_indicator_overflow_disabled_SMALL.png) | [0.118](comparisons/segmented_progress_indicator_overflow_disabled_LARGE.png) |
| 紧凑分段 | [0.491](comparisons/segmented_progress_indicator_small_size_SMALL.png) | [0.373](comparisons/segmented_progress_indicator_small_size_LARGE.png) |
| 紧凑独立分段 | [0.563](comparisons/segmented_progress_indicator_small_size_binary_SMALL.png) | [0.432](comparisons/segmented_progress_indicator_small_size_binary_LARGE.png) |
| 分段 50% | [0.817](comparisons/segmented_progress_indicator_with_progress_SMALL.png) | [0.822](comparisons/segmented_progress_indicator_with_progress_LARGE.png) |
| 分段 50% 禁用 | [0.337](comparisons/segmented_progress_indicator_with_progress_disabled_SMALL.png) | [0.344](comparisons/segmented_progress_indicator_with_progress_disabled_LARGE.png) |
| 加载弧起始帧 | [0.011](comparisons/arc_progress_indicator_starts_empty_SMALL.png) | [0.005](comparisons/arc_progress_indicator_starts_empty_LARGE.png) |

分段 50% 的差异最明显。Java 版沿用 1.8.0-beta01 源码中已完成段增加 1px 描边的处理，参考图的描边较细，半段终点也有偏移。跨圈动画另在 API 27 方屏和 API 30 圆屏模拟器检查整圈、反向、中断和减少动态效果。未做逐帧对照。

下面是圆屏演示应用切换到 220% 和点亮第二段后的画面。

<img src="screenshots/progress-overflow.png" width="210" alt="跨圈进度"> <img src="screenshots/progress-segments.png" width="210" alt="独立分段">

## 滑块补充对照

加上上表的分段滑块，共 18 张 1080 × 137 滑块对照图。点击场景名可查看原图。内嵌焦点环的描边和半透明刻度仍有差异。整数与小数示例使用整数位置映射到对应的值域。

| 场景 | RGB 平均绝对误差 |
|---|---:|
| [连续轨道](comparisons/slider_not_segmented.png) | 0.107 |
| [连续轨道禁用](comparisons/slider_not_segmented_disabled.png) | 0.050 |
| [从右到左](comparisons/slider_rtl.png) | 0.165 |
| [分段禁用](comparisons/slider_segmented_disabled.png) | 0.073 |
| [下限减号禁用](comparisons/slider_with_decrease_button_disabled.png) | 0.249 |
| [上限加号禁用](comparisons/slider_with_increase_button_disabled.png) | 0.103 |
| [按总档数设置，最大值](comparisons/slider_steps_overload_max_value.png) | 0.076 |
| [按总档数设置，最小值](comparisons/slider_steps_overload_min_value.png) | 0.196 |
| [整数首段常显，最大值](comparisons/slider_int_show_minimum_segment_max_value.png) | 0.076 |
| [整数首段常显，最小值](comparisons/slider_int_show_minimum_segment_min_value.png) | 0.196 |
| [小数首段常显，最大值](comparisons/slider_float_show_minimum_segment_max_value.png) | 0.078 |
| [小数首段常显，最小值](comparisons/slider_float_show_minimum_segment_min_value.png) | 0.251 |
| [自定义图标](comparisons/slider_custom_icons.png) | 0.104 |
| [自定义图标禁用](comparisons/slider_custom_icons_disabled.png) | 0.059 |
| [内嵌焦点环](comparisons/slider_inset_focus_ring.png) | 0.696 |
| [自定义颜色禁用](comparisons/slider_segmented_with_custom_colors_disabled.png) | 0.096 |
| [自定义颜色](comparisons/slider_segmented_with_custom_colors.png) | 0.107 |

![自定义按钮图标](comparisons/slider_custom_icons.png)
![从右到左](comparisons/slider_rtl.png)
![焦点环](comparisons/slider_inset_focus_ring.png)

`SliderChecks` 在 API 27 和 API 30 的测试窗口中验证短按、重复触发、长按释放、边界停止、移出按钮、取消手势、禁用后重新启用、中间拖动、RTL 按钮和方向键、带负数的小数范围以及无障碍调节动作。测试使用合成事件，未验证真表触觉或 TalkBack 朗读。

在圆屏演示应用中，长按加号将主进度从 40% 调至 80%，点按一次将播放速度从 1.00× 调至 1.25×。下图为演示应用截图。

<img src="screenshots/slider-speed.png" width="232" alt="滑块示例页面">

## 日期、时间和时长的补充对照

小屏使用 192dp，大屏使用 228dp。点击场景名查看上下对照。时间选择器按系统格式排列时段，选中时段时标题留空，读屏描述保留。中日文字重与官方参考图仍有差别。

| 场景 | 尺寸 | RGB 平均绝对误差 |
|---|---:|---:|
| [日月年，选中日](comparisons/datePicker_dayMonthYear_SMALL.png) | 504 × 504 | 0.426 |
| [日月年，选中月](comparisons/datePicker_dayMonthYear_monthFocused_SMALL.png) | 504 × 504 | 1.857 |
| [日月年，选中年](comparisons/datePicker_dayMonthYear_yearFocused_SMALL.png) | 504 × 504 | 1.751 |
| [年月日，选中年](comparisons/datePicker_yearMonthDay_SMALL.png) | 504 × 504 | 0.797 |
| [日期上限](comparisons/datePicker_dayMonthYear_maxDate.png) | 504 × 504 | 0.401 |
| [日期下限](comparisons/datePicker_dayMonthYear_minDate.png) | 504 × 504 | 0.420 |
| [仅一天可选](comparisons/datePicker_dayMonthYear_single_day_valid.png) | 504 × 504 | 0.875 |
| [仅一年可选](comparisons/datePicker_yearMonthDay_single_year_option.png) | 504 × 504 | 0.941 |
| [日月年，选中日](comparisons/datePicker_dayMonthYear_LARGE.png) | 599 × 599 | 0.340 |
| [月日年，选中月](comparisons/datePicker_monthDayYear_LARGE.png) | 599 × 599 | 0.572 |
| [年月日，选中年](comparisons/datePicker_yearMonthDay_LARGE.png) | 599 × 599 | 1.720 |
| [日月年，选中月](comparisons/datePicker_dayMonthYear_monthFocused_LARGE.png) | 599 × 599 | 1.004 |
| [日月年，选中年](comparisons/datePicker_dayMonthYear_yearFocused_LARGE.png) | 599 × 599 | 1.523 |
| [12 小时制](comparisons/timePicker12h_LARGE.png) | 599 × 599 | 0.941 |
| [时分秒](comparisons/timePicker24h_withSeconds_LARGE.png) | 599 × 599 | 0.395 |
| [时分](comparisons/timePicker24h_withoutSeconds_LARGE.png) | 599 × 599 | 0.392 |
| [中文下午](comparisons/timePicker12h_chinese_SMALL.png) | 504 × 504 | 1.688 |
| [中文下午](comparisons/timePicker12h_chinese_LARGE.png) | 599 × 599 | 2.169 |
| [日文下午](comparisons/timePicker12h_japanese_SMALL.png) | 504 × 504 | 2.070 |
| [日文下午](comparisons/timePicker12h_japanese_LARGE.png) | 599 × 599 | 2.794 |
| [午夜 12 时](comparisons/timePicker12h_displays12_SMALL.png) | 504 × 504 | 0.460 |
| [午夜 12 时](comparisons/timePicker12h_displays12_LARGE.png) | 599 × 599 | 0.890 |
| [时长，选中分](comparisons/durationPicker_hoursMinutesSeconds_minutesFocused_SMALL.png) | 504 × 504 | 0.614 |
| [时长，选中分](comparisons/durationPicker_hoursMinutesSeconds_minutesFocused_LARGE.png) | 599 × 599 | 0.915 |
| [时长，选中秒](comparisons/durationPicker_hoursMinutesSeconds_secondsFocused_SMALL.png) | 504 × 504 | 0.764 |
| [时长，选中秒](comparisons/durationPicker_hoursMinutesSeconds_secondsFocused_LARGE.png) | 599 × 599 | 0.713 |
| [时长，初始零值越界](comparisons/durationPicker_minimumDuration_initialZeroInvalidState_SMALL.png) | 504 × 504 | 0.634 |
| [时长，初始零值越界](comparisons/durationPicker_minimumDuration_initialZeroInvalidState_LARGE.png) | 599 × 599 | 0.407 |

## 0.41.0 图标和交互

- 对照 1.8.0-beta01 的 internal/Icons.kt、AlertDialog.kt 和 Stepper.kt，调整勾、关闭、前进及加减路径和按钮居中。首页入口图标选自 Google Material Symbols Rounded，具体图标由示例应用选用。
- TimePicker.kt 只给小时、分钟、秒等数字列显示标题。选中上午或下午时标题留空，读屏仍能获取当前时段。标题使用近似官方 FadeLabel 的淡出淡入曲线。
- CircularProgressIndicator.kt 在满值后留出 5% 的绘制行程。Java 版用它连续缩小完整圆环的缺口，对外进度仍为 100%。测试覆盖回拖、切换溢出模式和缺口变化。
- 日期越界时直接从行间位置吸附到有效项，避免先对齐无效项再回滚。交互测试覆盖跨月、反向绕回和减少动态效果。

## 日期边界与窄屏测试

在测试窗口中从 2024 年 1 月 31 日连续滚到 3 月，确认选中日期仍为 31 日。另将可选范围限制为 2 月 20 日至 3 月 10 日，检查月份越界回正、3 月 11 日禁止确认、回到 3 月 10 日后确认回调的值。还覆盖单日范围、拒绝反向范围、恢复到新的范围和字段顺序。

在 180dp 宽度下检查「下午」两个字能完整放入同一行。下列图片是 Java View 测试截图，未计入官方对照场景。

| 测试环境 | 180dp 时段文字 | 日期上限 |
|---|---|---|
| API 30 | ![时段](screenshots/narrowPeriod-5554.png) | ![日期](screenshots/boundedMarch-5554.png) |
| API 27 | ![时段](screenshots/narrowPeriod-5556.png) | ![日期](screenshots/boundedMarch-5556.png) |

## 选择控件

每种组合包含选中和未选中、启用和禁用、从左到右和从右到左共 8 个场景。0.23.3 调整了开关轨道和两行文字的位置。48 张图的 RGB 平均绝对误差均值从 1.624 降至 0.576。文字边缘、开关轮廓和禁用图标仍有差异。[全部对照图](comparisons/)按 AndroidX 场景名保存。

交互测试检查两种布局方向下分隔空隙和两侧边界的触摸分发、无操作标签的焦点、单选状态保持及按钮切换类型后选中标记的显示。

| 类型 | 场景数 | 最小误差 | 最大误差 |
|---|---:|---:|---:|
| 整行开关 | 8 | 0.290 | 0.893 |
| 分区开关 | 8 | 0.294 | 1.691 |
| 整行复选 | 8 | 0.251 | 0.584 |
| 分区复选 | 8 | 0.260 | 1.414 |
| 整行单选 | 8 | 0.221 | 0.571 |
| 分区单选 | 8 | 0.262 | 1.157 |

<img src="comparisons/split_toggle_button_checked_switch.png" width="320" alt="分区开关"> <img src="comparisons/split_toggle_button_unchecked_checkbox_rtl.png" width="320" alt="从右到左的分区复选框">
<img src="comparisons/radio_button_selected.png" width="320" alt="单选"> <img src="comparisons/disabled_split_radio_button_selected.png" width="320" alt="禁用分区单选">

## 中文滚轮和确认动画

下列单帧取自 Java View。测试 Activity 在 API 30 圆屏和 API 27 方屏上使用简体中文，先从上午 8 点滚到下午 8 点再切换到小时。日期从 2024 年 1 月 31 日滚到 2 月，检查日数限制为 29，切到下一列，再点回月份。年/月/日、月/日/年、日/月/年三种顺序都执行该流程。测试检查选中行的顶边、可见性、行数以及文字中心与列中心的距离，文字容差为行高的 8%。两台模拟器上未复现用户设备的整行下移，仍需在该设备的系统字体下复核。

| 屏幕 | 切到小时 | 选中月份 | 切到日期 | 返回月份 |
|---|---|---|---|---|
| 圆屏 | ![下午](screenshots/periodAfterSwitch-5554.png) | ![二月](screenshots/monthBeforeSwitchYEAR_MONTH_DAY-5554.png) | ![二十九日](screenshots/monthAfterSwitchYEAR_MONTH_DAY-5554.png) | ![回到二月](screenshots/monthReturnYEAR_MONTH_DAY-5554.png) |
| 方屏 | ![下午](screenshots/periodAfterSwitch-5556.png) | ![二月](screenshots/monthBeforeSwitchYEAR_MONTH_DAY-5556.png) | ![二十九日](screenshots/monthAfterSwitchYEAR_MONTH_DAY-5556.png) | ![回到二月](screenshots/monthReturnYEAR_MONTH_DAY-5556.png) |

成功勾使用官方 AAR 中 `wear_m3c_check_animation.xml` 的路径、变换和插值曲线。延迟 100 毫秒后，沿同一路径在 267 毫秒内完成绘制。背景保留自身的 470 毫秒时间轴。对背景时间轴均匀取 61 个位置，检查初始帧为空，后续勾的前景像素在水平方向连续。下图依次为约 16、55、110、235 毫秒处的采样。这里只检查软件绘制结果，未测量硬件帧率或逐帧匹配官方动画。

<img src="screenshots/checkFrame2-5554.png" width="155" alt="采样 2"> <img src="screenshots/checkFrame7-5554.png" width="155" alt="采样 7"> <img src="screenshots/checkFrame14-5554.png" width="155" alt="采样 14"> <img src="screenshots/checkFrame30-5554.png" width="155" alt="采样 30">

限时训练覆盖初始越界、跨过 00 选择最近有效秒数、回正中切列、恢复选中值。另检查时分模式的取整、99 小时上限与等距时的方向。

## 滚轮跨界与切列

0.21.1 在 [WheelGestures](../app/src/androidTest/java/dev/javawear/demo/WheelGestures.java) 中通过选择器入口派发触摸事件。Android 4.4.2 上曾复现第一指停在小时列、第二指在秒列滑动时，第一指先抬起导致小时从 23 误变为 22。新增测试覆盖以下情况。

- 23:59:59 的秒列双向跨界，分钟与小时不变。
- 秒列快速滑动后立即滑分钟列，两列分别从 59 到 00，小时不进位。
- 第一指先抬起，余下的第二指继续移动，三列仍保持 23:00:00。
- 新手势中两指反向移动，第二指先抬起，只有第一指控制的小时列从 23 变为 22。

每步连续检查五次，要求每列的数值、居中行文字和行顶位置都正确。使用下方页面检查命令可复现。

在 API 27 方屏和 API 30 圆屏的测试 Activity 中启动惯性滚动，先后切换到分钟和秒，在切列当帧及延迟后检查旧列的数值和行位置。另从 23:59:59 开始，用触摸事件双向跨过秒的 59 和 00，验证分钟和小时保持原值。中断手势后检查三列中央都有对应数字，距预期位置为 0 像素。

下面是圆屏演示应用上的实际滑动结果。秒从 59 变为 00，分钟仍为 30。

<img src="screenshots/seconds-59.png" width="210" alt="14 时 30 分 59 秒"> <img src="screenshots/seconds-00.png" width="210" alt="14 时 30 分 00 秒">

`GoldenCapture` 还检查进场首帧、横纵分页半程缩放和取消、步进器边界、闰日、日期逐列确认、时长范围及滚轮文字可见性。这些检查不评价动画流畅性。测试使用模拟的圆屏资源配置，方形设备原生布局另用示例应用检查。

对话框对照使用静止的内容布局，不包含窗口过渡和触觉反馈。

<img src="comparisons/alertContent_shortTitle_confirmDismissButtons_SMALL_TLC.png" width="220" alt="确认对话框"> <img src="comparisons/successConfirmation_icon_text_SMALL.png" width="220" alt="成功反馈"> <img src="comparisons/failureConfirmation_generic_icon_text_SMALL.png" width="220" alt="失败反馈">

仍可见文字宽度和边缘抗锯齿差异。上游 `EdgeButtonScreenshotTest` 使用 `BasicText("Text")`；Java 使用控件默认的 LabelMedium，文字比参考图更宽。

## Android 4.4 成功提示

| 0.23.0 正式版 | 0.23.1 修复版 |
| --- | --- |
| <img src="screenshots/check-before-android44.png" width="200" alt="只有紫色背景和同步成功文字"> | <img src="screenshots/check-after-android44.png" width="200" alt="紫色背景中央显示完整勾号"> |

在同一台 Android 4.4.2 模拟器上打开「对话框」中的成功反馈，约 1.25 秒后截取屏幕。旧版在软件画布测试中可以画出勾号，但实际窗口没有显示。API 20 及以下现在按 [PathMeasure.getSegment 文档](https://developer.android.com/reference/android/graphics/PathMeasure#getSegment(float,%20float,%20android.graphics.Path,%20boolean)) 的建议给截取的路径追加零长度线段。回归时还应确认保存时间后的成功提示也显示完整的勾号。

## 手机接续与字体动画

`PhoneAndTextChecks` 在 API 27 和 30 上采样手机提示的 0、1800、3999 毫秒三帧，检查进度与颜色变化。减少动态效果时，0 和 3000 毫秒的图像应相同。另在弹窗提前取消后重用同一实例，检查旧定时器不会关闭新窗口，每次关闭只回调一次。计时测试使用系统默认无障碍超时设置。

字体测试固定字号，检查起点、中点与终点的字形变化及测量尺寸，另检查减少动态效果、恢复进度、混排和空字符串。官方 AnimatedText 从 API 31 起使用逐字形定位。本项目用 Android 文字布局绘制单行文本，API 26 起使用内置字体的字重和字宽轴，低版本近似显示。两项新功能都未计入 235 组静态对照，尚未逐帧核对官方实现。

## 下拉刷新

`RefreshChecks` 在可见的 Activity 中向列表发送触摸事件，检查刚好达到阈值时松手不触发、超过阈值后回拉、取消、第二根手指加入、禁用、自定义阈值、一次刷新期间重复下拉、回调拒绝刷新、横向拖动、反向交还列表和列表中段下拉。测试关闭补间动画，直接核对位移和回调次数。

默认阈值按 34dp 取整后计算。扣除触摸容差，手指位移的半值与阈值之比为 1、2、4 时，指示器的距离比例分别为 1、1.75、2。圆屏演示另用系统滑动手势检查刷新过程、计数和右滑返回。[演示截图](../CHANGELOG.md#0260-下拉刷新)未计入官方参考图对照，尚未逐帧测量弹簧动画。

## 加载占位

在 Android 8.1 方屏模拟器上，连续截取 16 帧检查两个占位区域。两行中央的红色通道在静止时均为 71，扫光经过时同帧达到 133 和 135。切换到内容后，按钮和下方滑块保持原位。截图来自演示应用，未计入 235 组官方图像对照。

自动化测试在可见窗口中检查占位圆角、内容遮挡、触摸分发、键盘焦点、无障碍子节点、减少动态效果和快速切换后的最终尺寸。没有测量实体设备的功耗或 TalkBack 播报。

## 列表时钟、弹窗与选择器

0.23.3 移除了列表和弹窗滚动条的位置补间。旧实现在每帧重新启动 500 毫秒的动画，滚动位置从 0 变为 25% 后，滑块中心在圆屏测试中仍停在第 203 像素。现在只保留停滚后的淡出。单独的数值指示器仍使用原有动画。

`GoldenCapture` 在可见的 Activity 中，连续给滚动条传入 0%、25%、50%、75%、100%、50%、0%，中途不等待下一帧。逐次读取亮色滑块的像素中心，检查每次移动方向以及首尾位置。测试覆盖绘制同步，不测量设备触屏输入延迟。

<img src="screenshots/picker-values-023.png" width="205" alt="保存后的菜单"> <img src="screenshots/picker-second-023.png" width="205" alt="重新打开后秒列保持 01">

演示应用检查中，将 14:30:00 的秒列改到 01，确认后检查菜单，再结束进程并重启。再次打开时仍为 14:30:01。滑动后直接返回，菜单继续保留已确认的值。

- `ScreenChecks` 给列表添加外部监听器，滚到第 8 个位置。检查滚动回调、时钟隐藏及闲置后的透明度、缩放和位移。
- 秒列循环时，无障碍事件应报告 60 个选项。API 16 起检查单步跨界、非循环边界、禁用状态和切列。另检查中午、午夜和闰日的菜单文案。
- `GoldenCapture` 在 API 27 和 30 模拟器上将合成的表冠事件通过导航容器传给长消息弹窗，检查滚到底部和反向回顶。还检查底部按钮在收起、部分展开及完全展开时的点击行为。

以上为运行和交互检查，未计入 235 组静态对照。无障碍节点和操作通过 Android API 检查，尚未在真表上听取 TalkBack 播报。

## 交互回归

两个模拟器都通过了以下检查。

- 页面栈经过 Parcel 序列化再创建，验证列表偏移、当前页、闰日、时分秒和活动列。未命名的临时页不恢复。
- 双操作滑动、整行触发、取消手势、无障碍次操作及一次性撤销。
- 合成 AXIS_SCROLL 事件，检查列表方向、分页边界以及小幅输入累积。
- 环境模式下检查内容隐藏、低位色抗锯齿关闭、分钟位移和退出恢复。

API 30 圆屏另做了进程回收检查。长列表选中第 13 项进入确认页，将应用切到后台，结束示例进程后重新打开原任务。确认页仍是第 13 项，返回后第 10–15 项保留原位置。环境模式使用手动预览，未在真实硬件上验证系统调度。

## 页面和滚轮手势检查

在 Android 4.0.2、4.4.2、8.1 和 11 模拟器上分别安装同一构建生成的两个调试 APK。以下命令假定只连接了一台测试设备。

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w dev.javawear.demo.test/dev.javawear.demo.LegacySmoke
```

检查输出包含 `pages=23` 和 `INSTRUMENTATION_CODE: -1`。测试将每页挂载至 Activity，在 320 × 320 像素区域内测量和绘制，逐行定位 WearScreen 列表，并检查卡片四侧 12dp 内边距和切换按钮禁用行为。随后运行上述合成手势测试。它不衡量真实触摸采样率、动画流畅度和像素差异。

## 复现

需要 JDK 17+、Android SDK、adb 和 curl。将设备序列号改为本机值。测试进程只使用独立测试包，无需改模拟器分辨率或密度。

```sh
./gradlew :wear:assembleDebugAndroidTest
adb -s emulator-5554 install -r wear/build/outputs/apk/androidTest/debug/wear-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w dev.javawear.md3.test/dev.javawear.md3.GoldenCapture
java tools/CompareGoldens.java emulator-5554
```

`GoldenCapture` 同时检查循环滚轮的 60 → 1 → 60、吸附修正方向和最终中心误差。成功时输出 `INSTRUMENTATION_CODE: -1`。桌面工具首次联网获取固定参考图并按提交号缓存到 `build/reference-images/`，从测试包读取实际截图，写入 `build/comparisons/` 并输出误差。

参考截图：The Android Open Source Project，Apache License 2.0。修改：与本项目的 Java 渲染结果拼接。见 [LICENSE](../LICENSE)。
