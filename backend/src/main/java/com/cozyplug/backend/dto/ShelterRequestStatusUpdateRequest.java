package com.cozyplug.backend.dto;

import com.cozyplug.backend.entity.RequestStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Validated request payload for updating only a shelter request's status.
 */
public record ShelterRequestStatusUpdateRequest(
        @NotNull(message = "Status is required") RequestStatus status
) {
}
