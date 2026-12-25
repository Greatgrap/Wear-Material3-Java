package dev.javawear.md3;

import android.content.Context;
import android.view.View;

final class HeaderChecks {
    static void captureAll(GoldenCapture suite, Context c) {
        for (String name : new String[]{
                "listheader",
                "listheader_multiline",
                "listsubheader_text_and_icon",
                "listsubheader_text_and_icon_rtl",
                "listsubheader_textonly",
                "listsubheader_textonly_multiline",
                "listsubheader_textonly_rtl"}) {
            boolean sub = name.startsWith("listsub");
            boolean multi = name.endsWith("multiline");
            boolean icon = name.contains("and_icon");
            WearListHeader title = new WearListHeader(c).setSubHeader(sub);
            title.setLayoutDirection(name.endsWith("_rtl") ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            title.setText(multi ? sub ? "Subheader should be start-aligned over multiple lines and so this heading is quite long"
                    : "Header should be center-aligned over multiple lines and so this heading is quite long"
                    : sub ? "Subheader" : "Header");
            if (icon) title.setIcon(dev.javawear.md3.test.R.drawable.test_home);
            // The support-golden images contain the content slot only.
            title.setPadding(0, 0, 0, 0);
            title.setMinHeight(0);
            int width = multi ? 1006 : icon ? 276 : sub ? 197 : 150;
            int height = multi ? (sub ? 85 : 97) : icon ? 63 : sub ? 43 : 49;
            suite.capture(name, title, width, height, 0);
            if (multi) {
                int baselineStep = title.getLayout().getLineBaseline(1)
                        - title.getLayout().getLineBaseline(0);
                // At 420 dpi the 16sp and 18sp line heights round up to 42 and 48px.
                if (baselineStep != (sub ? 42 : 48))
                    throw new AssertionError(name + " baseline distance " + baselineStep);
            }
            if (title.getLineCount() != (multi ? 2 : 1)
                    || title.getLayout().getEllipsisCount(title.getLineCount() - 1) > 0)
                throw new AssertionError("Clipped heading " + name);
        }
    }
}
