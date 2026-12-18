package com.cozyplug.backend.service;

import com.cozyplug.backend.config.ApplicationProperties;
import com.cozyplug.backend.dto.HealthResponse;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/**
 * Provides application health metadata for operational probes.
 */
@Service
public class HealthService {

    private static final String STATUS_UP = "UP";

    private final ApplicationProperties applicationProperties;
    private final Clock clock;

    public HealthService(ApplicationProperties applicationProperties, Clock clock) {
        this.applicationProperties = applicationProperties;
        this.clock = clock;
    }

    public HealthResponse getHealthStatus() {
        return new HealthResponse(
                STATUS_UP,
                applicationProperties.name(),
                applicationProperties.version(),
                applicationProperties.environment(),
                Instant.now(clock)
        );
    }
}
