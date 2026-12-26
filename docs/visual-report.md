# 官方图与 Java View 分项对比

核对 [覆盖清单](coverage.md) 中的 48 个 Kotlin 文件名均存在于 1.8.0-beta01 源码包。按主测组件归类，235 张[固定版本参考图](comparison.md)覆盖 23 组。组合场景只计一次，空行标记为「未单测」。文件名核对不代表 API 或行为等价。

每个场景等权。RGB MAE 均值 0.711，中位数 0.540，P95 2.026（向上取整），最大 2.884，范围 0–255。

为减少黑底对均值的影响，另列任一通道差值超过 16 的像素数，占两图非纯黑区域并集的比例。组内按像素汇总。纯黑对纯黑没有分母，记为 —。此项会受抗锯齿、字体回退及背景颜色影响。两项指标均排除 4px 分隔条，均不衡量动画、延迟或手感。

在仓库根目录运行 `./gradlew wearReference` 和 `python3 tools/visual_report.py` 可复算，需 Pillow 和 NumPy。

| 官方源码 | 图数 | 平均 MAE | 差值 >16 | 最大误差场景 |
| --- | ---: | ---: | ---: | --- |
| AnimatedText | 0 | — | — | 未单测 |
| ArcProgressIndicator | 2 | 0.008 | 0.23% | [0.011](comparisons/arc_progress_indicator_starts_empty_SMALL.png) |
| Button | 16 | 0.961 | 2.08% | [2.884](comparisons/compact_button_enabled.png) |
| ButtonGroup | 4 | 1.020 | 2.00% | [1.393](comparisons/button_group_3_items_different_sizes.png) |
| Card | 26 | 1.191 | 1.99% | [2.062](comparisons/title_card_Disabled_Ltr.png) |
| CheckboxButton | 16 | 0.556 | 1.08% | [1.414](comparisons/split_toggle_button_checked_checkbox_rtl.png) |
| CircularProgressIndicator | 12 | 0.064 | 0.93% | [0.132](comparisons/progress_indicator_overflow_SMALL.png) |
| DatePicker | 14 | 1.061 | 6.38% | [1.971](comparisons/datePicker_dayMonthYear_monthFocused_SMALL.png) |
| DurationPicker | 7 | 0.708 | 5.27% | [0.920](comparisons/durationPicker_hoursMinutesSeconds_minutesFocused_LARGE.png) |
| EdgeButton | 7 | 1.500 | 3.50% | [2.720](comparisons/edge_button_xsmall.png) |
| FadingExpandingLabel | 0 | — | — | 未单测 |
| IconButton | 17 | 0.434 | 3.21% | [1.592](comparisons/icon_button_inset_focus_ring.png) |
| IconToggleButton | 2 | 1.632 | 2.45% | [1.857](comparisons/icon_toggle_button_animated_shapes_inset_focus_ring.png) |
| LinearProgressIndicator | 8 | 0.005 | 0.14% | [0.006](comparisons/linear_progress_indicator_1_percent.png) |
| ListHeader | 7 | 0.887 | 6.60% | [2.048](comparisons/listsubheader_textonly_rtl.png) |
| NonClickableCard | 0 | — | — | 未单测 |
| OpenOnPhoneDialog | 0 | — | — | 未单测 |
| Picker | 0 | — | — | 未单测 |
| PickerGroup | 0 | — | — | 未单测 |
| Placeholder | 0 | — | — | 未单测 |
| PullToRefresh | 0 | — | — | 未单测 |
| RadioButton | 16 | 0.490 | 0.89% | [1.157](comparisons/split_radio_button_selected_rtl.png) |
| SegmentedCircularProgressIndicator | 16 | 0.412 | 3.63% | [0.822](comparisons/segmented_progress_indicator_with_progress_LARGE.png) |
| Slider | 18 | 0.122 | 0.21% | [0.652](comparisons/slider_inset_focus_ring.png) |
| Stepper | 5 | 0.228 | 1.76% | [0.785](comparisons/stepper_with_content_SMALL.png) |
| SwipeToReveal | 0 | — | — | 未单测 |
| SwitchButton | 16 | 0.681 | 1.28% | [1.691](comparisons/split_toggle_button_checked_switch_rtl.png) |
| TextButton | 9 | 1.001 | 5.77% | [2.095](comparisons/text_button_inset_focus_ring.png) |
| TextToggleButton | 2 | 2.256 | 4.17% | [2.455](comparisons/text_toggle_button_animated_shapes_inset_focus_ring.png) |
| TimePicker | 12 | 1.129 | 7.09% | [2.799](comparisons/timePicker12h_japanese_LARGE.png) |
| TimeText | 0 | — | — | 未单测 |
| OneHandedGestureClickIndicator | 0 | — | — | 未单测 |
| OneHandedGesturePageIndicator | 0 | — | — | 未单测 |
| OneHandedGestureScrollIndicator | 0 | — | — | 未单测 |
| LevelIndicator | 0 | — | — | 未单测 |
| PageIndicator | 0 | — | — | 未单测 |
| ScrollIndicator | 0 | — | — | 未单测 |
| AlertDialog | 1 | 1.682 | 8.81% | [1.682](comparisons/alertContent_shortTitle_confirmDismissButtons_SMALL_TLC.png) |
| ConfirmationDialog | 2 | 1.126 | 4.02% | [1.286](comparisons/successConfirmation_icon_text_SMALL.png) |
| Dialog | 0 | — | — | 未单测 |
| Icon | 0 | — | — | 未单测 |
| AppScaffold | 0 | — | — | 未单测 |
| CurvedText | 0 | — | — | 未单测 |
| MaterialTheme | 0 | — | — | 未单测 |
| PagerScaffold | 0 | — | — | 未单测 |
| ScreenScaffold | 0 | — | — | 未单测 |
| SwipeToDismissBox | 0 | — | — | 未单测 |
| Text | 0 | — | — | 未单测 |

## 按 MAE 降序排列

| 场景 | 组件 | MAE | 差值 >16 |
| --- | --- | ---: | ---: |
| [compact_button_enabled](comparisons/compact_button_enabled.png) | Button | 2.884 | 4.66% |
| [timePicker12h_japanese_LARGE](comparisons/timePicker12h_japanese_LARGE.png) | TimePicker | 2.799 | 12.75% |
| [edge_button_xsmall](comparisons/edge_button_xsmall.png) | EdgeButton | 2.720 | 5.47% |
| [text_toggle_button_animated_shapes_inset_focus_ring](comparisons/text_toggle_button_animated_shapes_inset_focus_ring.png) | TextToggleButton | 2.455 | 3.12% |
| [edge_button_default](comparisons/edge_button_default.png) | EdgeButton | 2.288 | 4.16% |
| [timePicker12h_chinese_LARGE](comparisons/timePicker12h_chinese_LARGE.png) | TimePicker | 2.173 | 10.96% |
| [timePicker12h_japanese_SMALL](comparisons/timePicker12h_japanese_SMALL.png) | TimePicker | 2.099 | 10.00% |
| [text_button_inset_focus_ring](comparisons/text_button_inset_focus_ring.png) | TextButton | 2.095 | 9.72% |
| [title_card_Disabled_Ltr](comparisons/title_card_Disabled_Ltr.png) | Card | 2.062 | 3.38% |
| [text_toggle_button_inset_focus_ring](comparisons/text_toggle_button_inset_focus_ring.png) | TextToggleButton | 2.058 | 6.64% |
| [listsubheader_textonly_rtl](comparisons/listsubheader_textonly_rtl.png) | ListHeader | 2.048 | 16.68% |
| [title_card_Time_NoSubtitle_Content_Ltr](comparisons/title_card_Time_NoSubtitle_Content_Ltr.png) | Card | 2.026 | 3.32% |
| [datePicker_dayMonthYear_monthFocused_SMALL](comparisons/datePicker_dayMonthYear_monthFocused_SMALL.png) | DatePicker | 1.971 | 8.82% |
| [edge_button_medium](comparisons/edge_button_medium.png) | EdgeButton | 1.899 | 3.18% |
| [edge_button_small_slightly_limited](comparisons/edge_button_small_slightly_limited.png) | EdgeButton | 1.896 | 7.97% |
| [app_card_Enabled_Ltr](comparisons/app_card_Enabled_Ltr.png) | Card | 1.890 | 2.81% |
| [app_card_Disabled_Ltr](comparisons/app_card_Disabled_Ltr.png) | Card | 1.890 | 2.81% |
| [outlined_text_button_enabled](comparisons/outlined_text_button_enabled.png) | TextButton | 1.881 | 23.11% |
| [icon_toggle_button_animated_shapes_inset_focus_ring](comparisons/icon_toggle_button_animated_shapes_inset_focus_ring.png) | IconToggleButton | 1.857 | 1.52% |
| [datePicker_dayMonthYear_yearFocused_SMALL](comparisons/datePicker_dayMonthYear_yearFocused_SMALL.png) | DatePicker | 1.780 | 8.17% |
| [datePicker_yearMonthDay_LARGE](comparisons/datePicker_yearMonthDay_LARGE.png) | DatePicker | 1.772 | 9.41% |
| [timePicker12h_chinese_SMALL](comparisons/timePicker12h_chinese_SMALL.png) | TimePicker | 1.717 | 8.46% |
| [app_card_Enabled_Rtl](comparisons/app_card_Enabled_Rtl.png) | Card | 1.705 | 2.40% |
| [app_card_Disabled_Rtl](comparisons/app_card_Disabled_Rtl.png) | Card | 1.705 | 2.40% |
| [split_toggle_button_checked_switch_rtl](comparisons/split_toggle_button_checked_switch_rtl.png) | SwitchButton | 1.691 | 3.27% |
| [alertContent_shortTitle_confirmDismissButtons_SMALL_TLC](comparisons/alertContent_shortTitle_confirmDismissButtons_SMALL_TLC.png) | AlertDialog | 1.682 | 8.81% |
| [title_card_NoTime_NoSubtitle_Content_Ltr](comparisons/title_card_NoTime_NoSubtitle_Content_Ltr.png) | Card | 1.596 | 2.89% |
| [icon_button_inset_focus_ring](comparisons/icon_button_inset_focus_ring.png) | IconButton | 1.592 | 8.69% |
| [card_Enabled_Ltr](comparisons/card_Enabled_Ltr.png) | Card | 1.591 | 2.61% |
| [card_Disabled_Ltr](comparisons/card_Disabled_Ltr.png) | Card | 1.591 | 2.61% |
| [title_card_Time_Subtitle_Content_Ltr](comparisons/title_card_Time_Subtitle_Content_Ltr.png) | Card | 1.586 | 2.63% |
| [button_outlined_enabled](comparisons/button_outlined_enabled.png) | Button | 1.572 | 19.31% |
| [datePicker_dayMonthYear_yearFocused_LARGE](comparisons/datePicker_dayMonthYear_yearFocused_LARGE.png) | DatePicker | 1.528 | 9.22% |
| [filled_text_button_enabled](comparisons/filled_text_button_enabled.png) | TextButton | 1.469 | 3.73% |
| [split_toggle_button_unchecked_switch_rtl](comparisons/split_toggle_button_unchecked_switch_rtl.png) | SwitchButton | 1.463 | 3.13% |
| [card_Enabled_Rtl](comparisons/card_Enabled_Rtl.png) | Card | 1.430 | 2.36% |
| [card_Disabled_Rtl](comparisons/card_Disabled_Rtl.png) | Card | 1.430 | 2.36% |
| [split_toggle_button_checked_checkbox_rtl](comparisons/split_toggle_button_checked_checkbox_rtl.png) | CheckboxButton | 1.414 | 3.03% |
| [icon_toggle_button_inset_focus_ring](comparisons/icon_toggle_button_inset_focus_ring.png) | IconToggleButton | 1.407 | 4.64% |
| [split_toggle_button_unchecked_checkbox_rtl](comparisons/split_toggle_button_unchecked_checkbox_rtl.png) | CheckboxButton | 1.401 | 3.03% |
| [button_group_3_items_different_sizes](comparisons/button_group_3_items_different_sizes.png) | ButtonGroup | 1.393 | 2.68% |
| [edge_button_large](comparisons/edge_button_large.png) | EdgeButton | 1.362 | 2.02% |
| [listsubheader_text_and_icon_rtl](comparisons/listsubheader_text_and_icon_rtl.png) | ListHeader | 1.331 | 16.64% |
| [button_enabled](comparisons/button_enabled.png) | Button | 1.311 | 2.81% |
| [title_card_Disabled_Rtl](comparisons/title_card_Disabled_Rtl.png) | Card | 1.286 | 2.56% |
| [successConfirmation_icon_text_SMALL](comparisons/successConfirmation_icon_text_SMALL.png) | ConfirmationDialog | 1.286 | 3.74% |
| [title_card_NoTime_Subtitle_Content_Ltr](comparisons/title_card_NoTime_Subtitle_Content_Ltr.png) | Card | 1.274 | 2.32% |
| [title_card_Time_NoSubtitle_Content_Rtl](comparisons/title_card_Time_NoSubtitle_Content_Rtl.png) | Card | 1.264 | 2.51% |
| [title_card_Time_Subtitle_Content_Rtl](comparisons/title_card_Time_Subtitle_Content_Rtl.png) | Card | 1.225 | 2.24% |
| [compact_button_disabled](comparisons/compact_button_disabled.png) | Button | 1.209 | 2.96% |
| [outlined_compact_icon_button_enabled](comparisons/outlined_compact_icon_button_enabled.png) | IconButton | 1.206 | 9.76% |
| [datePicker_monthDayYear_SMALL](comparisons/datePicker_monthDayYear_SMALL.png) | DatePicker | 1.192 | 6.47% |
| [split_radio_button_selected_rtl](comparisons/split_radio_button_selected_rtl.png) | RadioButton | 1.157 | 2.38% |
| [listsubheader_textonly](comparisons/listsubheader_textonly.png) | ListHeader | 1.107 | 9.77% |
| [datePicker_dayMonthYear_monthFocused_LARGE](comparisons/datePicker_dayMonthYear_monthFocused_LARGE.png) | DatePicker | 1.056 | 6.66% |
| [datePicker_yearMonthDay_single_year_option](comparisons/datePicker_yearMonthDay_single_year_option.png) | DatePicker | 1.056 | 6.05% |
| [split_radio_button_unselected_rtl](comparisons/split_radio_button_unselected_rtl.png) | RadioButton | 1.046 | 2.34% |
| [outlined_icon_button_enabled](comparisons/outlined_icon_button_enabled.png) | IconButton | 1.030 | 13.92% |
| [datePicker_dayMonthYear_single_day_valid](comparisons/datePicker_dayMonthYear_single_day_valid.png) | DatePicker | 0.989 | 5.43% |
| [failureConfirmation_generic_icon_text_SMALL](comparisons/failureConfirmation_generic_icon_text_SMALL.png) | ConfirmationDialog | 0.966 | 4.33% |
| [button_group_2_items_different_sizes](comparisons/button_group_2_items_different_sizes.png) | ButtonGroup | 0.965 | 1.77% |
| [button_group_2_items](comparisons/button_group_2_items.png) | ButtonGroup | 0.965 | 1.76% |
| [compact_button_icon_and_label_start_aligned](comparisons/compact_button_icon_and_label_start_aligned.png) | Button | 0.964 | 1.45% |
| [outlined_tonal_button_icon_and_label_start_aligned](comparisons/outlined_tonal_button_icon_and_label_start_aligned.png) | Button | 0.962 | 15.22% |
| [timePicker12h_LARGE](comparisons/timePicker12h_LARGE.png) | TimePicker | 0.945 | 7.08% |
| [durationPicker_hoursMinutesSeconds_minutesFocused_LARGE](comparisons/durationPicker_hoursMinutesSeconds_minutesFocused_LARGE.png) | DurationPicker | 0.920 | 5.89% |
| [split_toggle_button_checked_switch](comparisons/split_toggle_button_checked_switch.png) | SwitchButton | 0.914 | 1.23% |
| [datePicker_yearMonthDay_SMALL](comparisons/datePicker_yearMonthDay_SMALL.png) | DatePicker | 0.911 | 5.38% |
| [child_button_icon_and_label_start_aligned](comparisons/child_button_icon_and_label_start_aligned.png) | Button | 0.900 | 38.50% |
| [timePicker12h_displays12_LARGE](comparisons/timePicker12h_displays12_LARGE.png) | TimePicker | 0.894 | 6.89% |
| [toggle_button_checked_switch_rtl](comparisons/toggle_button_checked_switch_rtl.png) | SwitchButton | 0.893 | 1.76% |
| [text_button_enabled](comparisons/text_button_enabled.png) | TextButton | 0.887 | 22.46% |
| [title_card_NoTime_Subtitle_Content_Rtl](comparisons/title_card_NoTime_Subtitle_Content_Rtl.png) | Card | 0.883 | 1.95% |
| [listsubheader_text_and_icon](comparisons/listsubheader_text_and_icon.png) | ListHeader | 0.873 | 11.75% |
| [filled_tonal_text_button_enabled](comparisons/filled_tonal_text_button_enabled.png) | TextButton | 0.855 | 1.70% |
| [durationPicker_hoursMinutesSeconds_SMALL](comparisons/durationPicker_hoursMinutesSeconds_SMALL.png) | DurationPicker | 0.828 | 6.00% |
| [segmented_progress_indicator_with_progress_LARGE](comparisons/segmented_progress_indicator_with_progress_LARGE.png) | SegmentedCircularProgressIndicator | 0.822 | 5.80% |
| [listsubheader_textonly_multiline](comparisons/listsubheader_textonly_multiline.png) | ListHeader | 0.819 | 10.55% |
| [segmented_progress_indicator_with_progress_SMALL](comparisons/segmented_progress_indicator_with_progress_SMALL.png) | SegmentedCircularProgressIndicator | 0.817 | 7.43% |
| [filled_compact_icon_button_enabled](comparisons/filled_compact_icon_button_enabled.png) | IconButton | 0.795 | 2.08% |
| [button_icon_and_label_start_aligned](comparisons/button_icon_and_label_start_aligned.png) | Button | 0.793 | 1.21% |
| [title_card_NoTime_NoSubtitle_Content_Rtl](comparisons/title_card_NoTime_NoSubtitle_Content_Rtl.png) | Card | 0.793 | 2.12% |
| [durationPicker_hoursMinutesSeconds_secondsFocused_SMALL](comparisons/durationPicker_hoursMinutesSeconds_secondsFocused_SMALL.png) | DurationPicker | 0.792 | 5.99% |
| [stepper_with_content_SMALL](comparisons/stepper_with_content_SMALL.png) | Stepper | 0.785 | 3.03% |
| [title_card_Time_Subtitle_NoContent_Rtl](comparisons/title_card_Time_Subtitle_NoContent_Rtl.png) | Card | 0.773 | 1.01% |
| [button_group_3_items](comparisons/button_group_3_items.png) | ButtonGroup | 0.758 | 1.79% |
| [toggle_button_checked_switch](comparisons/toggle_button_checked_switch.png) | SwitchButton | 0.740 | 1.19% |
| [filled_icon_button_enabled](comparisons/filled_icon_button_enabled.png) | IconButton | 0.730 | 2.06% |
| [outlined_tonal_button_label_only_center_aligned](comparisons/outlined_tonal_button_label_only_center_aligned.png) | Button | 0.723 | 13.37% |
| [toggle_button_unchecked_switch_rtl](comparisons/toggle_button_unchecked_switch_rtl.png) | SwitchButton | 0.723 | 1.60% |
| [durationPicker_hoursMinutesSeconds_secondsFocused_LARGE](comparisons/durationPicker_hoursMinutesSeconds_secondsFocused_LARGE.png) | DurationPicker | 0.718 | 5.39% |
| [filled_tonal_button_icon_and_label_start_aligned](comparisons/filled_tonal_button_icon_and_label_start_aligned.png) | Button | 0.716 | 1.04% |
| [disabled_split_toggle_button_checked_switch_rtl](comparisons/disabled_split_toggle_button_checked_switch_rtl.png) | SwitchButton | 0.706 | 1.89% |
| [timePicker12h_SMALL](comparisons/timePicker12h_SMALL.png) | TimePicker | 0.693 | 5.55% |
| [disabled_split_toggle_button_unchecked_switch_rtl](comparisons/disabled_split_toggle_button_unchecked_switch_rtl.png) | SwitchButton | 0.691 | 1.86% |
| [outlined_text_button_disabled](comparisons/outlined_text_button_disabled.png) | TextButton | 0.680 | 10.39% |
| [disabled_split_toggle_button_unchecked_checkbox_rtl](comparisons/disabled_split_toggle_button_unchecked_checkbox_rtl.png) | CheckboxButton | 0.675 | 1.78% |
| [disabled_split_toggle_button_checked_checkbox_rtl](comparisons/disabled_split_toggle_button_checked_checkbox_rtl.png) | CheckboxButton | 0.672 | 1.78% |
| [child_button_label_only_center_aligned](comparisons/child_button_label_only_center_aligned.png) | Button | 0.662 | 46.38% |
| [slider_inset_focus_ring](comparisons/slider_inset_focus_ring.png) | Slider | 0.652 | 0.84% |
| [durationPicker_minimumDuration_initialZeroInvalidState_SMALL](comparisons/durationPicker_minimumDuration_initialZeroInvalidState_SMALL.png) | DurationPicker | 0.647 | 4.72% |
| [durationPicker_hoursMinutesSeconds_minutesFocused_SMALL](comparisons/durationPicker_hoursMinutesSeconds_minutesFocused_SMALL.png) | DurationPicker | 0.642 | 5.29% |
| [title_card_Time_NoSubtitle_NoContent_Rtl](comparisons/title_card_Time_NoSubtitle_NoContent_Rtl.png) | Card | 0.641 | 0.81% |
| [split_radio_button_selected](comparisons/split_radio_button_selected.png) | RadioButton | 0.640 | 0.84% |
| [button_outlined_disabled](comparisons/button_outlined_disabled.png) | Button | 0.639 | 9.11% |
| [datePicker_monthDayYear_LARGE](comparisons/datePicker_monthDayYear_LARGE.png) | DatePicker | 0.624 | 5.03% |
| [split_toggle_button_checked_checkbox](comparisons/split_toggle_button_checked_checkbox.png) | CheckboxButton | 0.610 | 0.90% |
| [title_card_NoTime_Subtitle_NoContent_Rtl](comparisons/title_card_NoTime_Subtitle_NoContent_Rtl.png) | Card | 0.592 | 1.00% |
| [segmented_progress_indicator_on_off_SMALL](comparisons/segmented_progress_indicator_on_off_SMALL.png) | SegmentedCircularProgressIndicator | 0.588 | 6.30% |
| [toggle_button_unchecked_checkbox_rtl](comparisons/toggle_button_unchecked_checkbox_rtl.png) | CheckboxButton | 0.584 | 1.38% |
| [radio_button_selected_rtl](comparisons/radio_button_selected_rtl.png) | RadioButton | 0.571 | 1.42% |
| [radio_button_unselected_rtl](comparisons/radio_button_unselected_rtl.png) | RadioButton | 0.568 | 1.41% |
| [button_label_only_center_aligned](comparisons/button_label_only_center_aligned.png) | Button | 0.566 | 0.93% |
| [toggle_button_unchecked_switch](comparisons/toggle_button_unchecked_switch.png) | SwitchButton | 0.566 | 1.04% |
| [segmented_progress_indicator_small_size_binary_SMALL](comparisons/segmented_progress_indicator_small_size_binary_SMALL.png) | SegmentedCircularProgressIndicator | 0.563 | 1.79% |
| [toggle_button_checked_checkbox_rtl](comparisons/toggle_button_checked_checkbox_rtl.png) | CheckboxButton | 0.561 | 1.41% |
| [split_toggle_button_unchecked_switch](comparisons/split_toggle_button_unchecked_switch.png) | SwitchButton | 0.553 | 1.11% |
| [datePicker_dayMonthYear_SMALL](comparisons/datePicker_dayMonthYear_SMALL.png) | DatePicker | 0.540 | 4.29% |
| [datePicker_dayMonthYear_minDate](comparisons/datePicker_dayMonthYear_minDate.png) | DatePicker | 0.534 | 4.21% |
| [filled_tonal_button_label_only_center_aligned](comparisons/filled_tonal_button_label_only_center_aligned.png) | Button | 0.533 | 0.74% |
| [disabled_split_radio_button_selected_rtl](comparisons/disabled_split_radio_button_selected_rtl.png) | RadioButton | 0.532 | 1.22% |
| [disabled_split_radio_button_unselected_rtl](comparisons/disabled_split_radio_button_unselected_rtl.png) | RadioButton | 0.530 | 1.22% |
| [button_disabled](comparisons/button_disabled.png) | Button | 0.529 | 1.46% |
| [datePicker_dayMonthYear_maxDate](comparisons/datePicker_dayMonthYear_maxDate.png) | DatePicker | 0.515 | 3.98% |
| [segmented_progress_indicator_on_off_LARGE](comparisons/segmented_progress_indicator_on_off_LARGE.png) | SegmentedCircularProgressIndicator | 0.511 | 4.48% |
| [timePicker24h_withSeconds_SMALL](comparisons/timePicker24h_withSeconds_SMALL.png) | TimePicker | 0.499 | 4.81% |
| [segmented_progress_indicator_small_size_SMALL](comparisons/segmented_progress_indicator_small_size_SMALL.png) | SegmentedCircularProgressIndicator | 0.491 | 1.65% |
| [timePicker12h_displays12_SMALL](comparisons/timePicker12h_displays12_SMALL.png) | TimePicker | 0.488 | 4.77% |
| [title_card_NoTime_Subtitle_NoContent_Ltr](comparisons/title_card_NoTime_Subtitle_NoContent_Ltr.png) | Card | 0.476 | 0.81% |
| [split_toggle_button_unchecked_checkbox](comparisons/split_toggle_button_unchecked_checkbox.png) | CheckboxButton | 0.457 | 0.93% |
| [split_radio_button_unselected](comparisons/split_radio_button_unselected.png) | RadioButton | 0.449 | 0.90% |
| [timePicker24h_withoutSeconds_SMALL](comparisons/timePicker24h_withoutSeconds_SMALL.png) | TimePicker | 0.442 | 4.10% |
| [segmented_progress_indicator_small_size_binary_LARGE](comparisons/segmented_progress_indicator_small_size_binary_LARGE.png) | SegmentedCircularProgressIndicator | 0.432 | 1.47% |
| [outlined_compact_icon_button_disabled](comparisons/outlined_compact_icon_button_disabled.png) | IconButton | 0.428 | 0.38% |
| [toggle_button_unchecked_checkbox](comparisons/toggle_button_unchecked_checkbox.png) | CheckboxButton | 0.421 | 0.80% |
| [durationPicker_minimumDuration_initialZeroInvalidState_LARGE](comparisons/durationPicker_minimumDuration_initialZeroInvalidState_LARGE.png) | DurationPicker | 0.409 | 3.82% |
| [compact_button_label_only_center_aligned](comparisons/compact_button_label_only_center_aligned.png) | Button | 0.405 | 0.85% |
| [toggle_button_checked_checkbox](comparisons/toggle_button_checked_checkbox.png) | CheckboxButton | 0.404 | 0.81% |
| [filled_tonal_text_button_disabled](comparisons/filled_tonal_text_button_disabled.png) | TextButton | 0.401 | 1.06% |
| [filled_text_button_disabled](comparisons/filled_text_button_disabled.png) | TextButton | 0.401 | 1.06% |
| [timePicker24h_withSeconds_LARGE](comparisons/timePicker24h_withSeconds_LARGE.png) | TimePicker | 0.399 | 4.10% |
| [timePicker24h_withoutSeconds_LARGE](comparisons/timePicker24h_withoutSeconds_LARGE.png) | TimePicker | 0.397 | 4.19% |
| [datePicker_dayMonthYear_LARGE](comparisons/datePicker_dayMonthYear_LARGE.png) | DatePicker | 0.392 | 3.92% |
| [disabled_toggle_button_checked_switch_rtl](comparisons/disabled_toggle_button_checked_switch_rtl.png) | SwitchButton | 0.391 | 0.51% |
| [title_card_Time_Subtitle_NoContent_Ltr](comparisons/title_card_Time_Subtitle_NoContent_Ltr.png) | Card | 0.387 | 0.67% |
| [title_card_Time_NoSubtitle_NoContent_Ltr](comparisons/title_card_Time_NoSubtitle_NoContent_Ltr.png) | Card | 0.377 | 0.61% |
| [disabled_toggle_button_unchecked_switch_rtl](comparisons/disabled_toggle_button_unchecked_switch_rtl.png) | SwitchButton | 0.375 | 0.50% |
| [segmented_progress_indicator_small_size_LARGE](comparisons/segmented_progress_indicator_small_size_LARGE.png) | SegmentedCircularProgressIndicator | 0.373 | 1.30% |
| [radio_button_selected](comparisons/radio_button_selected.png) | RadioButton | 0.366 | 0.69% |
| [outlined_icon_button_disabled](comparisons/outlined_icon_button_disabled.png) | IconButton | 0.352 | 3.82% |
| [radio_button_unselected](comparisons/radio_button_unselected.png) | RadioButton | 0.346 | 0.67% |
| [segmented_progress_indicator_with_progress_disabled_LARGE](comparisons/segmented_progress_indicator_with_progress_disabled_LARGE.png) | SegmentedCircularProgressIndicator | 0.344 | 5.11% |
| [disabled_toggle_button_unchecked_checkbox_rtl](comparisons/disabled_toggle_button_unchecked_checkbox_rtl.png) | CheckboxButton | 0.341 | 0.32% |
| [text_button_disabled](comparisons/text_button_disabled.png) | TextButton | 0.341 | 16.84% |
| [disabled_toggle_button_checked_checkbox_rtl](comparisons/disabled_toggle_button_checked_checkbox_rtl.png) | CheckboxButton | 0.340 | 0.32% |
| [segmented_progress_indicator_overflow_SMALL](comparisons/segmented_progress_indicator_overflow_SMALL.png) | SegmentedCircularProgressIndicator | 0.339 | 3.60% |
| [segmented_progress_indicator_with_progress_disabled_SMALL](comparisons/segmented_progress_indicator_with_progress_disabled_SMALL.png) | SegmentedCircularProgressIndicator | 0.337 | 6.42% |
| [edge_button_small_space_limited](comparisons/edge_button_small_space_limited.png) | EdgeButton | 0.334 | 2.06% |
| [disabled_radio_button_selected_rtl](comparisons/disabled_radio_button_selected_rtl.png) | RadioButton | 0.334 | 0.36% |
| [disabled_radio_button_unselected_rtl](comparisons/disabled_radio_button_unselected_rtl.png) | RadioButton | 0.332 | 0.36% |
| [title_card_NoTime_NoSubtitle_NoContent_Ltr](comparisons/title_card_NoTime_NoSubtitle_NoContent_Ltr.png) | Card | 0.320 | 0.48% |
| [disabled_split_toggle_button_checked_switch](comparisons/disabled_split_toggle_button_checked_switch.png) | SwitchButton | 0.308 | 0.27% |
| [disabled_toggle_button_checked_switch](comparisons/disabled_toggle_button_checked_switch.png) | SwitchButton | 0.305 | 0.28% |
| [disabled_split_toggle_button_unchecked_switch](comparisons/disabled_split_toggle_button_unchecked_switch.png) | SwitchButton | 0.294 | 0.26% |
| [segmented_progress_indicator_overflow_LARGE](comparisons/segmented_progress_indicator_overflow_LARGE.png) | SegmentedCircularProgressIndicator | 0.291 | 2.49% |
| [disabled_toggle_button_unchecked_switch](comparisons/disabled_toggle_button_unchecked_switch.png) | SwitchButton | 0.290 | 0.30% |
| [disabled_split_radio_button_selected](comparisons/disabled_split_radio_button_selected.png) | RadioButton | 0.264 | 0.15% |
| [disabled_split_toggle_button_unchecked_checkbox](comparisons/disabled_split_toggle_button_unchecked_checkbox.png) | CheckboxButton | 0.263 | 0.11% |
| [disabled_split_radio_button_unselected](comparisons/disabled_split_radio_button_unselected.png) | RadioButton | 0.262 | 0.15% |
| [disabled_split_toggle_button_checked_checkbox](comparisons/disabled_split_toggle_button_checked_checkbox.png) | CheckboxButton | 0.260 | 0.12% |
| [disabled_toggle_button_unchecked_checkbox](comparisons/disabled_toggle_button_unchecked_checkbox.png) | CheckboxButton | 0.252 | 0.12% |
| [disabled_toggle_button_checked_checkbox](comparisons/disabled_toggle_button_checked_checkbox.png) | CheckboxButton | 0.251 | 0.12% |
| [segmented_progress_indicator_on_off_disabled_SMALL](comparisons/segmented_progress_indicator_on_off_disabled_SMALL.png) | SegmentedCircularProgressIndicator | 0.235 | 5.26% |
| [disabled_radio_button_selected](comparisons/disabled_radio_button_selected.png) | RadioButton | 0.223 | 0.03% |
| [disabled_radio_button_unselected](comparisons/disabled_radio_button_unselected.png) | RadioButton | 0.221 | 0.03% |
| [filled_tonal_compact_icon_button_enabled](comparisons/filled_tonal_compact_icon_button_enabled.png) | IconButton | 0.218 | 0.00% |
| [filled_tonal_compact_icon_button_disabled](comparisons/filled_tonal_compact_icon_button_disabled.png) | IconButton | 0.207 | 0.00% |
| [filled_compact_icon_button_disabled](comparisons/filled_compact_icon_button_disabled.png) | IconButton | 0.207 | 0.00% |
| [segmented_progress_indicator_on_off_disabled_LARGE](comparisons/segmented_progress_indicator_on_off_disabled_LARGE.png) | SegmentedCircularProgressIndicator | 0.204 | 3.79% |
| [title_card_NoTime_NoSubtitle_NoContent_Rtl](comparisons/title_card_NoTime_NoSubtitle_NoContent_Rtl.png) | Card | 0.171 | 0.42% |
| [filled_tonal_icon_button_enabled](comparisons/filled_tonal_icon_button_enabled.png) | IconButton | 0.170 | 0.07% |
| [progress_indicator_overflow_SMALL](comparisons/progress_indicator_overflow_SMALL.png) | CircularProgressIndicator | 0.132 | 1.93% |
| [segmented_progress_indicator_overflow_disabled_SMALL](comparisons/segmented_progress_indicator_overflow_disabled_SMALL.png) | SegmentedCircularProgressIndicator | 0.129 | 2.19% |
| [filled_tonal_icon_button_disabled](comparisons/filled_tonal_icon_button_disabled.png) | IconButton | 0.124 | 0.00% |
| [filled_icon_button_disabled](comparisons/filled_icon_button_disabled.png) | IconButton | 0.124 | 0.00% |
| [slider_rtl](comparisons/slider_rtl.png) | Slider | 0.121 | 0.19% |
| [slider_segmented](comparisons/slider_segmented.png) | Slider | 0.120 | 0.19% |
| [segmented_progress_indicator_overflow_disabled_LARGE](comparisons/segmented_progress_indicator_overflow_disabled_LARGE.png) | SegmentedCircularProgressIndicator | 0.118 | 1.54% |
| [progress_indicator_overflow_LARGE](comparisons/progress_indicator_overflow_LARGE.png) | CircularProgressIndicator | 0.118 | 1.25% |
| [slider_float_show_minimum_segment_min_value](comparisons/slider_float_show_minimum_segment_min_value.png) | Slider | 0.117 | 0.29% |
| [slider_with_decrease_button_disabled](comparisons/slider_with_decrease_button_disabled.png) | Slider | 0.115 | 0.28% |
| [stepper_no_content_SMALL](comparisons/stepper_no_content_SMALL.png) | Stepper | 0.113 | 1.05% |
| [slider_not_segmented](comparisons/slider_not_segmented.png) | Slider | 0.107 | 0.13% |
| [slider_steps_overload_min_value](comparisons/slider_steps_overload_min_value.png) | Slider | 0.107 | 0.24% |
| [slider_int_show_minimum_segment_min_value](comparisons/slider_int_show_minimum_segment_min_value.png) | Slider | 0.107 | 0.24% |
| [compact_icon_button_enabled](comparisons/compact_icon_button_enabled.png) | IconButton | 0.107 | 0.00% |
| [slider_segmented_with_custom_colors](comparisons/slider_segmented_with_custom_colors.png) | Slider | 0.107 | 0.40% |
| [slider_with_increase_button_disabled](comparisons/slider_with_increase_button_disabled.png) | Slider | 0.103 | 0.14% |
| [slider_segmented_with_custom_colors_disabled](comparisons/slider_segmented_with_custom_colors_disabled.png) | Slider | 0.096 | 0.14% |
| [stepper_with_decrease_button_disabled_SMALL](comparisons/stepper_with_decrease_button_disabled_SMALL.png) | Stepper | 0.094 | 0.99% |
| [progress_indicator_fullscreen_SMALL](comparisons/progress_indicator_fullscreen_SMALL.png) | CircularProgressIndicator | 0.085 | 1.29% |
| [stepper_with_increase_button_disabled_SMALL](comparisons/stepper_with_increase_button_disabled_SMALL.png) | Stepper | 0.084 | 1.00% |
| [slider_float_show_minimum_segment_max_value](comparisons/slider_float_show_minimum_segment_max_value.png) | Slider | 0.078 | 0.13% |
| [slider_steps_overload_max_value](comparisons/slider_steps_overload_max_value.png) | Slider | 0.076 | 0.12% |
| [slider_int_show_minimum_segment_max_value](comparisons/slider_int_show_minimum_segment_max_value.png) | Slider | 0.076 | 0.12% |
| [progress_indicator_fullscreen_LARGE](comparisons/progress_indicator_fullscreen_LARGE.png) | CircularProgressIndicator | 0.066 | 0.89% |
| [stepper_disabled_SMALL](comparisons/stepper_disabled_SMALL.png) | Stepper | 0.065 | 0.93% |
| [slider_custom_icons](comparisons/slider_custom_icons.png) | Slider | 0.060 | 0.06% |
| [progress_indicator_disabled_LARGE](comparisons/progress_indicator_disabled_LARGE.png) | CircularProgressIndicator | 0.059 | 0.37% |
| [progress_indicator_custom_color_LARGE](comparisons/progress_indicator_custom_color_LARGE.png) | CircularProgressIndicator | 0.056 | 2.68% |
| [slider_segmented_disabled](comparisons/slider_segmented_disabled.png) | Slider | 0.056 | 0.11% |
| [slider_not_segmented_disabled](comparisons/slider_not_segmented_disabled.png) | Slider | 0.050 | 0.11% |
| [progress_indicator_disabled_SMALL](comparisons/progress_indicator_disabled_SMALL.png) | CircularProgressIndicator | 0.050 | 0.36% |
| [progress_indicator_overflow_disabled_LARGE](comparisons/progress_indicator_overflow_disabled_LARGE.png) | CircularProgressIndicator | 0.050 | 0.01% |
| [progress_indicator_custom_color_SMALL](comparisons/progress_indicator_custom_color_SMALL.png) | CircularProgressIndicator | 0.048 | 2.70% |
| [progress_indicator_overflow_disabled_SMALL](comparisons/progress_indicator_overflow_disabled_SMALL.png) | CircularProgressIndicator | 0.047 | 0.07% |
| [compact_icon_button_disabled](comparisons/compact_icon_button_disabled.png) | IconButton | 0.043 | 0.00% |
| [slider_custom_icons_disabled](comparisons/slider_custom_icons_disabled.png) | Slider | 0.043 | 0.00% |
| [progress_indicator_small_value_SMALL](comparisons/progress_indicator_small_value_SMALL.png) | CircularProgressIndicator | 0.035 | 0.05% |
| [icon_button_enabled](comparisons/icon_button_enabled.png) | IconButton | 0.029 | 0.00% |
| [progress_indicator_small_value_LARGE](comparisons/progress_indicator_small_value_LARGE.png) | CircularProgressIndicator | 0.028 | 0.01% |
| [listheader](comparisons/listheader.png) | ListHeader | 0.027 | 0.25% |
| [icon_button_disabled](comparisons/icon_button_disabled.png) | IconButton | 0.011 | 0.00% |
| [arc_progress_indicator_starts_empty_SMALL](comparisons/arc_progress_indicator_starts_empty_SMALL.png) | ArcProgressIndicator | 0.011 | 0.51% |
| [linear_progress_indicator_1_percent](comparisons/linear_progress_indicator_1_percent.png) | LinearProgressIndicator | 0.006 | 0.14% |
| [linear_progress_indicator_50_percent](comparisons/linear_progress_indicator_50_percent.png) | LinearProgressIndicator | 0.006 | 0.18% |
| [linear_progress_indicator_rtl](comparisons/linear_progress_indicator_rtl.png) | LinearProgressIndicator | 0.006 | 0.19% |
| [linear_progress_indicator_50_percent_disabled](comparisons/linear_progress_indicator_50_percent_disabled.png) | LinearProgressIndicator | 0.006 | 0.02% |
| [arc_progress_indicator_starts_empty_LARGE](comparisons/arc_progress_indicator_starts_empty_LARGE.png) | ArcProgressIndicator | 0.005 | 0.00% |
| [linear_progress_indicator_95_percent](comparisons/linear_progress_indicator_95_percent.png) | LinearProgressIndicator | 0.005 | 0.14% |
| [linear_progress_indicator_empty](comparisons/linear_progress_indicator_empty.png) | LinearProgressIndicator | 0.004 | 0.04% |
| [linear_progress_indicator_full](comparisons/linear_progress_indicator_full.png) | LinearProgressIndicator | 0.004 | 0.15% |
| [linear_progress_indicator_custom_color](comparisons/linear_progress_indicator_custom_color.png) | LinearProgressIndicator | 0.003 | 0.29% |
| [listheader_multiline](comparisons/listheader_multiline.png) | ListHeader | 0.002 | 0.00% |
| [edge_button_small_space_very_limited](comparisons/edge_button_small_space_very_limited.png) | EdgeButton | 0.000 | — |
