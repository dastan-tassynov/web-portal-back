package com.centernit.webportal.dto.course;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class CertificateVerificationResponse {
    private final String status;
    private final String certificateNumber;
    private final String studentName;
    private final String subjectTitle;
    private final LocalDate issuedAt;
    /** Объём курса в академических часах. */
    private final Integer hours;
}
