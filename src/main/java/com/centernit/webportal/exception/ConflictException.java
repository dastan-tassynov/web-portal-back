package com.centernit.webportal.exception;

import org.springframework.http.HttpStatus;

/** HTTP CONFLICT: Конфликт состояния. */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
