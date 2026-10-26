package com.centernit.webportal.exception;

import org.springframework.http.HttpStatus;

/** HTTP NOT FOUND: Объект не найден. */
public class NotFoundException extends ApiException {

    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
