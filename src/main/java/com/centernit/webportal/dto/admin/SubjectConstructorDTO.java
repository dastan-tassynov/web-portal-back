package com.centernit.webportal.dto.admin;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class SubjectConstructorDTO {
    private final Long id;
    private final String programCode;
    private final String language;
    private final String title;
    private final String description;
    private final Integer hours;
    private final BigDecimal price;
    private final boolean hasRu;
    private final boolean hasKz;
    /** Скрыт из каталога. */
    private final boolean hidden;
}
