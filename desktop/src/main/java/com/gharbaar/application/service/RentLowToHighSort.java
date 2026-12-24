package com.gharbaar.application.service;

import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.SearchCriteria;

import java.util.Comparator;
import java.util.List;

/** [GoF: Strategy - concrete strategy]  cheapest rent first. */
public class RentLowToHighSort implements SortStrategy {

    @Override
    public List<PropertyListing> sort(List<PropertyListing> results, SearchCriteria c) {
        return results.stream().sorted(Comparator.comparingDouble(PropertyListing::getRent)).toList();
    }

    @Override public String getName() { return "Rent: low to high"; }
}
