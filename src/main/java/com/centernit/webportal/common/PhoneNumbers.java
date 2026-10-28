package com.centernit.webportal.common;

import com.centernit.webportal.exception.BadRequestException;
import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

/**
 * Телефоны Казахстана храним в одном виде: +77071234567 (+7 и 10 цифр, первая из них — 7).
 * Принимаем привычные варианты записи — «8 707 123 45 67», «+7 (707) 123-45-67», «7071234567» —
 * и приводим к нему; всё остальное — 400 с понятным текстом.
 */
public final class PhoneNumbers {

    public static final String FORMAT_MESSAGE = "Номер телефона: +7 и 10 цифр, например +7 707 123 45 67";
    private static final Pattern KZ = Pattern.compile("\\+77\\d{9}");

    private PhoneNumbers() {
    }

    /** null/пусто → null; иначе +77XXXXXXXXX или BadRequestException. */
    public static String normalize(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        if (!raw.trim().matches("[+\\d\\s()\\-]+")) {
            throw new BadRequestException(FORMAT_MESSAGE);
        }
        String digits = raw.replaceAll("\\D", "");
        if (digits.length() == 11 && (digits.charAt(0) == '8' || digits.charAt(0) == '7')) {
            digits = digits.substring(1);
        }
        String phone = "+7" + digits;
        if (!KZ.matcher(phone).matches()) {
            throw new BadRequestException(FORMAT_MESSAGE);
        }
        return phone;
    }
}
