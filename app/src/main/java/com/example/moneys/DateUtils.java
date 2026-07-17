package com.example.moneys;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateUtils {
    private static final SimpleDateFormat headerDateFormat = new SimpleDateFormat("EEEE, MMM dd", Locale.getDefault());

    public static boolean isSameDay(long date1, long date2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTimeInMillis(date1);
        Calendar cal2 = Calendar.getInstance();
        cal2.setTimeInMillis(date2);
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    public static String getDayLabel(long date) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(date);
        Calendar now = Calendar.getInstance();
        
        if (isSameDay(date, now.getTimeInMillis())) {
            return "Today";
        }
        
        now.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(date, now.getTimeInMillis())) {
            return "Yesterday";
        }
        
        return headerDateFormat.format(new Date(date));
    }
}
