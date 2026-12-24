package com.gharbaar.application.domain;

/**
 * [LAYER: APPLICATION - DOMAIN]  ReportStatus  «enumeration»   (DCD)
 * State of a Report (UC-05 creates OPEN, UC-08 sets RESOLVED).
 * Stored in MySQL as an ENUM column with the same values.
 */
public enum ReportStatus {
    OPEN, RESOLVED;

    /** Text shown in the UI, e.g. PENDING_VERIFICATION -> "Pending verification". */
    public String label() {
        String s = name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
