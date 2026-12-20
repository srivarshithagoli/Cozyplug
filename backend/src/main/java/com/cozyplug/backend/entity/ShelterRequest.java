package com.cozyplug.backend.entity;

import java.util.Objects;

/**
 * Domain model representing a shelter request stored in DynamoDB.
 */
public class ShelterRequest {

    private String id;
    private String reference;
    private String shelter;
    private String contactName;
    private String contactRole;
    private String need;
    private InventoryCategory category;
    private Integer quantity;
    private RequestStatus status;
    private Double distanceKm;
    private String requestedAt;
    private String neededBy;
    private String notes;

    public ShelterRequest() {
    }

    public ShelterRequest(
            String id,
            String reference,
            String shelter,
            String contactName,
            String contactRole,
            String need,
            InventoryCategory category,
            Integer quantity,
            RequestStatus status,
            Double distanceKm,
            String requestedAt,
            String neededBy,
            String notes
    ) {
        this.id = id;
        this.reference = reference;
        this.shelter = shelter;
        this.contactName = contactName;
        this.contactRole = contactRole;
        this.need = need;
        this.category = category;
        this.quantity = quantity;
        this.status = status;
        this.distanceKm = distanceKm;
        this.requestedAt = requestedAt;
        this.neededBy = neededBy;
        this.notes = notes;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getShelter() {
        return shelter;
    }

    public void setShelter(String shelter) {
        this.shelter = shelter;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getContactRole() {
        return contactRole;
    }

    public void setContactRole(String contactRole) {
        this.contactRole = contactRole;
    }

    public String getNeed() {
        return need;
    }

    public void setNeed(String need) {
        this.need = need;
    }

    public InventoryCategory getCategory() {
        return category;
    }

    public void setCategory(InventoryCategory category) {
        this.category = category;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public Double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(Double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public String getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(String requestedAt) {
        this.requestedAt = requestedAt;
    }

    public String getNeededBy() {
        return neededBy;
    }

    public void setNeededBy(String neededBy) {
        this.neededBy = neededBy;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ShelterRequest that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(reference, that.reference)
                && Objects.equals(shelter, that.shelter)
                && Objects.equals(contactName, that.contactName)
                && Objects.equals(contactRole, that.contactRole)
                && Objects.equals(need, that.need)
                && category == that.category
                && Objects.equals(quantity, that.quantity)
                && status == that.status
                && Objects.equals(distanceKm, that.distanceKm)
                && Objects.equals(requestedAt, that.requestedAt)
                && Objects.equals(neededBy, that.neededBy)
                && Objects.equals(notes, that.notes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                id,
                reference,
                shelter,
                contactName,
                contactRole,
                need,
                category,
                quantity,
                status,
                distanceKm,
                requestedAt,
                neededBy,
                notes
        );
    }

    @Override
    public String toString() {
        return "ShelterRequest{"
                + "id='" + id + '\''
                + ", reference='" + reference + '\''
                + ", shelter='" + shelter + '\''
                + ", contactName='" + contactName + '\''
                + ", contactRole='" + contactRole + '\''
                + ", need='" + need + '\''
                + ", category=" + category
                + ", quantity=" + quantity
                + ", status=" + status
                + ", distanceKm=" + distanceKm
                + ", requestedAt='" + requestedAt + '\''
                + ", neededBy='" + neededBy + '\''
                + ", notes='" + notes + '\''
                + '}';
    }
}
