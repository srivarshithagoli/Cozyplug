package com.cozyplug.backend.service;

import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
import com.cozyplug.backend.exception.BadRequestException;
import com.cozyplug.backend.exception.ResourceNotFoundException;
import com.cozyplug.backend.repository.ShelterRequestRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Business logic for creating, retrieving, updating, and deleting shelter requests.
 */
@Service
public class ShelterRequestService {

    private final ShelterRequestRepository repository;
    private final Clock clock;

    public ShelterRequestService(ShelterRequestRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public ShelterRequest create(ShelterRequest request) {
        validate(request);
        if (isBlank(request.getId())) {
            request.setId(UUID.randomUUID().toString());
        } else {
            request.setId(request.getId().trim());
        }
        if (request.getStatus() == null) {
            request.setStatus(RequestStatus.OPEN);
        }
        if (isBlank(request.getRequestedAt())) {
            request.setRequestedAt(Instant.now(clock).toString());
        }
        return repository.save(request);
    }

    public ShelterRequest getById(String id) {
        String normalizedId = requireValidId(id);
        return repository.findById(normalizedId)
                .orElseThrow(() -> notFound(normalizedId));
    }

    public List<ShelterRequest> getAll() {
        return repository.findAll();
    }

    public ShelterRequest update(String id, ShelterRequest updatedRequest) {
        String normalizedId = requireValidId(id);
        validate(updatedRequest);
        ShelterRequest existing = getById(normalizedId);
        updatedRequest.setId(normalizedId);
        if (isBlank(updatedRequest.getRequestedAt())) {
            updatedRequest.setRequestedAt(existing.getRequestedAt());
        }
        if (updatedRequest.getStatus() == null) {
            updatedRequest.setStatus(existing.getStatus());
        }
        return repository.save(updatedRequest);
    }

    public ShelterRequest updateStatus(String id, RequestStatus status) {
        String normalizedId = requireValidId(id);
        if (status == null) {
            throw new BadRequestException("Status is required.");
        }
        ShelterRequest existing = getById(normalizedId);
        existing.setStatus(status);
        return repository.save(existing);
    }

    public void delete(String id) {
        String normalizedId = requireValidId(id);
        if (!repository.deleteById(normalizedId)) {
            throw notFound(normalizedId);
        }
    }

    private void validate(ShelterRequest request) {
        if (request == null) {
            throw new BadRequestException("Shelter request must not be null.");
        }
        requireNonBlank(request.getReference(), "Reference is required.");
        requireNonBlank(request.getShelter(), "Shelter name is required.");
        requireNonBlank(request.getContactName(), "Contact name is required.");
        requireNonBlank(request.getNeed(), "Need description is required.");
        if (request.getCategory() == null) {
            throw new BadRequestException("Category is required.");
        }
        if (request.getQuantity() == null || request.getQuantity() < 1) {
            throw new BadRequestException("Quantity must be greater than 0.");
        }
        if (request.getDistanceKm() != null && request.getDistanceKm() < 0) {
            throw new BadRequestException("Distance cannot be negative.");
        }
    }

    private String requireValidId(String id) {
        requireNonBlank(id, "Shelter request ID must not be blank.");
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
        return new ResourceNotFoundException("Shelter request not found: " + id);
    }
}
