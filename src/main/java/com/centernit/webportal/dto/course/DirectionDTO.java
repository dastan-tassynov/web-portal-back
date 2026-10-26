package com.centernit.webportal.dto.course;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Направление для публичного каталога (заголовок уже на нужном языке). */
@Getter
@AllArgsConstructor
public class DirectionDTO {
    private final Long id;
    private final String title;
    private final String icon;
    private final long courseCount;
}
