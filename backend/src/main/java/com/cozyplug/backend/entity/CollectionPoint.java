package com.cozyplug.backend.entity;

import java.util.List;

public class CollectionPoint {

    private String id;
    private String name;
    private String neighborhood;
    private String address;
    private CollectionPointStatus status;
    private String hours;
    private Integer capacityPercent;
    private List<String> acceptedItems;
    private String lead;
    private Integer volunteers;
    private String lastIntake;

    public CollectionPoint() {
    }

    public CollectionPoint(
            String id,
            String name,
            String neighborhood,
            String address,
            CollectionPointStatus status,
            String hours,
            Integer capacityPercent,
            List<String> acceptedItems,
            String lead,
            Integer volunteers,
            String lastIntake
    ) {
        this.id = id;
        this.name = name;
        this.neighborhood = neighborhood;
        this.address = address;
        this.status = status;
        this.hours = hours;
        this.capacityPercent = capacityPercent;
        this.acceptedItems = acceptedItems;
        this.lead = lead;
        this.volunteers = volunteers;
        this.lastIntake = lastIntake;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getNeighborhood() { return neighborhood; }
    public String getAddress() { return address; }
    public CollectionPointStatus getStatus() { return status; }
    public String getHours() { return hours; }
    public Integer getCapacityPercent() { return capacityPercent; }
    public List<String> getAcceptedItems() { return acceptedItems; }
    public String getLead() { return lead; }
    public Integer getVolunteers() { return volunteers; }
    public String getLastIntake() { return lastIntake; }

    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setNeighborhood(String neighborhood) { this.neighborhood = neighborhood; }
    public void setAddress(String address) { this.address = address; }
    public void setStatus(CollectionPointStatus status) { this.status = status; }
    public void setHours(String hours) { this.hours = hours; }
    public void setCapacityPercent(Integer capacityPercent) { this.capacityPercent = capacityPercent; }
    public void setAcceptedItems(List<String> acceptedItems) { this.acceptedItems = acceptedItems; }
    public void setLead(String lead) { this.lead = lead; }
    public void setVolunteers(Integer volunteers) { this.volunteers = volunteers; }
    public void setLastIntake(String lastIntake) { this.lastIntake = lastIntake; }
}