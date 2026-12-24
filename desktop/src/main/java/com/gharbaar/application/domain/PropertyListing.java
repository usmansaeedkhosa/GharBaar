package com.gharbaar.application.domain;

import com.gharbaar.application.BusinessException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  PropertyListing               (DCD class)
 *
 * The central class of GharBaar.
 * [GRASP: Information Expert]  it owns the listing data, so IT decides:
 *     approve()/reject()        SD UC-06 steps 9, 15
 *     update(d)                 SD UC-04 step 13
 *     matches(c)                SD UC-09 step 7
 *     isVerified()/isAvailable()SD UC-10 step 4, UC-12 step 6
 *     getTenantHistory()        SD UC-11 step 4
 * [GRASP: Creator]  PropertyListing "advertises" Facility, so it creates
 *     its Facility objects: addFacility()   SD UC-03 steps 11-12
 * [UML: Composition]  PropertyListing <>---- 1..* Facility (filled diamond
 *     in the DCD). Facilities are created inside this class, stored in a
 *     private list, and deleted with the listing (ON DELETE CASCADE).
 * [UML: Aggregation]  owner : Agent is passed in from outside; the Agent
 *     exists independently of the listing.
 * [UML: Association]  1 PropertyListing <-- is-for -- 0..* TenancyClaim
 * [OOP: Encapsulation] all fields private; status only changes through
 *     approve()/reject()/update().
 * =====================================================================
 */
public class PropertyListing {

    // ---- attributes exactly as in the DCD ----
    private int listingID;
    private String title;
    private String address;
    private String propertyType;
    private String cdaSector;
    private double rent;
    private String description;
    private boolean furnishing;
    private String occupancyType;
    private String photoPath;
    private ListingStatus listingStatus;
    private PropertyStatus propertyStatus;
    private String rejectionReason;

    // ---- associations ----
    private final Agent owner;                                          // [UML: Aggregation]
    private final List<Facility> facilities = new ArrayList<>();        // [UML: Composition]
    private final List<TenancyClaim> tenancyClaims = new ArrayList<>(); // [UML: Association]
    private LocalDateTime createdAt;

    // ---------------------------------------------------------------
    // + PropertyListing(owner, d, photoPath)     SD UC-03 step 10 "create"
    // ---------------------------------------------------------------
    public PropertyListing(Agent owner, ListingDetails d, String photoPath) {
        this.owner = owner;
        copyDetails(d);
        this.photoPath = photoPath;
        this.listingStatus = ListingStatus.PENDING_VERIFICATION;   // {status = PENDING_VERIFICATION}
        this.propertyStatus = PropertyStatus.AVAILABLE;
        this.createdAt = LocalDateTime.now();
        for (String name : d.getFacilityNames()) addFacility(name); // SD UC-03 loop "for each facility name"
    }

    /** Rebuilt from a database row by ListingRepository. */
    public PropertyListing(int id, Agent owner, ListingDetails d, String photoPath, ListingStatus ls,
                           PropertyStatus ps, String rejectionReason, LocalDateTime createdAt) {
        this.listingID = id;
        this.owner = owner;
        copyDetails(d);
        this.photoPath = photoPath;
        this.listingStatus = ls;
        this.propertyStatus = ps;
        this.rejectionReason = rejectionReason;
        this.createdAt = createdAt;
    }

    private void copyDetails(ListingDetails d) {
        this.title = d.getTitle();
        this.address = d.getAddress();
        this.propertyType = d.getPropertyType();
        this.cdaSector = d.getCdaSector();
        this.rent = d.getRent();
        this.description = d.getDescription();
        this.furnishing = d.isFurnishing();
        this.occupancyType = d.getOccupancyType();
    }

    // [GRASP: Creator] + addFacility(name): Facility   (composition: the part is born here)
    public Facility addFacility(String name) {
        Facility f = new Facility(name);
        facilities.add(f);
        return f;
    }

    // + update(d): void     [GRASP: Information Expert]   SD UC-04 step 13
    public void update(ListingDetails d) {
        copyDetails(d);
        this.propertyStatus = d.getPropertyStatus();
        List<String> wanted = d.getFacilityNames();
        for (Facility f : facilities)                                   // removed facilities become inactive
            f.setActive(wanted.stream().anyMatch(w -> w.equalsIgnoreCase(f.getName())));
        for (String name : wanted)                                      // new facilities are created
            if (facilities.stream().noneMatch(f -> f.getName().equalsIgnoreCase(name))) addFacility(name);
        if (listingStatus == ListingStatus.REJECTED) {                  // fixed listing goes back to the Admin
            listingStatus = ListingStatus.PENDING_VERIFICATION;
            rejectionReason = null;
        }
    }

    // + approve(): void     SD UC-06 step 9
    public void approve() {
        if (listingStatus == ListingStatus.VERIFIED) throw new BusinessException("Listing is already verified.");
        this.listingStatus = ListingStatus.VERIFIED;
        this.rejectionReason = null;
    }

    // + reject(reason): void     SD UC-06 step 15
    public void reject(String reason) {
        if (reason == null || reason.isBlank()) throw new BusinessException("Please enter the reason for rejection.");
        this.listingStatus = ListingStatus.REJECTED;
        this.rejectionReason = reason.trim();
    }

    // + isVerified(): boolean / + isAvailable(): boolean
    public boolean isVerified() { return listingStatus == ListingStatus.VERIFIED; }
    public boolean isAvailable() { return isVerified() && propertyStatus == PropertyStatus.AVAILABLE; }

    // ---------------------------------------------------------------
    // + matches(c): boolean     [GRASP: Information Expert]   SD UC-09 step 7
    // ---------------------------------------------------------------
    public boolean matches(SearchCriteria c) {
        if (!isVerified()) return false;
        if (c == null || c.isEmpty()) return true;
        if (c.getPropertyType() != null && !c.getPropertyType().equals(propertyType)) return false;
        if (c.getCdaSector() != null && !c.getCdaSector().equals(cdaSector)) return false;
        if (c.getMinRent() > 0 && rent < c.getMinRent()) return false;
        if (c.getMaxRent() > 0 && rent > c.getMaxRent()) return false;
        if (c.getFurnishing() != null && c.getFurnishing() != furnishing) return false;
        if (c.getOccupancyType() != null && !c.getOccupancyType().equals(occupancyType)) return false;
        for (String wanted : c.getFacilities())
            if (getAdvertisedFacilities().stream().noneMatch(f -> f.getName().equalsIgnoreCase(wanted))) return false;
        return true;
    }

    // + getAdvertisedFacilities(): List<Facility>     SD UC-10 step 5, UC-14 step 7
    public List<Facility> getAdvertisedFacilities() {
        return facilities.stream().filter(Facility::isActive).toList();
    }

    // ---------------------------------------------------------------
    // + getTenantHistory(): List<FacilityReview>      SD UC-11 step 4
    //   loop: for each c in tenancyClaims -> if verified AND has review
    // ---------------------------------------------------------------
    public List<FacilityReview> getTenantHistory() {
        List<FacilityReview> reviews = new ArrayList<>();
        for (TenancyClaim c : tenancyClaims) {
            if (c.isVerified() && c.hasReview()) reviews.add(c.getReview());   // steps 5-7
        }
        return reviews;
    }

    // + getOwner(): Agent
    public Agent getOwner() { return owner; }

    // ---- used only by ListingRepository while loading ----
    public void attachFacility(Facility f) { facilities.add(f); }
    public void attachTenancyClaims(List<TenancyClaim> claims) { tenancyClaims.clear(); tenancyClaims.addAll(claims); }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public void assignId(int id) {
        if (listingID != 0) throw new IllegalStateException("ID already assigned");
        listingID = id;
    }

    // ---- getters ----
    public int getListingID() { return listingID; }
    public String getTitle() { return title; }
    public String getAddress() { return address; }
    public String getPropertyType() { return propertyType; }
    public String getCdaSector() { return cdaSector; }
    public double getRent() { return rent; }
    public String getDescription() { return description; }
    public boolean isFurnishing() { return furnishing; }
    public String getOccupancyType() { return occupancyType; }
    public String getPhotoPath() { return photoPath; }
    public ListingStatus getListingStatus() { return listingStatus; }
    public PropertyStatus getPropertyStatus() { return propertyStatus; }
    public String getRejectionReason() { return rejectionReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<Facility> getAllFacilities() { return List.copyOf(facilities); }
    public List<String> getFacilityNames() { return getAdvertisedFacilities().stream().map(Facility::getName).toList(); }

    /** photoPath may hold several photos separated by ';' */
    public List<String> getPhotos() {
        if (photoPath == null || photoPath.isBlank()) return List.of();
        return List.of(photoPath.split(";"));
    }

    @Override public String toString() { return title; }
}
