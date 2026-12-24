package com.gharbaar.application.controller;

import com.gharbaar.application.BusinessException;
import com.gharbaar.application.domain.Agent;
import com.gharbaar.application.domain.ListingDetails;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.service.FileStorage;
import com.gharbaar.application.service.Session;
import com.gharbaar.persistence.ListingRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - CONTROLLER]  ListingController    (DCD «controller»)
 * Use cases:  UC-03 Create Property Listing,
 *             UC-04 Edit Property Listing (update + delete)
 *
 * [GRASP: Controller]   handles the system operations of the Agent.
 * [GRASP: High Cohesion] only listing work; searching is in
 *     PropertySearchController and verifying is in VerificationController.
 * [GRASP: Low Coupling] talks to FileStorage through its interface only.
 * =====================================================================
 */
public class ListingController {

    // ---- attributes from the DCD ----
    private final ListingRepository listingRepo;    // - listingRepo: ListingRepository
    private final FileStorage storage;              // - storage: FileStorage

    public ListingController(ListingRepository listingRepo, FileStorage storage) {
        this.listingRepo = listingRepo;
        this.storage = storage;
    }

    // ---------------------------------------------------------------
    // [UC-03]  + createListing(d: ListingDetails): PropertyListing      (ADD)
    // ---------------------------------------------------------------
    public PropertyListing createListing(ListingDetails d) {
        List<String> errors = new ArrayList<>(d.validate());                             // SD step 5 [Expert]
        boolean ok = storage.isSupportedImage(d.getPhotos());                            // SD step 6
        if (d.getPhotos().isEmpty()) errors.add("Add at least one photo (JPG or PNG).");
        else if (!ok) errors.add("Photos must be JPG or PNG and under 4 MB each.");
        if (!errors.isEmpty()) throw new BusinessException(errors);                      // alt 4a

        String photoPath = storage.store(d.getPhotos());                                 // SD step 7
        Agent a = Session.getInstance().require(Agent.class);                            // SD step 8
        PropertyListing l = a.createListing(d, photoPath);                               // SD step 9-12 [Creator]
        listingRepo.save(l);                                                             // SD step 13
        return l;
    }

    // ---------------------------------------------------------------
    // [UC-04]  + getMyListings(): List<PropertyListing>
    // ---------------------------------------------------------------
    public List<PropertyListing> getMyListings() {
        Agent a = Session.getInstance().require(Agent.class);                            // SD step 3
        return listingRepo.findByAgent(a.getUserID());                                   // SD step 4
    }

    // [UC-04]  + getListing(listingId): PropertyListing
    public PropertyListing getListing(int listingId) {
        Agent a = Session.getInstance().require(Agent.class);
        PropertyListing l = listingRepo.findById(listingId);                             // SD step 7
        if (l == null) throw new BusinessException("This listing no longer exists.");
        if (!a.ownsListing(l)) throw new BusinessException("You can only edit your own listings.");   // SD step 8 [Expert]
        return l;
    }

    // [UC-04]  + updateListing(listingId, d): void                               (UPDATE)
    public void updateListing(int listingId, ListingDetails d) {
        PropertyListing l = getListing(listingId);
        List<String> errors = new ArrayList<>(d.validate());                             // SD step 12
        if (!d.getPhotos().isEmpty() && !storage.isSupportedImage(d.getPhotos()))
            errors.add("Photos must be JPG or PNG and under 4 MB each.");
        if (!errors.isEmpty()) throw new BusinessException(errors);                      // alt 4a
        l.update(d);                                                                     // SD step 13 [Expert]
        if (!d.getPhotos().isEmpty()) l.setPhotoPath(storage.store(d.getPhotos()));      // new photos replace old
        listingRepo.update(l);                                                           // SD step 14
    }

    // [UC-04]  + deleteListing(listingId, reason): void                          (DELETE)
    public void deleteListing(int listingId, String reason) {
        PropertyListing l = getListing(listingId);
        if (reason == null || reason.trim().length() < 5)
            throw new BusinessException("Please give a reason (at least 5 characters) for deleting the listing.");
        listingRepo.delete(l, reason.trim());                                            // SD step 17
    }
}
