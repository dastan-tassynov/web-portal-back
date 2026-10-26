package com.centernit.webportal.common;

import java.util.Locale;

/**
 * Языки контента портала.
 * <p>
 * В БД хранится {@link #code()} ("RU" / "KZ"). На вход принимаем любые
 * распространённые варианты: ru, RU, rus, kk, kz, KZ, kaz, а также локали вида kk-KZ.
 * Фронтенд (ngx-translate) использует "ru" и "kk".
 */
public enum Language {
    RU("RU", "ru"),
    KZ("KZ", "kk");

    public static final Language DEFAULT = RU;

    private final String code;
    private final String uiCode;

    Language(String code, String uiCode) {
        this.code = code;
        this.uiCode = uiCode;
    }

    /** Код, который хранится в БД. */
    public String code() {
        return code;
    }

    /** Код, который используется на фронтенде и в именах шаблонов PDF. */
    public String uiCode() {
        return uiCode;
    }

    /**
     * Разбирает строку языка. Пустое или неизвестное значение -> {@link #DEFAULT}.
     */
    public static Language from(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT;
        }
        // "kk-KZ,ru;q=0.9" -> "kk"
        String value = raw.trim().toLowerCase(Locale.ROOT).split("[,;\\-_\\s]", 2)[0];
        switch (value) {
            case "kk":
            case "kz":
            case "kaz":
                return KZ;
            default:
                return RU;
        }
    }

    /**
     * Строгий разбор для админских форм: неизвестный язык — ошибка, а не тихий RU.
     */
    public static Language parseStrict(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Язык не указан");
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (value.equals("ru") || value.equals("rus")) {
            return RU;
        }
        if (value.equals("kk") || value.equals("kz") || value.equals("kaz")) {
            return KZ;
        }
        throw new IllegalArgumentException("Неподдерживаемый язык: " + raw);
    }
}
