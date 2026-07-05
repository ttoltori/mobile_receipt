package com.receipttagger.app.util;

import java.text.NumberFormat;
import java.util.Locale;

public class MoneyFormatter {

    private static final NumberFormat FORMAT = NumberFormat.getNumberInstance(Locale.KOREA);

    public static String format(long amount) {
        return FORMAT.format(amount) + "원";
    }

    public static String formatPlain(long amount) {
        return FORMAT.format(amount);
    }

    public static long parseDigitsOnly(String text) {
        if (text == null) {
            return 0L;
        }
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
