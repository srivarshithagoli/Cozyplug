package com.cozyplug.backend.controller;

import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
import com.cozyplug.backend.exception.GlobalExceptionHandler;
import com.cozyplug.backend.exception.ResourceNotFoundException;
import com.cozyplug.backend.service.ShelterRequestService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShelterRequestController.class)
@Import({GlobalExceptionHandler.class, ShelterRequestControllerTest.TestClockConfig.class})
class ShelterRequestControllerTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-20T06:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ShelterRequestService shelterRequestService;

    @Test
    void createReturns201WithApiResponse() throws Exception {
        when(shelterRequestService.create(any(ShelterRequest.class)))
                .thenReturn(sampleRequest("req-1"));

        mockMvc.perform(post("/api/shelter-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Shelter request created"))
                .andExpect(jsonPath("$.data.id").value("req-1"))
                .andExpect(jsonPath("$.data.category").value("COATS"))
                .andExpect(jsonPath("$.data.status").value("CRITICAL"));
    }

    @Test
    void getAllReturns200() throws Exception {
        when(shelterRequestService.getAll()).thenReturn(List.of(sampleRequest("req-1")));

        mockMvc.perform(get("/api/shelter-requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value("req-1"));
    }

    @Test
    void getByIdReturns200And404WhenMissing() throws Exception {
        when(shelterRequestService.getById("req-1")).thenReturn(sampleRequest("req-1"));
        when(shelterRequestService.getById("missing"))
                .thenThrow(new ResourceNotFoundException("Shelter request not found: missing"));

        mockMvc.perform(get("/api/shelter-requests/req-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("req-1"));

        mockMvc.perform(get("/api/shelter-requests/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void updateReturns200() throws Exception {
        ShelterRequest updated = sampleRequest("req-1");
        updated.setQuantity(40);
        when(shelterRequestService.update(eq("req-1"), any(ShelterRequest.class)))
                .thenReturn(updated);

        mockMvc.perform(put("/api/shelter-requests/req-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Shelter request updated"))
                .andExpect(jsonPath("$.data.quantity").value(40));
    }

    @Test
    void patchStatusReturns200AndRejectsNullStatus() throws Exception {
        ShelterRequest updated = sampleRequest("req-1");
        updated.setStatus(RequestStatus.FULFILLED);
        when(shelterRequestService.updateStatus("req-1", RequestStatus.FULFILLED))
                .thenReturn(updated);

        mockMvc.perform(patch("/api/shelter-requests/req-1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "FULFILLED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Shelter request status updated"))
                .andExpect(jsonPath("$.data.status").value("FULFILLED"));

        mockMvc.perform(patch("/api/shelter-requests/req-1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": null }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("status")));
    }

    @Test
    void deleteReturns204() throws Exception {
        doNothing().when(shelterRequestService).delete("req-1");

        mockMvc.perform(delete("/api/shelter-requests/req-1"))
                .andExpect(status().isNoContent());

        verify(shelterRequestService).delete("req-1");
    }

    @Test
    void createRejectsMissingFieldsAndNonPositiveQuantity() throws Exception {
        String invalidJson = """
                {
                  "reference": " ",
                  "shelter": "",
                  "contactName": null,
                  "need": "",
                  "category": null,
                  "quantity": 0,
                  "status": null,
                  "distanceKm": -1.5
                }
                """;

        mockMvc.perform(post("/api/shelter-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("reference")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("shelter")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("contactName")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("need")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("category")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("quantity")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("status")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("distanceKm")));

        verifyNoInteractions(shelterRequestService);
    }

    private ShelterRequest sampleRequest(String id) {
        return new ShelterRequest(
                id,
                "REQ-2041",
                "North Hall",
                "Elena Ramirez",
                "Shift lead",
                "Adult winter coats",
                InventoryCategory.COATS,
                30,
                RequestStatus.CRITICAL,
                2.4,
                "2026-12-18T06:15:00",
                "2026-12-19T18:00:00",
                "Sizes L-XXL preferred"
        );
    }

    private String validJson() {
        return """
                {
                  "reference": "REQ-2041",
                  "shelter": "North Hall",
                  "contactName": "Elena Ramirez",
                  "contactRole": "Shift lead",
                  "need": "Adult winter coats",
                  "category": "COATS",
                  "quantity": 30,
                  "status": "CRITICAL",
                  "distanceKm": 2.4,
                  "requestedAt": "2026-12-18T06:15:00",
                  "neededBy": "2026-12-19T18:00:00",
                  "notes": "Sizes L-XXL preferred"
                }
                """;
    }

    @TestConfiguration
    static class TestClockConfig {

        @Bean
        Clock testClock() {
            return Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
        }
    }
}
