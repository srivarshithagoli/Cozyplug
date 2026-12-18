package com.cozyplug.backend.dto;

/**
 * Describes a single field- or parameter-level validation violation.
 */
public record FieldValidationError(
        String field,
        String message
) {
}
