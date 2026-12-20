package com.cozyplug.backend.service;

import com.cozyplug.backend.entity.CollectionPoint;
import com.cozyplug.backend.exception.BadRequestException;
import com.cozyplug.backend.exception.ResourceNotFoundException;
import com.cozyplug.backend.repository.CollectionPointRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Business logic for managing collection points.
 */
@Service
public class CollectionPointService {

    private final CollectionPointRepository repository;

    public CollectionPointService(CollectionPointRepository repository) {
        this.repository = repository;
    }

    public CollectionPoint create(CollectionPoint point) {
        if (point == null) {
            throw new BadRequestException("Collection point must not be null.");
        }
        if (point.getId() == null || point.getId().isBlank()) {
            point.setId(UUID.randomUUID().toString());
        } else {
            point.setId(point.getId().trim());
        }
        return repository.save(point);
    }

    public CollectionPoint getById(String id) {
        String normalizedId = requireValidId(id);
        return repository.findById(normalizedId)
                .orElseThrow(() -> notFound(normalizedId));
    }

    public List<CollectionPoint> getAll() {
        return repository.findAll();
    }

    public CollectionPoint update(String id, CollectionPoint updatedPoint) {
        if (updatedPoint == null) {
            throw new BadRequestException("Collection point must not be null.");
        }
        String normalizedId = requireValidId(id);
        getById(normalizedId);
        updatedPoint.setId(normalizedId);
        return repository.save(updatedPoint);
    }

    public void delete(String id) {
        String normalizedId = requireValidId(id);
        if (!repository.deleteById(normalizedId)) {
            throw notFound(normalizedId);
        }
    }

    private String requireValidId(String id) {
        if (id == null || id.isBlank()) {
            throw new BadRequestException("Collection point ID must not be blank.");
        }
        return id.trim();
    }

    private ResourceNotFoundException notFound(String id) {
        return new ResourceNotFoundException("Collection point not found: " + id);
    }
}
