package com.cozyplug.backend.entity;

import java.time.Instant;
import java.util.Objects;

/**
 * Domain model representing a persisted assignment of a donation to a shelter request.
 */
public class Allocation {

    private String id;
    private String donationId;
    private String shelterRequestId;
    private Integer quantity;
    private Integer matchScore;
    private AllocationStatus status;
    private String donationTitle;
    private String donationCategory;
    private String donationLocation;
    private String shelterName;
    private String shelterReference;
    private String requestNeed;
    private Instant createdAt;
    private Instant updatedAt;

    public Allocation() {
    }

    public Allocation(
            String id,
            String donationId,
            String shelterRequestId,
            Integer quantity,
            Integer matchScore,
            AllocationStatus status,
            String donationTitle,
            String donationCategory,
            String donationLocation,
            String shelterName,
            String shelterReference,
            String requestNeed,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.donationId = donationId;
        this.shelterRequestId = shelterRequestId;
        this.quantity = quantity;
        this.matchScore = matchScore;
        this.status = status;
        this.donationTitle = donationTitle;
        this.donationCategory = donationCategory;
        this.donationLocation = donationLocation;
        this.shelterName = shelterName;
        this.shelterReference = shelterReference;
        this.requestNeed = requestNeed;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDonationId() {
        return donationId;
    }

    public void setDonationId(String donationId) {
        this.donationId = donationId;
    }

    public String getShelterRequestId() {
        return shelterRequestId;
    }

    public void setShelterRequestId(String shelterRequestId) {
        this.shelterRequestId = shelterRequestId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Integer getMatchScore() {
        return matchScore;
    }

    public void setMatchScore(Integer matchScore) {
        this.matchScore = matchScore;
    }

    public AllocationStatus getStatus() {
        return status;
    }

    public void setStatus(AllocationStatus status) {
        this.status = status;
    }

    public String getDonationTitle() {
        return donationTitle;
    }

    public void setDonationTitle(String donationTitle) {
        this.donationTitle = donationTitle;
    }

    public String getDonationCategory() {
        return donationCategory;
    }

    public void setDonationCategory(String donationCategory) {
        this.donationCategory = donationCategory;
    }

    public String getDonationLocation() {
        return donationLocation;
    }

    public void setDonationLocation(String donationLocation) {
        this.donationLocation = donationLocation;
    }

    public String getShelterName() {
        return shelterName;
    }

    public void setShelterName(String shelterName) {
        this.shelterName = shelterName;
    }

    public String getShelterReference() {
        return shelterReference;
    }

    public void setShelterReference(String shelterReference) {
        this.shelterReference = shelterReference;
    }

    public String getRequestNeed() {
        return requestNeed;
    }

    public void setRequestNeed(String requestNeed) {
        this.requestNeed = requestNeed;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Allocation that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(donationId, that.donationId)
                && Objects.equals(shelterRequestId, that.shelterRequestId)
                && Objects.equals(quantity, that.quantity)
                && Objects.equals(matchScore, that.matchScore)
                && status == that.status
                && Objects.equals(donationTitle, that.donationTitle)
                && Objects.equals(donationCategory, that.donationCategory)
                && Objects.equals(donationLocation, that.donationLocation)
                && Objects.equals(shelterName, that.shelterName)
                && Objects.equals(shelterReference, that.shelterReference)
                && Objects.equals(requestNeed, that.requestNeed)
                && Objects.equals(createdAt, that.createdAt)
                && Objects.equals(updatedAt, that.updatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                id,
                donationId,
                shelterRequestId,
                quantity,
                matchScore,
                status,
                donationTitle,
                donationCategory,
                donationLocation,
                shelterName,
                shelterReference,
                requestNeed,
                createdAt,
                updatedAt
        );
    }
}
