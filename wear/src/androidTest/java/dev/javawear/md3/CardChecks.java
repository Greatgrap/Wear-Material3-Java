package dev.javawear.md3;

import android.content.Context;
import android.view.View;

final class CardChecks {
    static void captureAll(GoldenCapture suite, Context context) {
        for (String name : new String[]{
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
                "card_Disabled_Rtl"}) {
            WearCard card = new WearCard(context);
            card.setLayoutDirection(name.endsWith("_Rtl") ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            card.setEnabled(!name.contains("Disabled"));
            String content = "Some body content and some more body content";
            if (name.startsWith("app_card")) {
                card.setAppName("AppName").setAppIcon(R.drawable.wear_add, 24)
                        .setTitle("AppCard").setTime("now").setBody(content);
                suite.capture(name, card, 1061, 246, 0);
            } else if (name.startsWith("card_")) {
                card.setTitle("Card: Some body content");
                suite.capture(name, card, 588, 168, 0);
            } else {
                boolean disabled = !card.isEnabled();
                boolean time = disabled || name.contains("_Time_");
                boolean body = disabled || name.contains("_Content_");
                boolean subtitle = name.contains("_Subtitle_");
                card.setTitle("TitleCard");
                if (time) card.setTime("now");
                if (body) card.setBody(content);
                if (subtitle) card.setSubtitle("Subtitle");
                suite.capture(name, card, disabled ? 1061 : 1080, subtitle && (time || body) ? 231 : 168, 0);
            }
        }
    }
}
