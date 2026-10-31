package com.centernit.webportal.dto.course;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/** Курс в публичном каталоге (главная страница сайта, без авторизации). */
@Getter
@Builder
public class PublicCourseDTO {
    private final Long id;
    private final String title;
    private final String description;
    private final String programCode;
    private final Long directionId;
    private final String directionTitle;
    /** Группа каталога: предмет из Өрлеу (S…) или OTHER — код курса не найден в справочнике Өрлеу. */
    private final String groupKey;
    /** Название группы (предмет) на языке посетителя; для OTHER — null. */
    private final String groupTitle;
    private final Integer hours;
    private final BigDecimal price;

    @JsonProperty("free")
    private final boolean free;
    /** 0 — курс заведён (например, из Өрлеу), но ещё не наполнен: показываем «Курс готовится». */
    private final int lessonCount;
}
