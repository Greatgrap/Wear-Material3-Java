import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import javax.imageio.ImageIO;

/** Standalone desktop tool. Run after GoldenCapture on a debug build, not on an end-user device. */
class CompareGoldens {
    private static final String REVISION = "44c0d53172424ac5dd21d15ad36e011feb8f638a";
    private static final String BASE = "https://android.googlesource.com/platform/frameworks/support-golden/+/"
            + REVISION + "/wear/compose/compose-material3/";

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Pass the adb device serial");
        Path output = Files.createDirectories(Path.of("build", "comparisons"));
        var names = new java.util.ArrayList<>(java.util.List.of("button_enabled", "button_disabled", "button_outlined_enabled",
                "slider_segmented", "edge_button_default", "edge_button_small_slightly_limited",
                "edge_button_small_space_limited", "edge_button_small_space_very_limited",
                "edge_button_xsmall", "edge_button_medium", "edge_button_large",
                "timePicker24h_withoutSeconds_SMALL",
                "timePicker12h_SMALL", "timePicker24h_withSeconds_SMALL",
                "datePicker_monthDayYear_SMALL", "durationPicker_hoursMinutesSeconds_SMALL",
                "stepper_no_content_SMALL", "stepper_disabled_SMALL", "stepper_with_content_SMALL",
                "stepper_with_decrease_button_disabled_SMALL", "stepper_with_increase_button_disabled_SMALL",
                "alertContent_shortTitle_confirmDismissButtons_SMALL_TLC",
                "successConfirmation_icon_text_SMALL", "failureConfirmation_generic_icon_text_SMALL"));
        names.addAll(java.util.List.of(
                "datePicker_dayMonthYear_SMALL",
                "datePicker_dayMonthYear_monthFocused_SMALL",
                "datePicker_dayMonthYear_yearFocused_SMALL",
                "datePicker_yearMonthDay_SMALL",
                "datePicker_dayMonthYear_maxDate",
                "datePicker_dayMonthYear_minDate",
                "datePicker_dayMonthYear_single_day_valid",
                "datePicker_yearMonthDay_single_year_option",
                "datePicker_dayMonthYear_LARGE",
                "datePicker_monthDayYear_LARGE",
                "datePicker_yearMonthDay_LARGE",
                "datePicker_dayMonthYear_monthFocused_LARGE",
                "datePicker_dayMonthYear_yearFocused_LARGE",
                "timePicker12h_LARGE",
                "timePicker24h_withSeconds_LARGE",
                "timePicker24h_withoutSeconds_LARGE",
                "timePicker12h_chinese_SMALL",
                "timePicker12h_chinese_LARGE",
                "timePicker12h_japanese_SMALL",
                "timePicker12h_japanese_LARGE",
                "timePicker12h_displays12_SMALL",
                "timePicker12h_displays12_LARGE",
                "durationPicker_hoursMinutesSeconds_minutesFocused_SMALL",
                "durationPicker_hoursMinutesSeconds_minutesFocused_LARGE",
                "durationPicker_hoursMinutesSeconds_secondsFocused_SMALL",
                "durationPicker_hoursMinutesSeconds_secondsFocused_LARGE",
                "durationPicker_minimumDuration_initialZeroInvalidState_SMALL",
                "durationPicker_minimumDuration_initialZeroInvalidState_LARGE"));
        names.addAll(java.util.List.of(
                "slider_not_segmented",
                "slider_not_segmented_disabled",
                "slider_rtl",
                "slider_segmented_disabled",
                "slider_with_decrease_button_disabled",
                "slider_with_increase_button_disabled",
                "slider_steps_overload_max_value",
                "slider_steps_overload_min_value",
                "slider_int_show_minimum_segment_max_value",
                "slider_int_show_minimum_segment_min_value",
                "slider_float_show_minimum_segment_max_value",
                "slider_float_show_minimum_segment_min_value",
                "slider_custom_icons",
                "slider_custom_icons_disabled",
                "slider_inset_focus_ring",
                "slider_segmented_with_custom_colors_disabled",
                "slider_segmented_with_custom_colors"));
        names.addAll(java.util.List.of(
                "linear_progress_indicator_1_percent",
                "linear_progress_indicator_50_percent_disabled",
                "linear_progress_indicator_50_percent",
                "linear_progress_indicator_95_percent",
                "linear_progress_indicator_custom_color",
                "linear_progress_indicator_empty",
                "linear_progress_indicator_full",
                "linear_progress_indicator_rtl",
                "progress_indicator_custom_color_SMALL",
                "progress_indicator_custom_color_LARGE",
                "progress_indicator_disabled_SMALL",
                "progress_indicator_disabled_LARGE",
                "progress_indicator_fullscreen_SMALL",
                "progress_indicator_fullscreen_LARGE",
                "progress_indicator_overflow_SMALL",
                "progress_indicator_overflow_LARGE",
                "progress_indicator_overflow_disabled_SMALL",
                "progress_indicator_overflow_disabled_LARGE",
                "progress_indicator_small_value_SMALL",
                "progress_indicator_small_value_LARGE",
                "segmented_progress_indicator_on_off_SMALL",
                "segmented_progress_indicator_on_off_LARGE",
                "segmented_progress_indicator_on_off_disabled_SMALL",
                "segmented_progress_indicator_on_off_disabled_LARGE",
                "segmented_progress_indicator_overflow_SMALL",
                "segmented_progress_indicator_overflow_LARGE",
                "segmented_progress_indicator_overflow_disabled_SMALL",
                "segmented_progress_indicator_overflow_disabled_LARGE",
                "segmented_progress_indicator_small_size_SMALL",
                "segmented_progress_indicator_small_size_LARGE",
                "segmented_progress_indicator_small_size_binary_SMALL",
                "segmented_progress_indicator_small_size_binary_LARGE",
                "segmented_progress_indicator_with_progress_SMALL",
                "segmented_progress_indicator_with_progress_LARGE",
                "segmented_progress_indicator_with_progress_disabled_SMALL",
                "segmented_progress_indicator_with_progress_disabled_LARGE",
                "arc_progress_indicator_starts_empty_SMALL",
                "arc_progress_indicator_starts_empty_LARGE"));
        names.addAll(java.util.List.of(
                "button_icon_and_label_start_aligned",
                "button_label_only_center_aligned",
                "button_outlined_disabled",
                "child_button_icon_and_label_start_aligned",
                "child_button_label_only_center_aligned",
                "compact_button_disabled",
                "compact_button_enabled",
                "compact_button_icon_and_label_start_aligned",
                "compact_button_label_only_center_aligned",
                "compact_icon_button_disabled",
                "compact_icon_button_enabled",
                "filled_compact_icon_button_disabled",
                "filled_compact_icon_button_enabled",
                "filled_icon_button_disabled",
                "filled_icon_button_enabled",
                "filled_text_button_disabled",
                "filled_text_button_enabled",
                "filled_tonal_button_icon_and_label_start_aligned",
                "filled_tonal_button_label_only_center_aligned",
                "filled_tonal_compact_icon_button_disabled",
                "filled_tonal_compact_icon_button_enabled",
                "filled_tonal_icon_button_disabled",
                "filled_tonal_icon_button_enabled",
                "filled_tonal_text_button_disabled",
                "filled_tonal_text_button_enabled",
                "icon_button_disabled",
                "icon_button_enabled",
                "icon_button_inset_focus_ring",
                "outlined_compact_icon_button_disabled",
                "outlined_compact_icon_button_enabled",
                "outlined_icon_button_disabled",
                "outlined_icon_button_enabled",
                "outlined_text_button_disabled",
                "outlined_text_button_enabled",
                "outlined_tonal_button_icon_and_label_start_aligned",
                "outlined_tonal_button_label_only_center_aligned",
                "text_button_disabled",
                "text_button_enabled",
                "text_button_inset_focus_ring"));
        names.addAll(java.util.List.of(
                "button_group_2_items",
                "button_group_2_items_different_sizes",
                "button_group_3_items",
                "button_group_3_items_different_sizes"));
        names.addAll(java.util.List.of(
                "title_card_Time_Subtitle_Content_Ltr",
                "title_card_Time_NoSubtitle_Content_Ltr",
                "title_card_NoTime_Subtitle_Content_Ltr",
                "title_card_NoTime_NoSubtitle_Content_Ltr",
                "title_card_Time_Subtitle_NoContent_Ltr",
                "title_card_Time_NoSubtitle_NoContent_Ltr",
                "title_card_NoTime_Subtitle_NoContent_Ltr",
                "title_card_NoTime_NoSubtitle_NoContent_Ltr",
                "app_card_Enabled_Ltr",
                "card_Enabled_Ltr",
                "title_card_Time_Subtitle_Content_Rtl",
                "title_card_Time_NoSubtitle_Content_Rtl",
                "title_card_NoTime_Subtitle_Content_Rtl",
                "title_card_NoTime_NoSubtitle_Content_Rtl",
                "title_card_Time_Subtitle_NoContent_Rtl",
                "title_card_Time_NoSubtitle_NoContent_Rtl",
                "title_card_NoTime_Subtitle_NoContent_Rtl",
                "title_card_NoTime_NoSubtitle_NoContent_Rtl",
                "app_card_Enabled_Rtl",
                "card_Enabled_Rtl",
                "app_card_Disabled_Ltr",
                "app_card_Disabled_Rtl",
                "title_card_Disabled_Ltr",
                "title_card_Disabled_Rtl",
                "card_Disabled_Ltr",
                "card_Disabled_Rtl"));
        names.addAll(java.util.List.of(
                "icon_toggle_button_inset_focus_ring",
                "icon_toggle_button_animated_shapes_inset_focus_ring",
                "text_toggle_button_inset_focus_ring",
                "text_toggle_button_animated_shapes_inset_focus_ring"));
        names.addAll(java.util.List.of(
                "listheader",
                "listheader_multiline",
                "listsubheader_text_and_icon",
                "listsubheader_text_and_icon_rtl",
                "listsubheader_textonly",
                "listsubheader_textonly_multiline",
                "listsubheader_textonly_rtl"));
        for (String state : new String[]{"", "disabled_"})
            for (String split : new String[]{"", "split_"})
                for (String control : new String[]{"toggle_button_checked_switch", "toggle_button_unchecked_switch",
                        "toggle_button_checked_checkbox", "toggle_button_unchecked_checkbox",
                        "radio_button_selected", "radio_button_unselected"})
                    for (String direction : new String[]{"", "_rtl"}) names.add(state + split + control + direction);
        Path cache = Files.createDirectories(Path.of("build", "reference-images", REVISION));
        for (String name : names) {
            Path ref = cache.resolve(name + "_emulator.png");
            BufferedImage expected = Files.exists(ref) ? ImageIO.read(ref.toFile()) : null;
            if (expected == null) {
                Process curl = new ProcessBuilder("curl", "-fsSL", "--retry", "3", "--max-time", "20",
                        BASE + name + "_emulator.png?format=TEXT")
                        .redirectError(ProcessBuilder.Redirect.INHERIT).start();
                try (InputStream source = curl.getInputStream()) {
                    byte[] bytes = Base64.getMimeDecoder().decode(source.readAllBytes());
                    expected = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                }
                if (curl.waitFor() != 0) throw new IOException("Cannot download " + name);
                if (expected == null) throw new IOException("Invalid reference " + name);
                ImageIO.write(expected, "png", ref.toFile());
            }
            Process adb = new ProcessBuilder("adb", "-s", args[0], "exec-out", "run-as",
                    "dev.javawear.md3.test", "cat", "files/" + name + ".png")
                    .redirectError(ProcessBuilder.Redirect.INHERIT).start();
            BufferedImage actual;
            try (InputStream capture = adb.getInputStream()) {
                actual = ImageIO.read(capture);
            }
            if (adb.waitFor() != 0 || actual == null || expected == null)
                throw new IOException("Missing PNG for " + name);
            int w = expected.getWidth(), h = expected.getHeight();
            if (w != actual.getWidth() || h != actual.getHeight())
                throw new IOException("Size mismatch: " + name);
            long error = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int a = expected.getRGB(x, y), b = actual.getRGB(x, y);
                    for (int shift = 0; shift < 24; shift += 8)
                        error += Math.abs(((a >> shift) & 255) - ((b >> shift) & 255));
                }
            }
            BufferedImage pair = new BufferedImage(w, 2*h + 4, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = pair.createGraphics();
            g.drawImage(expected, 0, 0, null);
            g.drawImage(actual, 0, h + 4, null);
            g.dispose();
            ImageIO.write(pair, "png", output.resolve(name + ".png").toFile());
            System.out.printf("%s %dx%d RGB MAE: %.3f / 255%n", name, w, h, error / (3d*w*h));
            if ((name.startsWith("listheader") || name.startsWith("listsubheader"))
                    && error / (3d*w*h) > 2.5)
                throw new AssertionError("Check heading baselines and icon alignment: " + name);
            if (name.equals("button_disabled") && error / (3d*w*h) > 5)
                throw new AssertionError("Disabled button differs from reference; check label contrast");
        }
    }
}
