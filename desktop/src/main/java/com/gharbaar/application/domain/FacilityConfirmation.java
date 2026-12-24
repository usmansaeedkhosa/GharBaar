package com.gharbaar.application.domain;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  FacilityConfirmation          (DCD class)
 * One line of a FacilityReview: "Generator - NOT provided".
 * [UML: Composition]  part of FacilityReview (created only by
 *     FacilityReview.addConfirmation()).
 * [UML: Association]  "confirms" exactly 1 Facility.
 * =====================================================================
 */
public class FacilityConfirmation {

    // ---- attribute from the DCD ----
    private final boolean confirmed;
    private final Facility facility;

    // + FacilityConfirmation(f, confirmed)
    public FacilityConfirmation(Facility f, boolean confirmed) {
        this.facility = f;
        this.confirmed = confirmed;
    }

    // + getFacility(): Facility / + isConfirmed(): boolean
    public Facility getFacility() { return facility; }
    public boolean isConfirmed() { return confirmed; }
}
