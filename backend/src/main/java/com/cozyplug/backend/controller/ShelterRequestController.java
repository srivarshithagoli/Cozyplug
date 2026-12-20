package com.cozyplug.backend.controller;

import com.cozyplug.backend.dto.ApiResponse;
import com.cozyplug.backend.dto.ShelterRequestPayload;
import com.cozyplug.backend.dto.ShelterRequestStatusUpdateRequest;
import com.cozyplug.backend.entity.ShelterRequest;
import com.cozyplug.backend.service.ShelterRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for managing shelter requests.
 */
@RestController
@RequestMapping("/api/shelter-requests")
public class ShelterRequestController {

    private final ShelterRequestService shelterRequestService;

    public ShelterRequestController(ShelterRequestService shelterRequestService) {
        this.shelterRequestService = shelterRequestService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ShelterRequest>> createShelterRequest(
            @Valid @RequestBody ShelterRequestPayload request) {
        ShelterRequest created = shelterRequestService.create(request.toEntity());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Shelter request created", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ShelterRequest>>> getAllShelterRequests() {
        List<ShelterRequest> requests = shelterRequestService.getAll();
        return ResponseEntity.ok(ApiResponse.success(requests));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ShelterRequest>> getShelterRequestById(@PathVariable String id) {
        ShelterRequest request = shelterRequestService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ShelterRequest>> updateShelterRequest(
            @PathVariable String id,
            @Valid @RequestBody ShelterRequestPayload request) {
        ShelterRequest updated = shelterRequestService.update(id, request.toEntity());
        return ResponseEntity.ok(ApiResponse.success("Shelter request updated", updated));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ShelterRequest>> updateShelterRequestStatus(
            @PathVariable String id,
            @Valid @RequestBody ShelterRequestStatusUpdateRequest request) {
        ShelterRequest updated = shelterRequestService.updateStatus(id, request.status());
        return ResponseEntity.ok(ApiResponse.success("Shelter request status updated", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteShelterRequest(@PathVariable String id) {
        shelterRequestService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
