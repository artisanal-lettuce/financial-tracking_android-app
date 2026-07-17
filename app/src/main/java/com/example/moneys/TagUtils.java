package com.example.moneys;

import android.content.Context;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import java.util.Arrays;

public class TagUtils {
    public static void renderTags(Context context, LinearLayout container, String tagsString) {
        container.removeAllViews();
        if (tagsString == null || tagsString.trim().isEmpty()) {
            return;
        }

        String[] tags = tagsString.split(",");
        Arrays.sort(tags);
        int textColor = ContextCompat.getColor(context, R.color.text_secondary);
        for (String tag : tags) {
            String trimmedTag = tag.trim();
            if (!trimmedTag.isEmpty()) {
                TextView tv = new TextView(context);
                tv.setText("#" + trimmedTag);
                tv.setTextSize(10);
                tv.setTextColor(textColor);
                tv.setPadding(0, 4, 12, 4);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                params.setMargins(0, 0, 8, 0);
                tv.setLayoutParams(params);

                container.addView(tv);
            }
        }
    }
}
