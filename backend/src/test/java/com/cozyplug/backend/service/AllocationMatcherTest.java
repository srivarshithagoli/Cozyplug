package com.cozyplug.backend.service;

import com.cozyplug.backend.dto.AllocationMatchDto;
import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.DonationCategory;
import com.cozyplug.backend.entity.DonationStatus;
import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AllocationMatcherTest {

    private final AllocationMatcher matcher = new AllocationMatcher();

    @Test
    void ranksDirectUrgentNearbyMatchAbovePartialDistantMatch() {
        Donation coats = donation("d-1", "Winter Coats", DonationCategory.WINTER_ESSENTIALS, 20, DonationStatus.AVAILABLE);
        ShelterRequest urgent = request("r-1", InventoryCategory.COATS, 15, RequestStatus.CRITICAL, 1.5);
        ShelterRequest distant = request("r-2", InventoryCategory.COATS, 40, RequestStatus.OPEN, 12.0);

        List<AllocationMatchDto> matches = matcher.generateMatches(
                List.of(coats),
                List.of(distant, urgent),
                Map.of("r-1", 15, "r-2", 40),
                Set.of()
        );

        assertThat(matches).hasSize(2);
        assertThat(matches.get(0).shelterRequestId()).isEqualTo("r-1");
        assertThat(matches.get(0).suggestedQuantity()).isEqualTo(15);
        assertThat(matches.get(0).score()).isGreaterThan(matches.get(1).score());
    }

    @Test
    void normalizesScoreWhenDistanceIsMissing() {
        Donation coats = donation("d-1", "Warm Parkas", DonationCategory.WINTER_ESSENTIALS, 20, DonationStatus.AVAILABLE);
        ShelterRequest noDistance = request("r-1", InventoryCategory.COATS, 20, RequestStatus.CRITICAL, null);

        int score = matcher.score(coats, noDistance, 20);

        assertThat(score).isEqualTo(100);
    }

    @Test
    void excludesIncompatibleCategoriesAndExistingPairs() {
        Donation food = donation("d-1", "Rice Bags", DonationCategory.FOOD, 10, DonationStatus.AVAILABLE);
        Donation coats = donation("d-2", "Coats", DonationCategory.CLOTHING, 10, DonationStatus.AVAILABLE);
        ShelterRequest coatsReq = request("r-1", InventoryCategory.COATS, 10, RequestStatus.HIGH, 2.0);

        List<AllocationMatchDto> matches = matcher.generateMatches(
                List.of(food, coats),
                List.of(coatsReq),
                Map.of("r-1", 10),
                Set.of(AllocationMatcher.pairKey("d-2", "r-1"))
        );

        assertThat(matches).isEmpty();
    }

    private Donation donation(String id, String title, DonationCategory category, int qty, DonationStatus status) {
        return new Donation(id, "donor-1", title, null, category, qty, "Hyderabad", status, Instant.now(), Instant.now());
    }

    private ShelterRequest request(String id, InventoryCategory category, int qty, RequestStatus status, Double distanceKm) {
        return new ShelterRequest(id, "REF-" + id, "Shelter " + id, "Lead", "Role", "Need", category, qty, status, distanceKm, "2026-12-20T00:00:00", null, null);
    }
}
