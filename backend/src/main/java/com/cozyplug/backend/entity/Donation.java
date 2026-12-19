package com.cozyplug.backend.entity;

import java.time.Instant;
import java.util.Objects;

/**
 * Domain model representing a donation stored in DynamoDB.
 */
public class Donation {

    private String id;
    private String donorId;
    private String title;
    private String description;
    private DonationCategory category;
    private Integer quantity;
    private String location;
    private DonationStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    public Donation() {
    }

    public Donation(
            String id,
            String donorId,
            String title,
            String description,
            DonationCategory category,
            Integer quantity,
            String location,
            DonationStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.donorId = donorId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.quantity = quantity;
        this.location = location;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDonorId() {
        return donorId;
    }

    public void setDonorId(String donorId) {
        this.donorId = donorId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public DonationCategory getCategory() {
        return category;
    }

    public void setCategory(DonationCategory category) {
        this.category = category;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public DonationStatus getStatus() {
        return status;
    }

    public void setStatus(DonationStatus status) {
        this.status = status;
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
        if (!(o instanceof Donation donation)) {
            return false;
        }
        return Objects.equals(id, donation.id)
                && Objects.equals(donorId, donation.donorId)
                && Objects.equals(title, donation.title)
                && Objects.equals(description, donation.description)
                && category == donation.category
                && Objects.equals(quantity, donation.quantity)
                && Objects.equals(location, donation.location)
                && status == donation.status
                && Objects.equals(createdAt, donation.createdAt)
                && Objects.equals(updatedAt, donation.updatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, donorId, title, description, category, quantity, location, status, createdAt, updatedAt);
    }

    @Override
    public String toString() {
        return "Donation{"
                + "id='" + id + '\''
                + ", donorId='" + donorId + '\''
                + ", title='" + title + '\''
                + ", description='" + description + '\''
                + ", category=" + category
                + ", quantity=" + quantity
                + ", location='" + location + '\''
                + ", status=" + status
                + ", createdAt=" + createdAt
                + ", updatedAt=" + updatedAt
                + '}';
    }
}
