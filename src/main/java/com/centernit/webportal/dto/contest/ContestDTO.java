package com.centernit.webportal.dto.contest;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

/** Конкурс для сайта и кабинета (на языке посетителя). */
@Getter
@Builder
public class ContestDTO {
    private final Long id;
    private final String title;
    private final String description;
    private final BigDecimal price;
    private final String materialsEmail;
    private final boolean active;
    private final List<Nomination> nominations;

    @Getter
    @AllArgsConstructor
    public static class Nomination {
        private final Long id;
        private final String title;
        /** Текущий пользователь уже участвует. */
        private final boolean joined;
    }
}
