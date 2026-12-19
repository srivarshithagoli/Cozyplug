package com.cozyplug.backend.controller;

import com.cozyplug.backend.dto.ApiResponse;
import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.service.DonationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/**
 * REST endpoints for managing donations.
 */
@RestController
@RequestMapping("/api/donations")
public class DonationController {

    private final DonationService donationService;

    public DonationController(DonationService donationService) {
        this.donationService = donationService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Donation>> createDonation(@RequestBody Donation donation) {
        Donation created = donationService.createDonation(donation);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Donation created", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Donation>>> getAllDonations() {
        List<Donation> donations = donationService.getAllDonations();
        return ResponseEntity.ok(ApiResponse.success(donations));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Donation>> getDonationById(@PathVariable String id) {
        Donation donation = donationService.getDonationById(id);
        return ResponseEntity.ok(ApiResponse.success(donation));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Donation>> updateDonation(
            @PathVariable String id,
            @RequestBody Donation donation) {

        Donation updated = donationService.updateDonation(id, donation);

        return ResponseEntity.ok(
                ApiResponse.success("Donation updated", updated)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDonation(@PathVariable String id) {
        donationService.deleteDonation(id);
        return ResponseEntity.noContent().build();
    }
}
