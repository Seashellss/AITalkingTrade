package com.aidata.util;

import java.util.regex.Pattern;

public class DesensitizationUtil {

    private static final Pattern PHONE_PATTERN = Pattern.compile("(1[3-9]\\d)\\d{4}(\\d{4})");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("([\\w.-]{1,2})[\\w.-]*@([\\w.-]+)");
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("(\\d{4})\\d{10}(\\d{4}|\\d{3}[Xx])");
    private static final Pattern BANK_CARD_PATTERN = Pattern.compile("(\\d{4})\\d{8,12}(\\d{4})");
    private static final Pattern CHINESE_NAME_PATTERN = Pattern.compile("[\\u4e00-\\u9fa5]{2,4}");

    public static String desensitize(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }
        String result = content;
        result = PHONE_PATTERN.matcher(result).replaceAll("$1****$2");
        result = EMAIL_PATTERN.matcher(result).replaceAll("$1***@$2");
        result = ID_CARD_PATTERN.matcher(result).replaceAll("$1**********$2");
        result = BANK_CARD_PATTERN.matcher(result).replaceAll("$1 **** **** $2");
        return result;
    }

    public static String desensitizeName(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        if (name.length() <= 1) {
            return "*";
        }
        return name.charAt(0) + "*".repeat(name.length() - 1);
    }
}
