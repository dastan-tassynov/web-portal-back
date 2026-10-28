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
    /** Машинный код для фронтенда (например EMAIL_NOT_VERIFIED). */
    private final String code;
    private final String message;
    private final Map<String, String> errors;
    private final Instant timestamp;

    public static ErrorResponse of(int status, String message) {
        return new ErrorResponse(status, null, message, null, Instant.now());
    }

    public static ErrorResponse of(int status, String message, Map<String, String> errors) {
        return new ErrorResponse(status, null, message, errors, Instant.now());
    }

    public static ErrorResponse withCode(int status, String code, String message) {
        return new ErrorResponse(status, code, message, null, Instant.now());
    }
}
