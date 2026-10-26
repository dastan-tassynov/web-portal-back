package com.centernit.webportal.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;
import java.util.Map;

/**
 * Единый формат ошибки для фронтенда: {@code { "message": "...", "errors": {"field": "..."} }}.
 * Фронтенд читает {@code err.error.message}.
 */
@Getter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ErrorResponse {
    private final int status;
    private final String message;
    private final Map<String, String> errors;
    private final Instant timestamp;

    public static ErrorResponse of(int status, String message) {
        return new ErrorResponse(status, message, null, Instant.now());
    }

    public static ErrorResponse of(int status, String message, Map<String, String> errors) {
        return new ErrorResponse(status, message, errors, Instant.now());
    }
}
