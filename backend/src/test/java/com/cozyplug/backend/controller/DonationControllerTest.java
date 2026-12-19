
package com.cozyplug.backend.controller;
import java.time.Clock;

import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.DonationCategory;
import com.cozyplug.backend.entity.DonationStatus;
import com.cozyplug.backend.service.DonationService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DonationController.class)
class DonationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DonationService donationService;

    @MockitoBean
    private Clock clock;

    private Donation sampleDonation() {
        return new Donation(
                "don-1",
                "donor-1",
                "Winter Blankets",
                "Warm blankets",
                DonationCategory.WINTER_ESSENTIALS,
                5,
                "Hyderabad",
                DonationStatus.AVAILABLE,
                Instant.parse("2026-12-19T05:00:00Z"),
                Instant.parse("2026-12-19T05:00:00Z")
        );
    }

    @Test
    void createDonationReturns201() throws Exception {
        Donation donation = sampleDonation();

        when(donationService.createDonation(any(Donation.class)))
                .thenReturn(donation);

        String json = """
                {
                    "donorId": "donor-1",
                    "title": "Winter Blankets",
                    "description": "Warm blankets",
                    "category": "WINTER_ESSENTIALS",
                    "quantity": 5,
                    "location": "Hyderabad"
                }
                """;

        mockMvc.perform(post("/api/donations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("don-1"))
                .andExpect(jsonPath("$.data.title").value("Winter Blankets"));
    }

    @Test
    void getAllDonationsReturns200() throws Exception {
        when(donationService.getAllDonations())
                .thenReturn(List.of(sampleDonation()));

        mockMvc.perform(get("/api/donations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value("don-1"));
    }

    @Test
    void getDonationByIdReturns200() throws Exception {
        when(donationService.getDonationById("don-1"))
                .thenReturn(sampleDonation());

        mockMvc.perform(get("/api/donations/don-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("don-1"));
    }


    @Test
    void updateDonationReturns200() throws Exception {
        Donation updatedDonation = sampleDonation();
        updatedDonation.setTitle("Updated Winter Blankets");
        updatedDonation.setQuantity(10);

        when(donationService.updateDonation(eq("don-1"), any(Donation.class)))
                .thenReturn(updatedDonation);

        String json = """
                {
                    "donorId": "donor-1",
                    "title": "Updated Winter Blankets",
                    "description": "Warm blankets",
                    "category": "WINTER_ESSENTIALS",
                    "quantity": 10,
                    "location": "Hyderabad",
                    "status": "AVAILABLE"
                }
                """;

        mockMvc.perform(put("/api/donations/don-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Donation updated"))
                .andExpect(jsonPath("$.data.id").value("don-1"))
                .andExpect(jsonPath("$.data.title").value("Updated Winter Blankets"))
                .andExpect(jsonPath("$.data.quantity").value(10));
    }

    @Test
    void deleteDonationReturns204() throws Exception {
        doNothing().when(donationService).deleteDonation("don-1");

        mockMvc.perform(delete("/api/donations/don-1"))
                .andExpect(status().isNoContent());

        verify(donationService).deleteDonation("don-1");
    }
}
