package com.gharbaar.application.controller;

import com.gharbaar.application.BusinessException;
import com.gharbaar.application.domain.FacilityReview;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.SearchCriteria;
import com.gharbaar.application.service.RelevanceSort;
import com.gharbaar.application.service.SortStrategy;
import com.gharbaar.persistence.ListingRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - CONTROLLER]  PropertySearchController  (DCD «controller»)
 * Use cases:  UC-09 Search Properties, UC-10 View Property Details,
 *             UC-11 View Tenant History
 *
 * [GRASP: Controller]
 * [GoF: Strategy - context]  holds a SortStrategy; sortByRelevance() lets
 *     the current strategy order the results (default RelevanceSort).
 * [GRASP: Information Expert]  the controller does NOT check filters
 *     itself; it asks every listing l.matches(c) (SD UC-09 step 7).
 * =====================================================================
 */
public class PropertySearchController {

    // ---- attributes from the DCD ----
    private final ListingRepository listingRepo;    // - listingRepo: ListingRepository
    private SortStrategy sortStrategy = new RelevanceSort();     // [GoF: Strategy]

    public PropertySearchController(ListingRepository listingRepo) {
        this.listingRepo = listingRepo;
    }

    /** [GoF: Strategy] change the algorithm at run time ("Sort by" box). */
    public void setSortStrategy(SortStrategy strategy) {
        this.sortStrategy = strategy == null ? new RelevanceSort() : strategy;
    }

    // ---------------------------------------------------------------
    // [UC-09]  + search(c: SearchCriteria): List<PropertyListing>
    // ---------------------------------------------------------------
    public List<PropertyListing> search(SearchCriteria c) {
        if (c.getMinRent() > 0 && c.getMaxRent() > 0 && c.getMinRent() > c.getMaxRent())
            throw new BusinessException("Minimum rent cannot be more than maximum rent.");
        List<PropertyListing> verifiedListings = listingRepo.findVerified();             // SD step 5 (SQLException -> alt 4b)
        if (c.isEmpty()) return sortByRelevance(verifiedListings, c);                    // SD step 6, alt 3a

        List<PropertyListing> results = new ArrayList<>();
        for (PropertyListing l : verifiedListings) {                                     // SD loop
            if (l.matches(c)) results.add(l);                                            // SD step 7 [Expert]
        }
        return sortByRelevance(results, c);                                              // SD step 8
    }

    // - sortByRelevance(results, c): List<PropertyListing>
    private List<PropertyListing> sortByRelevance(List<PropertyListing> results, SearchCriteria c) {
        return sortStrategy.sort(results, c);                                            // [GoF: Strategy] delegate
    }

    // ---------------------------------------------------------------
    // [UC-10]  + getPropertyDetails(listingId): PropertyListing
    // ---------------------------------------------------------------
    public PropertyListing getPropertyDetails(int listingId) {
        PropertyListing l = listingRepo.findById(listingId);                             // SD step 3
        if (l == null || !l.isVerified())                                                // SD step 4, alt 1a
            throw new BusinessException("This listing is no longer available");
        return l;                                                                        // facilities: SD step 5
    }

    // ---------------------------------------------------------------
    // [UC-11]  + getTenantHistory(listingId): List<FacilityReview>
    // ---------------------------------------------------------------
    public List<FacilityReview> getTenantHistory(int listingId) {
        PropertyListing l = listingRepo.findById(listingId);                             // SD step 3
        if (l == null) throw new BusinessException("This listing is no longer available");
        return l.getTenantHistory();                                                     // SD step 4 [Expert]; empty -> alt 2a
    }
}
