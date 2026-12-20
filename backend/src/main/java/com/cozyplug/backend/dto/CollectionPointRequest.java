package com.cozyplug.backend.dto;

import com.cozyplug.backend.entity.CollectionPoint;
import com.cozyplug.backend.entity.CollectionPointStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Validated request payload for creating or updating a collection point.
 */
public record CollectionPointRequest(
        String id,
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Neighborhood is required") String neighborhood,
        @NotBlank(message = "Address is required") String address,
        @NotNull(message = "Status is required") CollectionPointStatus status,
        String hours,
        @Min(value = 0, message = "Capacity percent must be at least 0")
        @Max(value = 100, message = "Capacity percent must be at most 100")
        Integer capacityPercent,
        List<@NotBlank(message = "Accepted items must not contain null or blank values") String> acceptedItems,
        String lead,
        @Min(value = 0, message = "Volunteers cannot be negative")
        Integer volunteers,
        String lastIntake
) {

    public CollectionPoint toEntity() {
        List<String> normalizedItems = acceptedItems == null
                ? List.of()
                : acceptedItems.stream().map(String::trim).toList();

        return new CollectionPoint(
                id,
                name.trim(),
                neighborhood.trim(),
                address.trim(),
                status,
                hours,
                capacityPercent,
                normalizedItems,
                lead,
                volunteers,
                lastIntake
        );
    }
}
