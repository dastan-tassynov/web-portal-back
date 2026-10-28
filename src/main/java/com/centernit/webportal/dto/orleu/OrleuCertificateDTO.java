package com.centernit.webportal.dto.orleu;

import com.centernit.webportal.model.OrleuSyncStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/** Сертификат и состояние его передачи в реестр Өрлеу. */
@Getter
@Builder
public class OrleuCertificateDTO {
    private final Long id;
    private final String certificateNumber;
    private final LocalDateTime issuedAt;
    private final Long userId;
    private final String fullName;
    private final String iin;
    private final String subjectTitle;
    private final String programCode;
    private final OrleuSyncStatus status;
    private final String error;
    private final Integer attempts;
    private final LocalDateTime sentAt;
}
