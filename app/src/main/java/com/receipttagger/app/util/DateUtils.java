package com.receipttagger.app.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class DateUtils {

    public static String monthKey(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM", Locale.KOREA);
        return sdf.format(millis);
    }

    public static String monthTitle(String monthKey) {
        String[] parts = monthKey.split("-");
        if (parts.length != 2) {
            return monthKey;
        }
        return parts[0] + "년 " + Integer.parseInt(parts[1]) + "월";
    }

    public static long[] monthRange(String monthKey) {
        String[] parts = monthKey.split("-");
        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]) - 1;

        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(year, month, 1, 0, 0, 0);
        long start = cal.getTimeInMillis();

        cal.add(Calendar.MONTH, 1);
        cal.add(Calendar.MILLISECOND, -1);
        long end = cal.getTimeInMillis();

        return new long[]{start, end};
    }

    public static String formatDate(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd", Locale.KOREA);
        return sdf.format(millis);
    }

    public static String formatDateTime(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA);
        return sdf.format(millis);
    }
}
