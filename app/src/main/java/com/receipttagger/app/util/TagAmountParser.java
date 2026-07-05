package com.receipttagger.app.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "주유비 6월 35000" 또는 "주유비 6월 35,000원" 같은 통합 입력 문자열을
 * 태그와 금액으로 분리하는 유틸리티.
 */
public class TagAmountParser {

    private static final Pattern PATTERN = Pattern.compile(
            "^(.*?)\\s*([0-9][0-9,]{2,})\\s*원?$");

    public static class ParsedResult {
        public final String tag;
        public final Long amount;

        public ParsedResult(String tag, Long amount) {
            this.tag = tag;
            this.amount = amount;
        }
    }

    public static ParsedResult parse(String input) {
        if (input == null) {
            return new ParsedResult("", null);
        }
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            return new ParsedResult("", null);
        }

        Matcher matcher = PATTERN.matcher(trimmed);
        if (matcher.matches()) {
            String tagPart = matcher.group(1).trim();
            String numberPart = matcher.group(2).replace(",", "");
            try {
                long amount = Long.parseLong(numberPart);
                return new ParsedResult(tagPart, amount);
            } catch (NumberFormatException e) {
                return new ParsedResult(trimmed, null);
            }
        }
        return new ParsedResult(trimmed, null);
    }
}
