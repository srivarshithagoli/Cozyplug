package com.cozyplug.backend.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends ApiException {

    private static final String ERROR_CODE = "BAD_REQUEST";

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, ERROR_CODE, message);
    }
}
