package com.gharbaar.application.service;

import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.SearchCriteria;

import java.util.Comparator;
import java.util.List;

/** [GoF: Strategy - concrete strategy]  highest rent first. */
public class RentHighToLowSort implements SortStrategy {

    @Override
    public List<PropertyListing> sort(List<PropertyListing> results, SearchCriteria c) {
        return results.stream().sorted(Comparator.comparingDouble(PropertyListing::getRent).reversed()).toList();
    }

    @Override public String getName() { return "Rent: high to low"; }
}
