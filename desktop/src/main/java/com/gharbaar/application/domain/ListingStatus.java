package com.gharbaar.application.domain;

/**
 * [LAYER: APPLICATION - DOMAIN]  ListingStatus  «enumeration»   (DCD)
 * Verification state of a PropertyListing (UC-03 creates PENDING, UC-06 sets VERIFIED / REJECTED).
 * Stored in MySQL as an ENUM column with the same values.
 */
public enum ListingStatus {
    PENDING_VERIFICATION, VERIFIED, REJECTED;

    /** Text shown in the UI, e.g. PENDING_VERIFICATION -> "Pending verification". */
    public String label() {
        String s = name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
