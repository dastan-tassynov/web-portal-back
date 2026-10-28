package com.centernit.webportal.exception;

import org.springframework.http.HttpStatus;

/**
 * Базовое бизнес-исключение. Сообщение безопасно показывать пользователю.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String message) {
        this(status, null, message);
    }

    /** code — машинный код ошибки для фронтенда (необязателен). */
    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
