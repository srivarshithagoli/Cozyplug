package com.cozyplug.backend.controller;

import com.cozyplug.backend.dto.ApiResponse;
import com.cozyplug.backend.dto.CollectionPointRequest;
import com.cozyplug.backend.entity.CollectionPoint;
import com.cozyplug.backend.service.CollectionPointService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for managing collection points.
 */
@RestController
@RequestMapping("/api/collection-points")
public class CollectionPointController {

    private final CollectionPointService collectionPointService;

    public CollectionPointController(CollectionPointService collectionPointService) {
        this.collectionPointService = collectionPointService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CollectionPoint>> createCollectionPoint(
            @Valid @RequestBody CollectionPointRequest request) {
        CollectionPoint created = collectionPointService.create(request.toEntity());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Collection point created", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CollectionPoint>>> getAllCollectionPoints() {
        List<CollectionPoint> points = collectionPointService.getAll();
        return ResponseEntity.ok(ApiResponse.success(points));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CollectionPoint>> getCollectionPointById(@PathVariable String id) {
        CollectionPoint point = collectionPointService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(point));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CollectionPoint>> updateCollectionPoint(
            @PathVariable String id,
            @Valid @RequestBody CollectionPointRequest request) {
        CollectionPoint updated = collectionPointService.update(id, request.toEntity());
        return ResponseEntity.ok(ApiResponse.success("Collection point updated", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCollectionPoint(@PathVariable String id) {
        collectionPointService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
