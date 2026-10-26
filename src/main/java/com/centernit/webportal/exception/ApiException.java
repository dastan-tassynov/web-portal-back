package com.centernit.webportal.exception;

import org.springframework.http.HttpStatus;

/**
 * Базовое бизнес-исключение. Сообщение безопасно показывать пользователю.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
