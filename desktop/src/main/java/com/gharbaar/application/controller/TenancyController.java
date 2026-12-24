package com.gharbaar.application.controller;

import com.gharbaar.application.BusinessException;
import com.gharbaar.application.domain.Facility;
import com.gharbaar.application.domain.FacilityReview;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.TenancyClaim;
import com.gharbaar.application.domain.Tenant;
import com.gharbaar.application.service.FileStorage;
import com.gharbaar.application.service.Notifier;
import com.gharbaar.application.service.Session;
import com.gharbaar.persistence.ListingRepository;
import com.gharbaar.persistence.TenancyRepository;
import com.gharbaar.persistence.UserRepository;

import java.io.File;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * =====================================================================
 * [LAYER: APPLICATION - CONTROLLER]  TenancyController    (DCD «controller»)
 * Use cases:  UC-13 Submit Tenancy Claim,  UC-14 Submit Facility Review
 *
 * [GRASP: Controller]
 * [GRASP: Creator]  Tenant creates TenancyClaim (t.submitClaim), and the
 *     TenancyClaim creates its FacilityReview (c.createReview).
 * [GRASP: Information Expert]  overlap check is done by the claim itself
 *     (c.overlapsWith(e)).
 * =====================================================================
 */
public class TenancyController {

    // ---- attributes from the DCD ----
    private final TenancyRepository tenancyRepo;    // - tenancyRepo
    private final ListingRepository listingRepo;    // - listingRepo
    private final FileStorage storage;              // - storage
    private final Notifier notifier;                // - notifier
    private final UserRepository userRepo;          // saves the tenant's new PENDING status

    public TenancyController(TenancyRepository tenancyRepo, ListingRepository listingRepo, FileStorage storage,
                             Notifier notifier, UserRepository userRepo) {
        this.tenancyRepo = tenancyRepo;
        this.listingRepo = listingRepo;
        this.storage = storage;
        this.notifier = notifier;
        this.userRepo = userRepo;
    }

    // ---------------------------------------------------------------
    // [UC-13]  + submitClaim(listingId, start, end, proof: File): TenancyClaim
    // ---------------------------------------------------------------
    public TenancyClaim submitClaim(int listingId, LocalDate start, LocalDate end, File proof) {
        if (!checkRequiredFields(start, end, proof))                                     // SD step 4, alt 4a
            throw new BusinessException("Missing fields highlighted");
        boolean supported = storage.isSupportedDocument(proof);                          // SD step 5
        if (!supported)                                                                  // alt 3a
            throw new BusinessException("Unsupported file. Accepted formats: PDF, JPG, PNG (max 4 MB)");
        if (end.isBefore(start)) throw new BusinessException("End date cannot be before the start date.");
        if (start.isAfter(LocalDate.now())) throw new BusinessException("Tenancy start date cannot be in the future.");

        String proofPath = storage.store(proof);                                         // SD step 6
        Tenant t = Session.getInstance().require(Tenant.class);                          // SD step 7
        PropertyListing l = listingRepo.findById(listingId);                             // SD step 8
        if (l == null) throw new BusinessException("This property no longer exists.");
        TenancyClaim c = t.submitClaim(l, start, end, proofPath);                        // SD step 9-10 [Creator]

        List<TenancyClaim> existingClaims = tenancyRepo.findClaimsByListing(listingId);  // SD step 11
        boolean anyOverlap = false;
        for (TenancyClaim e : existingClaims) {                                          // SD loop
            if (c.overlapsWith(e)) anyOverlap = true;                                    // SD step 12 [Expert]
        }
        if (anyOverlap) c.flagForReview();                                               // SD step 13, alt 5a

        tenancyRepo.saveClaim(c);                                                        // SD step 14
        userRepo.update(t);
        notifier.notifyAdmins("New tenancy claim by " + t.getName() + " for \"" + l.getTitle() + "\""
                + (c.isFlagged() ? " - FLAGGED: overlapping dates" : ""));               // SD step 15
        return c;
    }

    // - checkRequiredFields(start, end, proof): boolean
    private boolean checkRequiredFields(LocalDate start, LocalDate end, File proof) {
        return start != null && end != null && proof != null;
    }

    // ---------------------------------------------------------------
    // [UC-14]  + startFacilityReview(listingId): List<Facility>
    // ---------------------------------------------------------------
    public List<Facility> startFacilityReview(int listingId) {
        TenancyClaim c = findReviewableClaim(listingId);
        PropertyListing l = c.getListing();                                              // SD step 6
        return l.getAdvertisedFacilities();                                              // SD step 7
    }

    // [UC-14]  + submitReview(listingId, confirmations, comments): FacilityReview
    public FacilityReview submitReview(int listingId, Map<Facility, Boolean> confirmations, String comments) {
        TenancyClaim c = findReviewableClaim(listingId);
        if (confirmations == null || confirmations.isEmpty())
            throw new BusinessException("Please mark every facility as provided or not provided.");
        if (comments != null && comments.length() > 1000) throw new BusinessException("Comments must be under 1000 characters.");
        FacilityReview r = c.createReview(comments);                                     // SD step 10-11 [Creator]
        for (Map.Entry<Facility, Boolean> e : confirmations.entrySet())                  // SD loop
            r.addConfirmation(e.getKey(), e.getValue());                                 // SD step 12-13 [Creator]
        tenancyRepo.saveReview(r);                                                       // SD step 14
        notifier.notify(c.getListing().getOwner(),
                "A verified tenant reviewed the facilities of \"" + c.getListing().getTitle() + "\".");
        return r;
    }

    /** SD UC-14 steps 3-5: verified claim must exist (alt 1a) and must not be reviewed yet (alt 1b). */
    private TenancyClaim findReviewableClaim(int listingId) {
        Tenant t = Session.getInstance().require(Tenant.class);                          // SD step 3
        TenancyClaim c = tenancyRepo.findVerifiedClaim(t.getUserID(), listingId);        // SD step 4
        if (c == null) throw new BusinessException("You must have a verified tenancy to leave a review");
        if (c.hasReview())                                                               // SD step 5
            throw new BusinessException("Duplicate review blocked: you have already reviewed this tenancy");
        return c;
    }
}
