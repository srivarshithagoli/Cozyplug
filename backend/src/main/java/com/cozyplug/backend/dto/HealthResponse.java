package com.cozyplug.backend.dto;

import java.time.Instant;

/**
 * Payload returned by the service health endpoint.
 */
public record HealthResponse(
        String status,
        String service,
        String version,
        String environment,
        Instant timestamp
) {
}
