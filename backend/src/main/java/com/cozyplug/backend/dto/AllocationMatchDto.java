package com.cozyplug.backend.dto;

import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;

/**
 * Ranked candidate match between an available donation and an open shelter request.
 */
public record AllocationMatchDto(
        String donationId,
        String donationTitle,
        String shelterRequestId,
        String shelterReference,
        String shelterName,
        InventoryCategory category,
        RequestStatus urgency,
        int suggestedQuantity,
        int score,
        Double distanceKm,
        String reason
) {
}
