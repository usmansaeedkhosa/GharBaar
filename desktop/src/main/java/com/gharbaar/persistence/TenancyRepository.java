package com.gharbaar.persistence;

import com.gharbaar.application.domain.ClaimStatus;
import com.gharbaar.application.domain.FacilityConfirmation;
import com.gharbaar.application.domain.FacilityReview;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.TenancyClaim;
import com.gharbaar.application.domain.Tenant;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  TenancyRepository     (DCD: «pure fabrication»)
 * Tables: tenancy_claims, facility_reviews, facility_confirmations
 * [UML: Composition in DB]  a review and its confirmations are saved in one
 *     transaction (all or nothing).
 * =====================================================================
 */
public class TenancyRepository {

    private static final String SELECT = "SELECT c.*, " + UserRepository.COLS + " FROM tenancy_claims c "
            + "JOIN users u ON u.user_id = c.tenant_id LEFT JOIN tenants t ON t.user_id = u.user_id ";

    private final PersistenceHandler db;            // [UML: Aggregation]
    private final ListingRepository listingRepo;    // to attach the PropertyListing of each claim

    public TenancyRepository(PersistenceHandler db, ListingRepository listingRepo) {
        this.db = db;
        this.listingRepo = listingRepo;
    }

    // + saveClaim(c: TenancyClaim): void                   SD UC-13 step 14
    public void saveClaim(TenancyClaim c) {
        c.assignId(db.insert("INSERT INTO tenancy_claims (tenant_id, listing_id, start_date, end_date, proof_document, status, flagged) "
                        + "VALUES (?,?,?,?,?,?,?)",
                c.getTenant().getUserID(), c.getListingId(), c.getStartDate(), c.getEndDate(),
                c.getProofDocument(), c.getStatus().name(), c.isFlagged()));
    }

    /** Status change decided by the Admin in UC-07. */
    public void updateClaim(TenancyClaim c) {
        db.execute("UPDATE tenancy_claims SET status=?, flagged=?, rejection_reason=? WHERE claim_id=?",
                c.getStatus().name(), c.isFlagged(), c.getRejectionReason(), c.getClaimID());
    }

    // + findClaimsByListing(listingId): List<TenancyClaim>  SD UC-13 step 11
    public List<TenancyClaim> findClaimsByListing(int listingId) {
        PropertyListing l = listingRepo.findById(listingId);
        return db.query(SELECT + "WHERE c.listing_id=? ORDER BY c.start_date", rs -> map(rs, l), listingId);
    }

    /** All claims of one tenant (shown to the Admin in UC-07 with the proof document). */
    public List<TenancyClaim> findClaimsByTenant(int tenantId) {
        return db.query(SELECT + "WHERE c.tenant_id=? ORDER BY c.created_at DESC",
                rs -> map(rs, listingRepo.findById(rs.getInt("listing_id"))), tenantId);
    }

    // + findVerifiedClaim(tenantId, listingId): TenancyClaim   SD UC-14 step 4
    public TenancyClaim findVerifiedClaim(int tenantId, int listingId) {
        PropertyListing l = listingRepo.findById(listingId);
        if (l == null) return null;
        List<TenancyClaim> list = db.query(SELECT + "WHERE c.tenant_id=? AND c.listing_id=? AND c.status='VERIFIED' "
                + "ORDER BY c.end_date DESC", rs -> map(rs, l), tenantId, listingId);
        for (TenancyClaim c : list) {                       // attach an existing review -> hasReview() works
            FacilityReview r = db.queryOne("SELECT review_id, comments, submitted_date FROM facility_reviews WHERE claim_id=?",
                    rs -> new FacilityReview(rs.getInt("review_id"), c, rs.getString("comments"),
                            PersistenceHandler.date(rs, "submitted_date")), c.getClaimID());
            if (r != null) c.attachReview(r);
        }
        return list.stream().filter(c -> !c.hasReview()).findFirst().orElse(list.isEmpty() ? null : list.get(0));
    }

    // + saveReview(r: FacilityReview): void                SD UC-14 step 14
    public void saveReview(FacilityReview r) {
        db.inTransaction(c -> {
            int id = db.insert(c, "INSERT INTO facility_reviews (claim_id, comments, submitted_date) VALUES (?,?,?)",
                    r.getClaim().getClaimID(), r.getComments(), r.getSubmittedDate());
            r.assignId(id);
            for (FacilityConfirmation fc : r.getConfirmations())
                db.insert(c, "INSERT INTO facility_confirmations (review_id, facility_id, confirmed) VALUES (?,?,?)",
                        id, fc.getFacility().getFacilityID(), fc.isConfirmed());
            return id;
        });
    }

    private TenancyClaim map(ResultSet rs, PropertyListing l) throws SQLException {
        return new TenancyClaim(rs.getInt("claim_id"), (Tenant) UserRepository.mapUser(rs), l,
                PersistenceHandler.date(rs, "start_date"), PersistenceHandler.date(rs, "end_date"),
                rs.getString("proof_document"), ClaimStatus.valueOf(rs.getString("status")),
                rs.getBoolean("flagged"), rs.getString("rejection_reason"), PersistenceHandler.dateTime(rs, "created_at"));
    }
}
