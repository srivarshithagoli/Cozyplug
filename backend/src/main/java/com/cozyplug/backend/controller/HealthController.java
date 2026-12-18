package com.cozyplug.backend.controller;

import com.cozyplug.backend.dto.ApiResponse;
import com.cozyplug.backend.dto.HealthResponse;
import com.cozyplug.backend.service.HealthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Health check endpoint for uptime and deployment verification.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<HealthResponse>> checkHealth() {
        HealthResponse health = healthService.getHealthStatus();
        return ResponseEntity.ok(ApiResponse.success("Service is healthy", health, health.timestamp()));
    }
}
