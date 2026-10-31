package com.centernit.webportal.common;

import com.centernit.webportal.exception.BadRequestException;

/** Требования Правил организации курсов повышения квалификации педагогов. */
public final class CourseRules {

    /** п. 25: продолжительность курса — 36 и более академических часов. */
    public static final int MIN_ACADEMIC_HOURS = 36;

    /** п. 25: академический час — 45 минут. */
    public static final int ACADEMIC_HOUR_MINUTES = 45;

    private CourseRules() {
    }

    /**
     * Платный курс повышения квалификации — не меньше 36 ак. часов.
     * Бесплатные вводные/ознакомительные курсы под правило не попадают.
     */
    public static void requireMinHours(Integer hours, boolean free) {
        if (!free && hours != null && hours < MIN_ACADEMIC_HOURS) {
            throw new BadRequestException("Курс повышения квалификации — не меньше " + MIN_ACADEMIC_HOURS
                    + " академических часов (п. 25 Правил). Сейчас указано: " + hours);
        }
    }
}
