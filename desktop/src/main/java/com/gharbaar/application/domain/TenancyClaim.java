package com.gharbaar.application.domain;

import com.gharbaar.application.BusinessException;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  TenancyClaim                  (DCD class)
 * A tenant's claim "I lived in this property from ... to ..." (UC-13).
 *
 * [GRASP: Information Expert]
 *     overlapsWith(other)  SD UC-13 step 12 (alternative flow 5a)
 *     hasReview()          SD UC-14 step 5  (alternative flow 1b)
 * [GRASP: Creator]  TenancyClaim "backs" FacilityReview, so it creates it:
 *     createReview(comments)   SD UC-14 step 10
 * [UML: Composition]  TenancyClaim <>---- 0..1 FacilityReview
 *     (the review cannot exist without the claim; ON DELETE CASCADE)
 * [UML: Association]  claim -> 1 Tenant, claim -> 1 PropertyListing
 * =====================================================================
 */
public class TenancyClaim {

    // ---- attributes from the DCD ----
    private int claimID;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final String proofDocument;
    private ClaimStatus status;
    private boolean flagged;

    // ---- associations ----
    private final Tenant tenant;
    private final PropertyListing listing;
    private FacilityReview review;                       // [UML: Composition] 0..1
    private String rejectionReason;
    private LocalDateTime createdAt;

    // + TenancyClaim(t, l, start, end, proofPath)
    public TenancyClaim(Tenant t, PropertyListing l, LocalDate start, LocalDate end, String proofPath) {
        this(0, t, l, start, end, proofPath, ClaimStatus.PENDING, false, null, LocalDateTime.now());
    }

    /** Rebuilt from the database. */
    public TenancyClaim(int id, Tenant t, PropertyListing l, LocalDate start, LocalDate end, String proofPath,
                        ClaimStatus status, boolean flagged, String rejectionReason, LocalDateTime createdAt) {
        this.claimID = id;
        this.tenant = t;
        this.listing = l;
        this.startDate = start;
        this.endDate = end;
        this.proofDocument = proofPath;
        this.status = status;
        this.flagged = flagged;
        this.rejectionReason = rejectionReason;
        this.createdAt = createdAt;
    }

    // + isVerified(): boolean
    public boolean isVerified() { return status == ClaimStatus.VERIFIED; }

    // + overlapsWith(other): boolean   two claims on the same property with crossing dates
    public boolean overlapsWith(TenancyClaim other) {
        if (other == null || other == this || other.status == ClaimStatus.REJECTED) return false;
        if (other.getListingId() != this.getListingId()) return false;
        return !endDate.isBefore(other.startDate) && !startDate.isAfter(other.endDate);
    }

    // + flagForReview(): void   / + isFlagged(): boolean
    public void flagForReview() { this.flagged = true; }
    public boolean isFlagged() { return flagged; }

    // + hasReview(): boolean   / + getReview(): FacilityReview
    public boolean hasReview() { return review != null; }
    public FacilityReview getReview() { return review; }

    // + getListing(): PropertyListing
    public PropertyListing getListing() { return listing; }

    // [GRASP: Creator]  + createReview(comments): FacilityReview
    public FacilityReview createReview(String comments) {
        if (!isVerified()) throw new BusinessException("You must have a verified tenancy to leave a review.");
        if (hasReview()) throw new BusinessException("Duplicate review blocked: you already reviewed this tenancy.");
        this.review = new FacilityReview(this, comments);
        return review;
    }

    // ---- decided by the Admin in UC-07 ----
    public void verify() { this.status = ClaimStatus.VERIFIED; this.rejectionReason = null; }
    public void reject(String reason) { this.status = ClaimStatus.REJECTED; this.rejectionReason = reason; }

    // ---- used by the repository while loading ----
    public void attachReview(FacilityReview r) { this.review = r; }
    public void assignId(int id) { if (claimID == 0) claimID = id; }

    // ---- getters ----
    public int getClaimID() { return claimID; }
    public Tenant getTenant() { return tenant; }
    public int getListingId() { return listing == null ? 0 : listing.getListingID(); }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getProofDocument() { return proofDocument; }
    public ClaimStatus getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
