package com.centernit.webportal.exception;

import org.springframework.http.HttpStatus;

/** HTTP FORBIDDEN: Доступ запрещён. */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
