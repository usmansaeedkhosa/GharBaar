package com.gharbaar.application.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  SearchCriteria                (DCD class)
 * The filters the customer picked in SearchView (UC-09).
 * Created by SearchView (SD UC-09 step 3 "create"). Not saved -> no table.
 * A null field means "any".
 * [GRASP: Information Expert] knows if all filters are blank: isEmpty()
 *     (SD UC-09 step 6, alternative flow 3a).
 * =====================================================================
 */
public class SearchCriteria {

    // ---- attributes exactly as in the DCD ----
    private final String propertyType;
    private final String cdaSector;
    private final double minRent;          // 0 = no minimum
    private final double maxRent;          // 0 = no maximum
    private final Boolean furnishing;      // null = any
    private final String occupancyType;
    private final List<String> facilities;

    public SearchCriteria(String propertyType, String cdaSector, double minRent, double maxRent,
                          Boolean furnishing, String occupancyType, List<String> facilities) {
        this.propertyType = propertyType;
        this.cdaSector = cdaSector;
        this.minRent = Math.max(0, minRent);
        this.maxRent = Math.max(0, maxRent);
        this.furnishing = furnishing;
        this.occupancyType = occupancyType;
        this.facilities = facilities == null ? List.of() : new ArrayList<>(facilities);
    }

    /** No filters at all. */
    public static SearchCriteria none() { return new SearchCriteria(null, null, 0, 0, null, null, null); }

    // + isEmpty(): boolean
    public boolean isEmpty() {
        return propertyType == null && cdaSector == null && minRent <= 0 && maxRent <= 0
                && furnishing == null && occupancyType == null && facilities.isEmpty();
    }

    public String getPropertyType() { return propertyType; }
    public String getCdaSector() { return cdaSector; }
    public double getMinRent() { return minRent; }
    public double getMaxRent() { return maxRent; }
    public Boolean getFurnishing() { return furnishing; }
    public String getOccupancyType() { return occupancyType; }
    public List<String> getFacilities() { return List.copyOf(facilities); }
}
