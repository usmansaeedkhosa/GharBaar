package com.gharbaar.application.service;

import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.SearchCriteria;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - SERVICE]  SortStrategy  «interface»
 *
 * [GoF: Strategy]  a family of sorting algorithms for search results
 *     (UC-09 step 8 "sortByRelevance"):
 *        RelevanceSort       - default, used by sortByRelevance()
 *        RentLowToHighSort   - cheapest first
 *        RentHighToLowSort   - most expensive first
 *     PropertySearchController (the "context") holds ONE strategy and can
 *     swap it at run time when the customer changes "Sort by" in SearchView.
 * [GRASP: Protected Variations]  a new sort order = a new class, no if/else
 *     added to the controller.
 * =====================================================================
 */
public interface SortStrategy {

    List<PropertyListing> sort(List<PropertyListing> results, SearchCriteria c);

    /** Name shown in the "Sort by" box. */
    String getName();
}
