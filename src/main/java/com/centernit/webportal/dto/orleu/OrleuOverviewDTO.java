package com.centernit.webportal.dto.orleu;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class OrleuOverviewDTO {
    private final boolean enabled;
    private final String baseUrl;
    private final String bin;
    private final int courseQualTypeId;
    private final long sentCount;
    private final long pendingCount;
    private final long retryCount;
    private final long failedCount;
    /** Ждут, упали или отклонены — то, на что нужно смотреть. */
    private final List<OrleuCertificateDTO> problems;
    /** Последние принятые реестром — чтобы видеть, что и когда ушло. */
    private final List<OrleuCertificateDTO> recent;
}
