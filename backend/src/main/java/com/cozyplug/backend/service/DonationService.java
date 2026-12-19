package com.cozyplug.backend.service;

import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.DonationStatus;
import com.cozyplug.backend.exception.BadRequestException;
import com.cozyplug.backend.exception.ResourceNotFoundException;
import com.cozyplug.backend.repository.DonationRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Business logic for creating, retrieving, and deleting donations.
 */
@Service
public class DonationService {

    private final DonationRepository donationRepository;
    private final Clock clock;

    public DonationService(DonationRepository donationRepository, Clock clock) {
        this.donationRepository = donationRepository;
        this.clock = clock;
    }

    /**
     * Validates required fields, applies server-side defaults, and persists a new donation.
     */
    public Donation createDonation(Donation donation) {
        validateForCreation(donation);
        applyCreationDefaults(donation);
        return donationRepository.save(donation);
    }

        /**
     * Updates an existing donation while preserving its original creation timestamp.
     */
    public Donation updateDonation(String id, Donation updatedDonation) {
        String normalizedId = requireValidId(id);

        Donation existingDonation = donationRepository.findById(normalizedId)
                .orElseThrow(() -> notFound(normalizedId));

        validateForUpdate(updatedDonation);

        updatedDonation.setId(normalizedId);
        updatedDonation.setCreatedAt(existingDonation.getCreatedAt());
        updatedDonation.setUpdatedAt(Instant.now(clock));

        return donationRepository.save(updatedDonation);
    }

    /**
     * Returns the donation with the given ID or throws {@link ResourceNotFoundException}.
     */
    public Donation getDonationById(String id) {
        String normalizedId = requireValidId(id);
        return donationRepository.findById(normalizedId)
                .orElseThrow(() -> notFound(normalizedId));
    }

    /**
     * Returns all stored donations.
     */
    public List<Donation> getAllDonations() {
        return donationRepository.findAll();
    }

    /**
     * Deletes the donation with the given ID or throws {@link ResourceNotFoundException} if absent.
     */
    public void deleteDonation(String id) {
        String normalizedId = requireValidId(id);
        boolean deleted = donationRepository.deleteById(normalizedId);
        if (!deleted) {
            throw notFound(normalizedId);
        }
    }

    private void validateForCreation(Donation donation) {
        if (donation == null) {
            throw new BadRequestException("Donation must not be null.");
        }
        requireNonBlank(donation.getDonorId(), "Donor ID is required.");
        requireNonBlank(donation.getTitle(), "Donation title is required.");
        if (donation.getCategory() == null) {
            throw new BadRequestException("Donation category is required.");
        }
        if (donation.getQuantity() == null || donation.getQuantity() < 1) {
            throw new BadRequestException("Donation quantity must be at least 1.");
        }
        requireNonBlank(donation.getLocation(), "Donation location is required.");
    }

    private void validateForUpdate(Donation donation) {
        if (donation == null) {
            throw new BadRequestException("Donation must not be null.");
        }
        requireNonBlank(donation.getDonorId(), "Donor ID is required.");
        requireNonBlank(donation.getTitle(), "Donation title is required.");
        if (donation.getCategory() == null) {
            throw new BadRequestException("Donation category is required.");
        }
        if (donation.getQuantity() == null || donation.getQuantity() < 1) {
            throw new BadRequestException("Donation quantity must be at least 1.");
        }
        requireNonBlank(donation.getLocation(), "Donation location is required.");
        if (donation.getStatus() == null) {
            throw new BadRequestException("Donation status is required.");
        }
    }

    private void applyCreationDefaults(Donation donation) {
        if (isBlank(donation.getId())) {
            donation.setId(UUID.randomUUID().toString());
        }
        donation.setStatus(DonationStatus.AVAILABLE);
        
        Instant now = Instant.now(clock);
        donation.setCreatedAt(now);
        donation.setUpdatedAt(now);
    }

    private String requireValidId(String id) {
        requireNonBlank(id, "Donation ID must not be blank.");
        return id.trim();
    }

    private void requireNonBlank(String value, String message) {
        if (isBlank(value)) {
            throw new BadRequestException(message);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private ResourceNotFoundException notFound(String id) {
        return new ResourceNotFoundException("Donation not found with id: " + id);
    }
}
