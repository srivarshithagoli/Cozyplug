package com.cozyplug.backend.service;

import com.cozyplug.backend.dto.AllocationMatchDto;
import com.cozyplug.backend.dto.AllocationRequest;
import com.cozyplug.backend.dto.AllocationWorkspaceResponse;
import com.cozyplug.backend.dto.AllocationWorkspaceResponse.OpenShelterRequestDto;
import com.cozyplug.backend.entity.Allocation;
import com.cozyplug.backend.entity.AllocationStatus;
import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.DonationStatus;
import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
import com.cozyplug.backend.exception.BadRequestException;
import com.cozyplug.backend.exception.ConflictException;
import com.cozyplug.backend.exception.ResourceNotFoundException;
import com.cozyplug.backend.repository.AllocationRepository;
import com.cozyplug.backend.repository.DonationRepository;
import com.cozyplug.backend.repository.ShelterRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Coordinates matching, assignment, confirmation, and removal of donations allocated to shelter requests.
 */
@Service
public class AllocationService {

    private static final Logger log = LoggerFactory.getLogger(AllocationService.class);

    private final AllocationRepository allocationRepository;
    private final DonationRepository donationRepository;
    private final ShelterRequestRepository shelterRequestRepository;
    private final AllocationMatcher allocationMatcher;
    private final Clock clock;

    private final Object allocationLock = new Object();

    public AllocationService(
            AllocationRepository allocationRepository,
            DonationRepository donationRepository,
            ShelterRequestRepository shelterRequestRepository,
            AllocationMatcher allocationMatcher,
            Clock clock
    ) {
        this.allocationRepository = allocationRepository;
        this.donationRepository = donationRepository;
        this.shelterRequestRepository = shelterRequestRepository;
        this.allocationMatcher = allocationMatcher;
        this.clock = clock;
    }

    public AllocationWorkspaceResponse getWorkspace() {
        List<Donation> allDonations = donationRepository.findAll();
        List<ShelterRequest> allRequests = shelterRequestRepository.findAll();
        List<Allocation> allAllocations = allocationRepository.findAll();

        Set<String> existingDonationIds = allDonations.stream()
                .map(Donation::getId)
                .collect(Collectors.toSet());
        Set<String> existingRequestIds = allRequests.stream()
                .map(ShelterRequest::getId)
                .collect(Collectors.toSet());

        // Exclude completely orphaned allocations (neither referenced donation nor request exists)
        // from the active workspace so stale deleted test records do not distort counts.
        List<Allocation> activeAllocations = allAllocations.stream()
                .filter(allocation -> existingDonationIds.contains(allocation.getDonationId())
                        || existingRequestIds.contains(allocation.getShelterRequestId()))
                .sorted(Comparator.comparing(
                        Allocation::getUpdatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .toList();

        Map<String, Integer> allocatedByRequest = sumAllocatedByRequest(activeAllocations);
        Set<String> existingPairs = existingPairKeys(activeAllocations);

        List<Donation> availableDonations = allDonations.stream()
                .filter(donation -> donation.getStatus() == DonationStatus.AVAILABLE
                        && donation.getQuantity() != null
                        && donation.getQuantity() > 0)
                .toList();

        List<ShelterRequest> openRequests = allRequests.stream()
                .filter(request -> request.getStatus() != null && request.getStatus() != RequestStatus.FULFILLED)
                .sorted(Comparator.comparingInt(request -> urgencyOrder(request.getStatus())))
                .toList();

        Map<String, Integer> remainingByRequest = new HashMap<>();
        List<OpenShelterRequestDto> openRequestDtos = openRequests.stream()
                .map(request -> {
                    int total = request.getQuantity() != null ? request.getQuantity() : 0;
                    int allocated = allocatedByRequest.getOrDefault(request.getId(), 0);
                    int remaining = Math.max(0, total - allocated);
                    remainingByRequest.put(request.getId(), remaining);
                    return toOpenRequestDto(request, allocated, remaining);
                })
                .toList();

        List<AllocationMatchDto> matches = allocationMatcher.generateMatches(
                availableDonations,
                openRequests,
                remainingByRequest,
                existingPairs
        );

        return new AllocationWorkspaceResponse(availableDonations, openRequestDtos, activeAllocations, matches);
    }

    public List<AllocationMatchDto> generateMatches() {
        return getWorkspace().matches();
    }

    public List<Allocation> getAllAllocations() {
        return allocationRepository.findAll();
    }

    public Allocation getAllocationById(String id) {
        String normalizedId = requireValidId(id, "Allocation ID must not be blank.");
        return allocationRepository.findById(normalizedId)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found: " + normalizedId));
    }

    public Allocation createAllocation(AllocationRequest request) {
        if (request == null) {
            throw new BadRequestException("Allocation request must not be null.");
        }
        String donationId = requireValidId(request.donationId(), "Donation ID is required.");
        String shelterRequestId = requireValidId(request.shelterRequestId(), "Shelter request ID is required.");

        synchronized (allocationLock) {
            Donation donation = donationRepository.findById(donationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Donation not found with id: " + donationId));
            ShelterRequest shelterRequest = shelterRequestRepository.findById(shelterRequestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Shelter request not found: " + shelterRequestId));

            if (donation.getStatus() != DonationStatus.AVAILABLE
                    || donation.getQuantity() == null
                    || donation.getQuantity() <= 0) {
                throw new ConflictException("Donation is not available for allocation.");
            }
            if (shelterRequest.getStatus() == RequestStatus.FULFILLED) {
                throw new ConflictException("Shelter request is already fulfilled.");
            }

            List<Allocation> existingAllocations = allocationRepository.findAll();
            boolean duplicateExists = existingAllocations.stream()
                    .anyMatch(existing -> donationId.equals(existing.getDonationId())
                            && shelterRequestId.equals(existing.getShelterRequestId()));
            if (duplicateExists) {
                throw new ConflictException("This donation is already assigned to the selected shelter request.");
            }

            int alreadyAllocated = existingAllocations.stream()
                    .filter(existing -> shelterRequestId.equals(existing.getShelterRequestId()))
                    .mapToInt(existing -> existing.getQuantity() != null ? existing.getQuantity() : 0)
                    .sum();
            int totalRequested = shelterRequest.getQuantity() != null ? shelterRequest.getQuantity() : 0;
            int remainingNeeded = totalRequested - alreadyAllocated;

            if (remainingNeeded <= 0) {
                throw new ConflictException("Shelter request is already fully allocated.");
            }

            int allocatedQuantity = request.quantity() != null
                    ? request.quantity()
                    : Math.min(donation.getQuantity(), remainingNeeded);

            if (allocatedQuantity < 1) {
                throw new BadRequestException("Allocated quantity must be greater than 0.");
            }
            if (allocatedQuantity > donation.getQuantity()) {
                throw new BadRequestException(
                        "Cannot allocate " + allocatedQuantity + " items; only " + donation.getQuantity() + " available.");
            }
            if (allocatedQuantity > remainingNeeded) {
                throw new BadRequestException(
                        "Cannot allocate " + allocatedQuantity + " items; only " + remainingNeeded + " still needed.");
            }

            int score = allocationMatcher.score(donation, shelterRequest, remainingNeeded);
            Instant now = Instant.now(clock);

            Allocation allocation = new Allocation(
                    UUID.randomUUID().toString(),
                    donation.getId(),
                    shelterRequest.getId(),
                    allocatedQuantity,
                    score,
                    AllocationStatus.ASSIGNED,
                    donation.getTitle(),
                    donation.getCategory() != null ? donation.getCategory().name() : null,
                    donation.getLocation(),
                    shelterRequest.getShelter(),
                    shelterRequest.getReference(),
                    shelterRequest.getNeed(),
                    now,
                    now
            );

            Integer originalQuantity = donation.getQuantity();
            DonationStatus originalStatus = donation.getStatus();
            Instant originalUpdatedAt = donation.getUpdatedAt();

            int remainingDonationQuantity = originalQuantity - allocatedQuantity;
            donation.setQuantity(remainingDonationQuantity);
            if (remainingDonationQuantity == 0) {
                donation.setStatus(DonationStatus.RESERVED);
            }
            donation.setUpdatedAt(now);

            donationRepository.save(donation);
            try {
                return allocationRepository.save(allocation);
            } catch (RuntimeException ex) {
                rollbackDonation(donation, originalQuantity, originalStatus, originalUpdatedAt);
                throw ex;
            }
        }
    }

    public Allocation confirmAllocation(String id) {
        String normalizedId = requireValidId(id, "Allocation ID must not be blank.");

        synchronized (allocationLock) {
            Allocation allocation = getAllocationById(normalizedId);
            if (allocation.getStatus() == AllocationStatus.CONFIRMED) {
                throw new ConflictException("Allocation is already confirmed.");
            }

            // Compute other confirmed quantities before mutating state so we do not depend
            // on DynamoDB Scan reflecting a just-written item.
            List<Allocation> existingAllocations = allocationRepository.findAll();
            int otherConfirmedTotal = existingAllocations.stream()
                    .filter(existing -> !normalizedId.equals(existing.getId())
                            && allocation.getShelterRequestId().equals(existing.getShelterRequestId())
                            && existing.getStatus() == AllocationStatus.CONFIRMED)
                    .mapToInt(existing -> existing.getQuantity() != null ? existing.getQuantity() : 0)
                    .sum();
            int confirmedTotal = otherConfirmedTotal + (allocation.getQuantity() != null ? allocation.getQuantity() : 0);

            AllocationStatus originalAllocationStatus = allocation.getStatus();
            Instant originalAllocationUpdatedAt = allocation.getUpdatedAt();

            Instant now = Instant.now(clock);
            allocation.setStatus(AllocationStatus.CONFIRMED);
            allocation.setUpdatedAt(now);
            allocationRepository.save(allocation);

            Donation updatedDonation = null;
            DonationStatus originalDonationStatus = null;
            Instant originalDonationUpdatedAt = null;

            try {
                Donation donation = donationRepository.findById(allocation.getDonationId()).orElse(null);
                if (donation != null && donation.getQuantity() != null && donation.getQuantity() == 0) {
                    originalDonationStatus = donation.getStatus();
                    originalDonationUpdatedAt = donation.getUpdatedAt();
                    donation.setStatus(DonationStatus.DONATED);
                    donation.setUpdatedAt(now);
                    donationRepository.save(donation);
                    updatedDonation = donation;
                }

                ShelterRequest shelterRequest = shelterRequestRepository.findById(allocation.getShelterRequestId())
                        .orElse(null);
                if (shelterRequest != null) {
                    int requestedTotal = shelterRequest.getQuantity() != null ? shelterRequest.getQuantity() : 0;
                    if (confirmedTotal >= requestedTotal && requestedTotal > 0) {
                        shelterRequest.setStatus(RequestStatus.FULFILLED);
                    } else if (shelterRequest.getStatus() != RequestStatus.FULFILLED) {
                        shelterRequest.setStatus(RequestStatus.IN_TRANSIT);
                    }
                    shelterRequestRepository.save(shelterRequest);
                }
            } catch (RuntimeException ex) {
                if (updatedDonation != null) {
                    rollbackDonation(updatedDonation, updatedDonation.getQuantity(), originalDonationStatus, originalDonationUpdatedAt);
                }
                allocation.setStatus(originalAllocationStatus);
                allocation.setUpdatedAt(originalAllocationUpdatedAt);
                safeSaveAllocation(allocation);
                throw ex;
            }

            return allocation;
        }
    }

    public void deleteAllocation(String id) {
        String normalizedId = requireValidId(id, "Allocation ID must not be blank.");

        synchronized (allocationLock) {
            Allocation allocation = getAllocationById(normalizedId);
            if (allocation.getStatus() == AllocationStatus.CONFIRMED) {
                throw new ConflictException("Confirmed allocations cannot be removed.");
            }

            // Delete first so a failed delete never double-credits the donation quantity.
            boolean deleted = allocationRepository.deleteById(normalizedId);
            if (!deleted) {
                throw new ResourceNotFoundException("Allocation not found: " + normalizedId);
            }

            try {
                donationRepository.findById(allocation.getDonationId()).ifPresent(donation -> {
                    int currentQuantity = donation.getQuantity() != null ? donation.getQuantity() : 0;
                    int restoredQuantity = currentQuantity + (allocation.getQuantity() != null ? allocation.getQuantity() : 0);
                    donation.setQuantity(restoredQuantity);
                    if (donation.getStatus() == DonationStatus.RESERVED && restoredQuantity > 0) {
                        donation.setStatus(DonationStatus.AVAILABLE);
                    }
                    donation.setUpdatedAt(Instant.now(clock));
                    donationRepository.save(donation);
                });
            } catch (RuntimeException ex) {
                safeSaveAllocation(allocation);
                throw ex;
            }
        }
    }

    private void rollbackDonation(
            Donation donation,
            Integer originalQuantity,
            DonationStatus originalStatus,
            Instant originalUpdatedAt
    ) {
        try {
            donation.setQuantity(originalQuantity);
            donation.setStatus(originalStatus);
            donation.setUpdatedAt(originalUpdatedAt);
            donationRepository.save(donation);
        } catch (RuntimeException rollbackEx) {
            log.error("Failed to roll back donation '{}' after allocation error.", donation.getId(), rollbackEx);
        }
    }

    private void safeSaveAllocation(Allocation allocation) {
        try {
            allocationRepository.save(allocation);
        } catch (RuntimeException rollbackEx) {
            log.error("Failed to roll back allocation '{}' after error.", allocation.getId(), rollbackEx);
        }
    }

    private Map<String, Integer> sumAllocatedByRequest(List<Allocation> allocations) {
        Map<String, Integer> totals = new HashMap<>();
        for (Allocation allocation : allocations) {
            int qty = allocation.getQuantity() != null ? allocation.getQuantity() : 0;
            totals.merge(allocation.getShelterRequestId(), qty, Integer::sum);
        }
        return totals;
    }

    private Set<String> existingPairKeys(List<Allocation> allocations) {
        Set<String> keys = new HashSet<>();
        for (Allocation allocation : allocations) {
            keys.add(AllocationMatcher.pairKey(allocation.getDonationId(), allocation.getShelterRequestId()));
        }
        return keys;
    }

    private OpenShelterRequestDto toOpenRequestDto(ShelterRequest request, int allocated, int remaining) {
        return new OpenShelterRequestDto(
                request.getId(),
                request.getReference(),
                request.getShelter(),
                request.getContactName(),
                request.getContactRole(),
                request.getNeed(),
                request.getCategory(),
                request.getQuantity(),
                allocated,
                remaining,
                request.getStatus(),
                request.getDistanceKm(),
                request.getRequestedAt(),
                request.getNeededBy(),
                request.getNotes()
        );
    }

    private int urgencyOrder(RequestStatus status) {
        return switch (status) {
            case CRITICAL -> 0;
            case HIGH -> 1;
            case OPEN -> 2;
            case IN_TRANSIT -> 3;
            case FULFILLED -> 4;
        };
    }

    private String requireValidId(String id, String message) {
        if (id == null || id.isBlank()) {
            throw new BadRequestException(message);
        }
        return id.trim();
    }
}
