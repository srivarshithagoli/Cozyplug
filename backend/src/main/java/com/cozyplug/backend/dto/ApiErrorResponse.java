package com.cozyplug.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Standard response contract for API error responses.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
        boolean success,
        int status,
        String error,
        String message,
        String path,
        Instant timestamp,
        List<FieldValidationError> errors
) {

    public ApiErrorResponse {
        errors = errors == null ? null : List.copyOf(errors);
    }

    public static ApiErrorResponse of(
            int status,
            String error,
            String message,
            String path,
            Instant timestamp
    ) {
        return new ApiErrorResponse(false, status, error, message, path, timestamp, null);
    }

    public static ApiErrorResponse validationError(
            int status,
            String error,
            String message,
            String path,
            Instant timestamp,
            List<FieldValidationError> errors
    ) {
        return new ApiErrorResponse(false, status, error, message, path, timestamp, errors);
    }
}
