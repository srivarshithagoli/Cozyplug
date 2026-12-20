package com.cozyplug.backend.controller;

import com.cozyplug.backend.dto.AllocationRequest;
import com.cozyplug.backend.dto.AllocationWorkspaceResponse;
import com.cozyplug.backend.entity.Allocation;
import com.cozyplug.backend.entity.AllocationStatus;
import com.cozyplug.backend.exception.ConflictException;
import com.cozyplug.backend.exception.GlobalExceptionHandler;
import com.cozyplug.backend.service.AllocationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AllocationController.class)
@Import({GlobalExceptionHandler.class, AllocationControllerTest.TestClockConfig.class})
class AllocationControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-20T06:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AllocationService allocationService;

    @Test
    void getWorkspaceReturns200() throws Exception {
        when(allocationService.getWorkspace())
                .thenReturn(new AllocationWorkspaceResponse(List.of(), List.of(), List.of(sample(AllocationStatus.ASSIGNED)), List.of()));

        mockMvc.perform(get("/api/allocations/workspace"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.allocations[0].id").value("a-1"));
    }

    @Test
    void createAllocationReturns201AndValidatesInput() throws Exception {
        when(allocationService.createAllocation(any(AllocationRequest.class)))
                .thenReturn(sample(AllocationStatus.ASSIGNED));

        mockMvc.perform(post("/api/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "donationId": "don-1", "shelterRequestId": "req-1", "quantity": 5 }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("a-1"));

        mockMvc.perform(post("/api/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "donationId": "", "shelterRequestId": "", "quantity": 0 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("donationId")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("shelterRequestId")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("quantity")));
    }

    @Test
    void duplicateAssignmentReturns409() throws Exception {
        when(allocationService.createAllocation(any(AllocationRequest.class)))
                .thenThrow(new ConflictException("This donation is already assigned to the selected shelter request."));

        mockMvc.perform(post("/api/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "donationId": "don-1", "shelterRequestId": "req-1" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }

    @Test
    void confirmAndDeleteEndpointsWork() throws Exception {
        when(allocationService.confirmAllocation("a-1")).thenReturn(sample(AllocationStatus.CONFIRMED));
        doNothing().when(allocationService).deleteAllocation("a-1");

        mockMvc.perform(patch("/api/allocations/a-1/confirm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));

        mockMvc.perform(delete("/api/allocations/a-1"))
                .andExpect(status().isNoContent());

        verify(allocationService).deleteAllocation("a-1");
    }

    private Allocation sample(AllocationStatus status) {
        return new Allocation("a-1", "don-1", "req-1", 5, 90, status,
                "Coats", "WINTER_ESSENTIALS", "Hyderabad", "North Hall", "REQ-1", "Coats", NOW, NOW);
    }

    @TestConfiguration
    static class TestClockConfig {

        @Bean
        Clock testClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }
}
