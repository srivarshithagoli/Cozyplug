package com.cozyplug.backend.service;

import com.cozyplug.backend.dto.AllocationMatchDto;
import com.cozyplug.backend.entity.Donation;
import com.cozyplug.backend.entity.DonationCategory;
import com.cozyplug.backend.entity.DonationStatus;
import com.cozyplug.backend.entity.InventoryCategory;
import com.cozyplug.backend.entity.RequestStatus;
import com.cozyplug.backend.entity.ShelterRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Computes compatibility scores and ranked match suggestions between available donations
 * and open shelter requests using category, quantity, urgency, and distance (when present).
 */
@Component
public class AllocationMatcher {

    private static final int MAX_CATEGORY_SCORE = 40;
    private static final int MAX_QUANTITY_SCORE = 25;
    private static final int MAX_URGENCY_SCORE = 20;
    private static final int MAX_DISTANCE_SCORE = 15;

    private static final Map<DonationCategory, Set<InventoryCategory>> CATEGORY_COMPATIBILITY = Map.of(
            DonationCategory.WINTER_ESSENTIALS, Set.of(
                    InventoryCategory.COATS,
                    InventoryCategory.BLANKETS,
                    InventoryCategory.BOOTS,
                    InventoryCategory.SOCKS,
                    InventoryCategory.WINTER_KITS
            ),
            DonationCategory.CLOTHING, Set.of(
                    InventoryCategory.COATS,
                    InventoryCategory.BOOTS,
                    InventoryCategory.SOCKS
            ),
            DonationCategory.HOUSEHOLD_ITEMS, Set.of(
                    InventoryCategory.BLANKETS,
                    InventoryCategory.HYGIENE_KITS
            )
    );

    private static final Map<InventoryCategory, List<String>> CATEGORY_KEYWORDS = Map.of(
            InventoryCategory.COATS, List.of("coat", "parka", "jacket", "overcoat", "snowsuit"),
            InventoryCategory.BLANKETS, List.of("blanket", "quilt", "throw", "fleece"),
            InventoryCategory.BOOTS, List.of("boot", "footwear", "shoe"),
            InventoryCategory.SOCKS, List.of("sock", "thermal", "wool"),
            InventoryCategory.WINTER_KITS, List.of("winter kit", "kit", "bundle"),
            InventoryCategory.HYGIENE_KITS, List.of("hygiene", "soap", "care kit", "toiletries")
    );

    public int score(Donation donation, ShelterRequest request, int remainingNeeded) {
        if (!isEligible(donation, request, remainingNeeded)) {
            return 0;
        }

        int categoryScore = scoreCategory(donation, request.getCategory());
        if (categoryScore == 0) {
            return 0;
        }

        int quantityScore = scoreQuantity(donation.getQuantity(), remainingNeeded);
        int urgencyScore = scoreUrgency(request.getStatus());

        int rawScore = categoryScore + quantityScore + urgencyScore;
        int maxPossible = MAX_CATEGORY_SCORE + MAX_QUANTITY_SCORE + MAX_URGENCY_SCORE;

        if (request.getDistanceKm() != null && request.getDistanceKm() >= 0) {
            rawScore += scoreDistance(request.getDistanceKm());
            maxPossible += MAX_DISTANCE_SCORE;
        }

        return clampScore((int) Math.round((rawScore * 100.0) / maxPossible));
    }

    public List<AllocationMatchDto> generateMatches(
            List<Donation> availableDonations,
            List<ShelterRequest> openRequests,
            Map<String, Integer> remainingByRequestId,
            Set<String> existingPairKeys
    ) {
        List<AllocationMatchDto> matches = new ArrayList<>();

        for (Donation donation : availableDonations) {
            for (ShelterRequest request : openRequests) {
                if (existingPairKeys.contains(pairKey(donation.getId(), request.getId()))) {
                    continue;
                }
                int remaining = remainingByRequestId.getOrDefault(request.getId(), 0);
                int matchScore = score(donation, request, remaining);
                if (matchScore <= 0) {
                    continue;
                }

                int suggestedQty = Math.min(donation.getQuantity(), remaining);
                matches.add(new AllocationMatchDto(
                        donation.getId(),
                        donation.getTitle(),
                        request.getId(),
                        request.getReference(),
                        request.getShelter(),
                        request.getCategory(),
                        request.getStatus(),
                        suggestedQty,
                        matchScore,
                        request.getDistanceKm(),
                        buildReason(donation, request, suggestedQty, remaining)
                ));
            }
        }

        matches.sort(Comparator
                .comparingInt(AllocationMatchDto::score).reversed()
                .thenComparingInt(match -> urgencyRank(match.urgency()))
                .thenComparing(match -> match.distanceKm() != null ? match.distanceKm() : Double.MAX_VALUE)
                .thenComparing(Comparator.comparingInt(AllocationMatchDto::suggestedQuantity).reversed()));

        return matches;
    }

    public static String pairKey(String donationId, String shelterRequestId) {
        return donationId + "::" + shelterRequestId;
    }

    private boolean isEligible(Donation donation, ShelterRequest request, int remainingNeeded) {
        return donation != null
                && request != null
                && donation.getStatus() == DonationStatus.AVAILABLE
                && donation.getQuantity() != null
                && donation.getQuantity() > 0
                && request.getStatus() != null
                && request.getStatus() != RequestStatus.FULFILLED
                && remainingNeeded > 0
                && request.getCategory() != null;
    }

    private int scoreCategory(Donation donation, InventoryCategory targetCategory) {
        boolean keywordHit = matchesKeyword(donation, targetCategory);
        DonationCategory sourceCategory = donation.getCategory();
        if (sourceCategory == null) {
            return keywordHit ? 28 : 0;
        }

        Set<InventoryCategory> compatible = CATEGORY_COMPATIBILITY.getOrDefault(sourceCategory, Set.of());
        if (compatible.contains(targetCategory)) {
            return keywordHit ? MAX_CATEGORY_SCORE : 26;
        }
        if (sourceCategory == DonationCategory.OTHERS) {
            return keywordHit ? 30 : 12;
        }
        return keywordHit ? 24 : 0;
    }

    private boolean matchesKeyword(Donation donation, InventoryCategory targetCategory) {
        String text = ((donation.getTitle() != null ? donation.getTitle() : "")
                + " "
                + (donation.getDescription() != null ? donation.getDescription() : ""))
                .toLowerCase(Locale.ROOT);
        if (text.isBlank()) {
            return false;
        }
        List<String> keywords = CATEGORY_KEYWORDS.getOrDefault(targetCategory, List.of());
        return keywords.stream().anyMatch(text::contains);
    }

    private int scoreQuantity(int available, int needed) {
        if (available >= needed) {
            return MAX_QUANTITY_SCORE;
        }
        return (int) Math.round((MAX_QUANTITY_SCORE * (double) available) / needed);
    }

    private int scoreUrgency(RequestStatus status) {
        return switch (status) {
            case CRITICAL -> MAX_URGENCY_SCORE;
            case HIGH -> 15;
            case OPEN -> 10;
            case IN_TRANSIT -> 4;
            case FULFILLED -> 0;
        };
    }

    private int scoreDistance(double distanceKm) {
        if (distanceKm <= 2.0) {
            return MAX_DISTANCE_SCORE;
        }
        if (distanceKm <= 5.0) {
            return 11;
        }
        if (distanceKm <= 10.0) {
            return 7;
        }
        return 3;
    }

    private int urgencyRank(RequestStatus status) {
        if (status == null) {
            return 5;
        }
        return switch (status) {
            case CRITICAL -> 0;
            case HIGH -> 1;
            case OPEN -> 2;
            case IN_TRANSIT -> 3;
            case FULFILLED -> 4;
        };
    }

    private String buildReason(Donation donation, ShelterRequest request, int suggestedQty, int remaining) {
        String coverage = suggestedQty >= remaining ? "Full quantity match" : "Partial match (" + suggestedQty + " of " + remaining + ")";
        String urgency = request.getStatus().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        if (matchesKeyword(donation, request.getCategory())) {
            return coverage + " · direct item match · " + urgency + " priority";
        }
        return coverage + " · compatible category · " + urgency + " priority";
    }

    private int clampScore(int value) {
        return Math.min(100, Math.max(0, value));
    }
}
