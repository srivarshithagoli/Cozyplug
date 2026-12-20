package com.cozyplug.backend.dto;

import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Validated request payload for creating or updating a shelter request.
 */
public record ShelterRequestPayload(
        String id,
        @NotBlank(message = "Reference is required") String reference,
        @NotBlank(message = "Shelter is required") String shelter,
        @NotBlank(message = "Contact name is required") String contactName,
        String contactRole,
        @NotBlank(message = "Need is required") String need,
        @NotNull(message = "Category is required") InventoryCategory category,
        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be greater than 0")
        Integer quantity,
        @NotNull(message = "Status is required") RequestStatus status,
        @DecimalMin(value = "0.0", message = "Distance cannot be negative")
        Double distanceKm,
        String requestedAt,
        String neededBy,
        String notes
) {

    public ShelterRequest toEntity() {
        return new ShelterRequest(
                id,
                reference.trim(),
                shelter.trim(),
                contactName.trim(),
                contactRole,
                need.trim(),
                category,
                quantity,
                status,
                distanceKm,
                requestedAt,
                neededBy,
                notes
        );
    }
}
