package dev.javawear.demo;

import android.content.SharedPreferences;
import java.util.Calendar;
import java.util.Locale;

/** The existing "time" preference is in minutes. Durations and times with seconds use seconds. */
final class PickerValues {
    private PickerValues() {}

    static int read(SharedPreferences prefs, String key) {
        if (prefs.contains(key)) return prefs.getInt(key, 0);
        switch (key) {
            case "time": return 8 * 60 + 30;
            case "seconds": return 14 * 3600 + 30 * 60;
            case "period": return 14 * 60 + 30;
            case "date":
                Calendar now = Calendar.getInstance();
                return now.get(Calendar.YEAR) * 10000 + (now.get(Calendar.MONTH) + 1) * 100
                        + now.get(Calendar.DAY_OF_MONTH);
            case "boundedDate": return 20280229;
            case "duration": return 300;
            case "boundedDuration": return 0;
            default: throw new IllegalArgumentException(key);
        }
    }

    static String summary(String key, int value) {
        if (key.equals("boundedDuration") && value == 0) return "1 分 30 秒至 5 分 30 秒";
        if (key.equals("boundedDate")) return format(key, value) + " · 2/20–3/10";
        return format(key, value);
    }

    static String format(String key, int value) {
        switch (key) {
            case "time": return String.format(Locale.ROOT, "%02d:%02d", value / 60, value % 60);
            case "period":
                int h = value / 60;
                return String.format(Locale.ROOT, "%s %d:%02d", h < 12 ? "上午" : "下午",
                        h % 12 == 0 ? 12 : h % 12, value % 60);
            case "date":
            case "boundedDate": return value / 10000 + "年" + value / 100 % 100 + "月" + value % 100 + "日";
            case "boundedDuration": return value / 60 + " 分 " + value % 60 + " 秒";
            case "duration":
            case "seconds":
                return String.format(Locale.ROOT, "%02d:%02d:%02d", value / 3600, value / 60 % 60, value % 60);
            default: throw new IllegalArgumentException(key);
        }
    }
}
