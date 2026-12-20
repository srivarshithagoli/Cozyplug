package com.cozyplug.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Validated request payload for assigning a donation to a shelter request.
 */
public record AllocationRequest(
        @NotBlank(message = "Donation ID is required") String donationId,
        @NotBlank(message = "Shelter request ID is required") String shelterRequestId,
        @Min(value = 1, message = "Quantity must be greater than 0") Integer quantity
) {
}
