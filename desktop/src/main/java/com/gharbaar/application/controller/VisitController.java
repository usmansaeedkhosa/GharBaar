package com.gharbaar.application.controller;

import com.gharbaar.application.BusinessException;
import com.gharbaar.application.domain.Agent;
import com.gharbaar.application.domain.Customer;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.VisitRequest;
import com.gharbaar.application.service.Notifier;
import com.gharbaar.application.service.Session;
import com.gharbaar.persistence.ListingRepository;
import com.gharbaar.persistence.VisitRequestRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * =====================================================================
 * [LAYER: APPLICATION - CONTROLLER]  VisitController      (DCD «controller»)
 * Use case:  UC-12 Request Property Visit
 * [GRASP: Controller]
 * [GRASP: Creator]  the controller does not "new" the VisitRequest; the
 *     Customer creates it (cu.makeVisitRequest, SD step 8).
 * =====================================================================
 */
public class VisitController {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    // ---- attributes from the DCD ----
    private final ListingRepository listingRepo;        // - listingRepo
    private final VisitRequestRepository visitRepo;     // - visitRepo
    private final Notifier notifier;                    // - notifier

    public VisitController(ListingRepository listingRepo, VisitRequestRepository visitRepo, Notifier notifier) {
        this.listingRepo = listingRepo;
        this.visitRepo = visitRepo;
        this.notifier = notifier;
    }

    // ---------------------------------------------------------------
    // [UC-12]  + requestVisit(listingId, dateTime, notes): VisitRequest
    // ---------------------------------------------------------------
    public VisitRequest requestVisit(int listingId, LocalDateTime dateTime, String notes) {
        if (dateTime == null || !isFutureDate(dateTime))                                 // SD step 4, alt 3a
            throw new BusinessException("Please enter a valid date");
        if (notes != null && notes.length() > 500) throw new BusinessException("Notes must be under 500 characters.");
        PropertyListing l = listingRepo.findById(listingId);                             // SD step 5
        if (l == null || !l.isAvailable())                                               // SD step 6, alt 4a
            throw new BusinessException("Property is no longer available");

        Customer cu = Session.getInstance().require(Customer.class);                     // SD step 7
        VisitRequest v = cu.makeVisitRequest(l, dateTime, notes);                        // SD step 8-9 [Creator]
        visitRepo.save(v);                                                               // SD step 10
        Agent agent = l.getOwner();                                                      // SD step 11
        notifier.notify(agent, "New visit request from " + cu.getName() + " for \"" + l.getTitle()
                + "\" on " + dateTime.format(FMT) + ". Phone: " + cu.getPhone());       // SD step 12
        return v;
    }

    // - isFutureDate(dateTime): boolean
    private boolean isFutureDate(LocalDateTime dateTime) {
        return dateTime.isAfter(LocalDateTime.now());
    }
}
