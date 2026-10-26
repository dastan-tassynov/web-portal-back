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
    private final Integer hours;
    private final BigDecimal price;

    @JsonProperty("free")
    private final boolean free;
}
