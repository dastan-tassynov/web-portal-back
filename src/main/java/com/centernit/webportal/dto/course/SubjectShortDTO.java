package com.centernit.webportal.dto.course;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/** Карточка курса для дашборда и личного кабинета. */
@Getter
@Builder
public class SubjectShortDTO {
    private final Long id;
    private final String title;
    private final String description;
    private final String programCode;
    private final Integer hours;
    private final BigDecimal price;

    @JsonProperty("free")
    private final boolean free;

    @JsonProperty("hasAccess")
    private final boolean hasAccess;

    @JsonProperty("isCompleted")
    private final boolean completed;

    private final int attemptsCount;
    private final Integer lastScore;
}
