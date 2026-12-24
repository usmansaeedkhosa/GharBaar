package com.gharbaar.application.domain;

/**
 * [LAYER: APPLICATION - DOMAIN]  VisitStatus  «enumeration»   (DCD)
 * State of a VisitRequest (UC-12 creates PENDING).
 * Stored in MySQL as an ENUM column with the same values.
 */
public enum VisitStatus {
    PENDING, ACCEPTED, DECLINED;

    /** Text shown in the UI, e.g. PENDING_VERIFICATION -> "Pending verification". */
    public String label() {
        String s = name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
