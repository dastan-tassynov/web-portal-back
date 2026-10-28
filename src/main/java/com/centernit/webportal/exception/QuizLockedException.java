package com.centernit.webportal.exception;

import org.springframework.http.HttpStatus;

/** HTTP 423 LOCKED: попытки теста закончились — нужна разблокировка администратором. */
public class QuizLockedException extends ApiException {

    public QuizLockedException() {
        super(HttpStatus.LOCKED, "Попытки теста закончились. Обратитесь к администратору, чтобы открыть новые попытки.");
    }
}
