package com.gharbaar.application.service;

import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.SearchCriteria;

import java.util.Comparator;
import java.util.List;

/**
 * [LAYER: APPLICATION - SERVICE]  RelevanceSort  implements SortStrategy
 * [GoF: Strategy - concrete strategy]  default order of UC-09:
 * available listings first, then rent closest to the requested range,
 * then listings with more facilities.
 */
public class RelevanceSort implements SortStrategy {

    @Override
    public List<PropertyListing> sort(List<PropertyListing> results, SearchCriteria c) {
        double target = c.getMaxRent() > 0 ? (c.getMinRent() + c.getMaxRent()) / 2 : 0;
        return results.stream().sorted(Comparator.comparingDouble((PropertyListing l) -> {
            double score = l.getAdvertisedFacilities().size() * 0.5;
            if (l.isAvailable()) score += 5;
            if (target > 0) score -= Math.abs(l.getRent() - target) / Math.max(target, 1);
            return -score;
        })).toList();
    }

    @Override public String getName() { return "Relevance"; }
}
