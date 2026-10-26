package com.centernit.webportal.exception;

import org.springframework.http.HttpStatus;

/** HTTP BAD REQUEST: Некорректный запрос. */
public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
