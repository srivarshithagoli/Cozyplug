package com.cozyplug.backend.controller;

import com.cozyplug.backend.dto.AllocationMatchDto;
import com.cozyplug.backend.dto.AllocationRequest;
import com.cozyplug.backend.dto.AllocationWorkspaceResponse;
import com.cozyplug.backend.dto.ApiResponse;
import com.cozyplug.backend.entity.Allocation;
import com.cozyplug.backend.service.AllocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for Smart Allocation / Match & Assign workflows.
 */
@RestController
@RequestMapping("/api/allocations")
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @GetMapping("/workspace")
    public ResponseEntity<ApiResponse<AllocationWorkspaceResponse>> getWorkspace() {
        return ResponseEntity.ok(ApiResponse.success(allocationService.getWorkspace()));
    }

    @GetMapping("/matches")
    public ResponseEntity<ApiResponse<List<AllocationMatchDto>>> getMatches() {
        return ResponseEntity.ok(ApiResponse.success(allocationService.generateMatches()));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Allocation>>> getAllAllocations() {
        return ResponseEntity.ok(ApiResponse.success(allocationService.getAllAllocations()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Allocation>> getAllocationById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(allocationService.getAllocationById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Allocation>> createAllocation(
            @Valid @RequestBody AllocationRequest request) {
        Allocation created = allocationService.createAllocation(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Donation matched", created));
    }

    @PatchMapping("/{id}/confirm")
    public ResponseEntity<ApiResponse<Allocation>> confirmAllocation(@PathVariable String id) {
        Allocation confirmed = allocationService.confirmAllocation(id);
        return ResponseEntity.ok(ApiResponse.success("Allocation confirmed", confirmed));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAllocation(@PathVariable String id) {
        allocationService.deleteAllocation(id);
        return ResponseEntity.noContent().build();
    }
}
