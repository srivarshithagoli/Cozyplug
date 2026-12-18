package com.cozyplug.backend.controller;

import com.cozyplug.backend.dto.HealthResponse;
import com.cozyplug.backend.exception.GlobalExceptionHandler;
import com.cozyplug.backend.service.HealthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
@Import({GlobalExceptionHandler.class, HealthControllerTest.TestClockConfig.class})
class HealthControllerTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-18T17:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HealthService healthService;

    @Test
    void checkHealthReturnsStandardSuccessEnvelope() throws Exception {
        HealthResponse response = new HealthResponse(
                "UP",
                "cozyplug-backend",
                "0.1.0-SNAPSHOT",
                "dev",
                FIXED_INSTANT
        );
        when(healthService.getHealthStatus()).thenReturn(response);

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Service is healthy"))
                .andExpect(jsonPath("$.timestamp").value(FIXED_INSTANT.toString()))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.service").value("cozyplug-backend"))
                .andExpect(jsonPath("$.data.version").value("0.1.0-SNAPSHOT"))
                .andExpect(jsonPath("$.data.environment").value("dev"))
                .andExpect(jsonPath("$.data.timestamp").value(FIXED_INSTANT.toString()));
    }

    @Test
    void unsupportedHttpMethodReturnsStandardErrorResponse() throws Exception {
        mockMvc.perform(post("/api/health"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.path").value("/api/health"))
                .andExpect(jsonPath("$.timestamp").value(FIXED_INSTANT.toString()));
    }

    @TestConfiguration
    static class TestClockConfig {

        @Bean
        Clock testClock() {
            return Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
        }
    }
}
