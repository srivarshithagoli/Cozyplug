package com.cozyplug.backend.dto;

import com.cozyplug.backend.entity.Allocation;
import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;

import java.util.List;

/**
 * Combined payload for the Smart Allocation workspace.
 */
public record AllocationWorkspaceResponse(
        List<Donation> availableDonations,
        List<OpenShelterRequestDto> openRequests,
        List<Allocation> allocations,
        List<AllocationMatchDto> matches
) {

    public record OpenShelterRequestDto(
            String id,
            String reference,
            String shelter,
            String contactName,
            String contactRole,
            String need,
            InventoryCategory category,
            Integer quantity,
            int allocatedQuantity,
            int remainingQuantity,
            RequestStatus status,
            Double distanceKm,
            String requestedAt,
            String neededBy,
            String notes
    ) {
    }
}
