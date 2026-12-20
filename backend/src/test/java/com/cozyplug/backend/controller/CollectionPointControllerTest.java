package com.cozyplug.backend.controller;

import com.cozyplug.backend.entity.CollectionPoint;
import com.cozyplug.backend.entity.CollectionPointStatus;
import com.cozyplug.backend.exception.GlobalExceptionHandler;
import com.cozyplug.backend.exception.ResourceNotFoundException;
import com.cozyplug.backend.service.CollectionPointService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CollectionPointController.class)
@Import({GlobalExceptionHandler.class, CollectionPointControllerTest.TestClockConfig.class})
class CollectionPointControllerTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-19T13:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CollectionPointService collectionPointService;

    @Test
    void createReturns201WithApiResponse() throws Exception {
        when(collectionPointService.create(any(CollectionPoint.class)))
                .thenReturn(samplePoint("cp-1"));

        mockMvc.perform(post("/api/collection-points")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Collection point created"))
                .andExpect(jsonPath("$.data.id").value("cp-1"))
                .andExpect(jsonPath("$.data.name").value("Northside Hub"))
                .andExpect(jsonPath("$.data.acceptedItems[0]").value("Coats"));
    }

    @Test
    void getAllReturns200() throws Exception {
        when(collectionPointService.getAll()).thenReturn(List.of(samplePoint("cp-1")));

        mockMvc.perform(get("/api/collection-points"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value("cp-1"));
    }

    @Test
    void getByIdReturns200And404WhenMissing() throws Exception {
        when(collectionPointService.getById("cp-1")).thenReturn(samplePoint("cp-1"));
        when(collectionPointService.getById("missing"))
                .thenThrow(new ResourceNotFoundException("Collection point not found: missing"));

        mockMvc.perform(get("/api/collection-points/cp-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("cp-1"));

        mockMvc.perform(get("/api/collection-points/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void updateReturns200() throws Exception {
        CollectionPoint updated = samplePoint("cp-1");
        updated.setName("Updated Hub");
        when(collectionPointService.update(eq("cp-1"), any(CollectionPoint.class)))
                .thenReturn(updated);

        mockMvc.perform(put("/api/collection-points/cp-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Collection point updated"))
                .andExpect(jsonPath("$.data.id").value("cp-1"))
                .andExpect(jsonPath("$.data.name").value("Updated Hub"));
    }

    @Test
    void deleteReturns204() throws Exception {
        doNothing().when(collectionPointService).delete("cp-1");

        mockMvc.perform(delete("/api/collection-points/cp-1"))
                .andExpect(status().isNoContent());

        verify(collectionPointService).delete("cp-1");
    }

    @Test
    void createRejectsMissingRequiredFieldsAndOutOfRangeValues() throws Exception {
        String invalidJson = """
                {
                  "name": "   ",
                  "neighborhood": "",
                  "address": null,
                  "status": null,
                  "capacityPercent": 120,
                  "volunteers": -1,
                  "acceptedItems": ["Coats", "   ", null]
                }
                """;

        mockMvc.perform(post("/api/collection-points")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("name")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("neighborhood")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("address")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("status")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("capacityPercent")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("volunteers")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("acceptedItems[1]")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("acceptedItems[2]")));

        verifyNoInteractions(collectionPointService);
    }

    @Test
    void createRejectsInvalidStatusEnum() throws Exception {
        String invalidStatusJson = """
                {
                  "name": "Northside Hub",
                  "neighborhood": "Indiranagar",
                  "address": "12 Main Road",
                  "status": "INVALID_STATUS"
                }
                """;

        mockMvc.perform(post("/api/collection-points")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidStatusJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));

        verifyNoInteractions(collectionPointService);
    }

    @Test
    void createRejectsNegativeCapacityPercent() throws Exception {
        String invalidCapacityJson = """
                {
                  "name": "Northside Hub",
                  "neighborhood": "Indiranagar",
                  "address": "12 Main Road",
                  "status": "OPEN",
                  "capacityPercent": -5
                }
                """;

        mockMvc.perform(post("/api/collection-points")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidCapacityJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("capacityPercent")));
    }

    private CollectionPoint samplePoint(String id) {
        return new CollectionPoint(
                id,
                "Northside Hub",
                "Indiranagar",
                "12 Main Road",
                CollectionPointStatus.OPEN,
                "9 AM - 6 PM",
                65,
                List.of("Coats", "Blankets"),
                "Asha",
                8,
                "Today, 2 PM"
        );
    }

    private String validJson() {
        return """
                {
                  "name": "Northside Hub",
                  "neighborhood": "Indiranagar",
                  "address": "12 Main Road",
                  "status": "OPEN",
                  "hours": "9 AM - 6 PM",
                  "capacityPercent": 65,
                  "acceptedItems": ["Coats", "Blankets"],
                  "lead": "Asha",
                  "volunteers": 8,
                  "lastIntake": "Today, 2 PM"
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
