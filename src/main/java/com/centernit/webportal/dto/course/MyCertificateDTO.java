package com.centernit.webportal.dto.course;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;

/** Сертификат студента для страницы «Сертификаты». */
@Getter
@Builder
public class MyCertificateDTO {
    private final Long subjectId;
    private final String courseTitle;
    private final String certificateNumber;
    private final LocalDate issuedAt;
    private final Integer hours;
    private final Integer score;
    /** Запись уже принята реестром Өрлеу. */
    private final boolean inRegistry;
}
