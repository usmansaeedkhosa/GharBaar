package com.gharbaar.application.domain;

/**
 * [LAYER: APPLICATION - DOMAIN]  PropertyStatus  «enumeration»   (DCD)
 * Lifecycle state of the property itself (set by the Agent in UC-04).
 * Stored in MySQL as an ENUM column with the same values.
 */
public enum PropertyStatus {
    AVAILABLE, OCCUPIED, UNDER_MAINTENANCE;

    /** Text shown in the UI, e.g. PENDING_VERIFICATION -> "Pending verification". */
    public String label() {
        String s = name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
