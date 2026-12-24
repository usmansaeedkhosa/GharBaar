package com.gharbaar.application.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  FacilityReview                (DCD class)
 * A verified tenant says, for every advertised facility, whether it was
 * really provided, plus comments (UC-14). Shown as tenant history (UC-11).
 *
 * [GRASP: Creator]  FacilityReview "contains" FacilityConfirmation, so it
 *     creates them: addConfirmation()   SD UC-14 step 12
 * [UML: Composition]  FacilityReview <>---- 1..* FacilityConfirmation
 * [OOP: Encapsulation] no setters: a review cannot be changed after it is
 *     submitted (UC-14 business rule).
 * =====================================================================
 */
public class FacilityReview {

    // ---- attributes from the DCD ----
    private int reviewID;
    private final String comments;
    private final LocalDate submittedDate;

    // ---- associations ----
    private final TenancyClaim claim;                                             // the claim that backs it
    private final List<FacilityConfirmation> confirmations = new ArrayList<>();   // [UML: Composition]

    // + FacilityReview(c, comments)
    public FacilityReview(TenancyClaim c, String comments) {
        this(0, c, comments, LocalDate.now());
    }

    public FacilityReview(int id, TenancyClaim c, String comments, LocalDate submittedDate) {
        this.reviewID = id;
        this.claim = c;
        this.comments = comments == null ? "" : comments.trim();
        this.submittedDate = submittedDate;
    }

    // [GRASP: Creator]  + addConfirmation(f, confirmed): FacilityConfirmation
    public FacilityConfirmation addConfirmation(Facility f, boolean confirmed) {
        FacilityConfirmation fc = new FacilityConfirmation(f, confirmed);
        confirmations.add(fc);
        return fc;
    }

    // + getConfirmations(): List<FacilityConfirmation>
    public List<FacilityConfirmation> getConfirmations() { return List.copyOf(confirmations); }

    public long confirmedCount() { return confirmations.stream().filter(FacilityConfirmation::isConfirmed).count(); }

    public void assignId(int id) { if (reviewID == 0) reviewID = id; }

    public int getReviewID() { return reviewID; }
    public String getComments() { return comments; }
    public LocalDate getSubmittedDate() { return submittedDate; }
    public TenancyClaim getClaim() { return claim; }
}
