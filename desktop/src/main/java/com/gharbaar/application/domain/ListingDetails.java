package com.gharbaar.application.domain;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  ListingDetails                (DCD class)
 * Carries what the Agent typed in the listing form (UC-03, UC-04).
 * Created by the view (SD UC-03 step 3 / UC-04 step 10 "create"), then
 * passed to ListingController. It is NOT saved, so it has no table.
 * [GRASP: Information Expert]  it holds the data, so it validates itself:
 *     validate(): List<String>      SD UC-03 step 5, UC-04 step 12
 * =====================================================================
 */
public class ListingDetails {

    // ---- allowed values (used by the form, the filters and validation) ----
    public static final List<String> PROPERTY_TYPES = List.of("Portion", "Flat", "Apartment", "Hostel Room");
    public static final List<String> OCCUPANCY_TYPES = List.of("Family", "Individual", "Shared");
    public static final List<String> CDA_SECTORS = List.of(
            "B-17", "D-12", "E-7", "E-11", "F-6", "F-7", "F-8", "F-10", "F-11", "G-6", "G-7", "G-8",
            "G-9", "G-10", "G-11", "G-13", "G-14", "G-15", "H-13", "I-8", "I-9", "I-10");
    public static final List<String> COMMON_FACILITIES = List.of(
            "Wi-Fi", "TV", "Furniture", "Elevator", "Air Conditioning", "Generator",
            "Parking", "Gas", "Security", "Gym", "Meals", "Laundry");

    // ---- attributes from the DCD ----
    private final String title;
    private final String address;
    private final String propertyType;
    private final String cdaSector;
    private final double rent;
    private final String description;
    private final boolean furnishing;
    private final String occupancyType;
    private final List<File> photos;
    private final List<String> facilityNames;
    private final PropertyStatus propertyStatus;

    public ListingDetails(String title, String address, String propertyType, String cdaSector, double rent,
                          String description, boolean furnishing, String occupancyType,
                          List<File> photos, List<String> facilityNames, PropertyStatus propertyStatus) {
        this.title = trim(title);
        this.address = trim(address);
        this.propertyType = propertyType;
        this.cdaSector = cdaSector;
        this.rent = rent;
        this.description = trim(description);
        this.furnishing = furnishing;
        this.occupancyType = occupancyType;
        this.photos = photos == null ? List.of() : List.copyOf(photos);
        LinkedHashSet<String> unique = new LinkedHashSet<>();          // no blanks, no duplicates
        if (facilityNames != null) for (String s : facilityNames) if (s != null && !s.isBlank()) unique.add(s.trim());
        this.facilityNames = new ArrayList<>(unique);
        this.propertyStatus = propertyStatus == null ? PropertyStatus.AVAILABLE : propertyStatus;
    }

    // ---------------------------------------------------------------
    // + validate(): List<String>     [VALIDATION]  (alternative flow 4a)
    // ---------------------------------------------------------------
    public List<String> validate() {
        List<String> e = new ArrayList<>();
        if (title.length() < 5 || title.length() > 100) e.add("Title must be 5-100 characters.");
        if (address.length() < 5 || address.length() > 200) e.add("Address must be 5-200 characters.");
        if (propertyType == null || !PROPERTY_TYPES.contains(propertyType)) e.add("Select a property type.");
        if (cdaSector == null || !CDA_SECTORS.contains(cdaSector)) e.add("Select a CDA sector.");
        if (rent <= 0 || rent > 10_000_000) e.add("Rent must be between 1 and 10,000,000 PKR.");
        if (description.length() < 20) e.add("Description must be at least 20 characters.");
        if (occupancyType == null || !OCCUPANCY_TYPES.contains(occupancyType)) e.add("Select an occupancy type.");
        if (facilityNames.isEmpty()) e.add("Tick at least one facility.");
        for (String f : facilityNames) if (f.length() > 50) e.add("Facility names must be under 50 characters.");
        return e;
    }

    private static String trim(String s) { return s == null ? "" : s.trim(); }

    // + getFacilityNames(): List<String>
    public List<String> getFacilityNames() { return List.copyOf(facilityNames); }

    // ---- getters ----
    public String getTitle() { return title; }
    public String getAddress() { return address; }
    public String getPropertyType() { return propertyType; }
    public String getCdaSector() { return cdaSector; }
    public double getRent() { return rent; }
    public String getDescription() { return description; }
    public boolean isFurnishing() { return furnishing; }
    public String getOccupancyType() { return occupancyType; }
    public List<File> getPhotos() { return photos; }
    public PropertyStatus getPropertyStatus() { return propertyStatus; }
}
