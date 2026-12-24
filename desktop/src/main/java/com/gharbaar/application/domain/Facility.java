package com.gharbaar.application.domain;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  Facility                      (DCD class)
 * An amenity advertised by a listing (Wi-Fi, TV, Generator ...).
 * [UML: Composition]  the "part" of PropertyListing: it is only created by
 *     PropertyListing.addFacility() and dies with its listing.
 * "active = false" means the agent removed it in an edit; old reviews
 * still point to it, so the row is kept.
 * =====================================================================
 */
public class Facility {

    // ---- attributes from the DCD ----
    private int facilityID;
    private final String name;
    private boolean active = true;

    // package-private: only PropertyListing (same package) creates new facilities
    Facility(String name) { this(0, name, true); }

    public Facility(int facilityID, String name, boolean active) {
        this.facilityID = facilityID;
        this.name = name;
        this.active = active;
    }

    // + getName(): String
    public String getName() { return name; }

    public int getFacilityID() { return facilityID; }
    public boolean isActive() { return active; }
    void setActive(boolean active) { this.active = active; }
    public void assignId(int id) { if (facilityID == 0) facilityID = id; }

    @Override public String toString() { return name; }
}
