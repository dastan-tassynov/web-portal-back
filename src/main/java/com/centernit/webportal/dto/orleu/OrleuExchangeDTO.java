package com.centernit.webportal.dto.orleu;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/** Один запрос в Өрлеу и ответ на него. */
@Getter
@Builder
public class OrleuExchangeDTO {
    private final Long id;
    private final LocalDateTime createdAt;
    private final String action;
    private final String method;
    private final String url;
    private final String requestBody;
    private final Integer httpStatus;
    private final String responseBody;
    private final String outcome;
    private final String message;
}
