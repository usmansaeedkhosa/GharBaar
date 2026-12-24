package com.gharbaar.application.domain;

/**
 * [LAYER: APPLICATION - DOMAIN]  VerificationStatus  «enumeration»   (DCD)
 * Verification state of a Tenant (UC-07).
 * Stored in MySQL as an ENUM column with the same values.
 */
public enum VerificationStatus {
    PENDING, VERIFIED, REJECTED;

    /** Text shown in the UI, e.g. PENDING_VERIFICATION -> "Pending verification". */
    public String label() {
        String s = name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
