package com.cozyplug.backend.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends ApiException {

    private static final String ERROR_CODE = "CONFLICT";

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, ERROR_CODE, message);
    }
}
