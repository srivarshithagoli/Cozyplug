package com.cozyplug.backend.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties(prefix = "app")
public record ApplicationProperties(
        @NotBlank String name,
        @NotBlank String version,
        @NotBlank String environment,
        @NotNull @Valid CorsProperties cors,
        @NotNull @Valid AwsProperties aws
) {

    public record CorsProperties(
            @NotNull List<String> allowedOrigins
    ) {
        public CorsProperties {
            allowedOrigins = allowedOrigins == null
                    ? List.of()
                    : allowedOrigins.stream()
                            .filter(origin -> origin != null && !origin.isBlank())
                            .map(String::trim)
                            .toList();
        }
    }

    public record AwsProperties(
            @NotBlank String region,
            @NotNull @Valid DynamoDbProperties dynamodb
    ) {
    }

    public record DynamoDbProperties(
            String endpoint,
            @NotBlank String tablePrefix,
            String accessKey,
            String secretKey
    ) {
    }
}
