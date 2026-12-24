package com.gharbaar.persistence;

import com.gharbaar.application.domain.Agent;
import com.gharbaar.application.domain.ClaimStatus;
import com.gharbaar.application.domain.Facility;
import com.gharbaar.application.domain.FacilityReview;
import com.gharbaar.application.domain.ListingDetails;
import com.gharbaar.application.domain.ListingStatus;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.PropertyStatus;
import com.gharbaar.application.domain.TenancyClaim;
import com.gharbaar.application.domain.Tenant;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  ListingRepository     (DCD: «pure fabrication»)
 * Tables: property_listings, facilities (+ reads tenancy history)
 *
 * [GRASP: Pure Fabrication / High Cohesion]  all listing SQL lives here.
 * [UML: Composition in DB]  a listing and its facilities are saved in ONE
 *     transaction; deleting a listing row would cascade to its facilities.
 * =====================================================================
 */
public class ListingRepository {

    private static final String SELECT =
            "SELECT l.*, a.name AS agent_name, a.phone AS agent_phone, a.username AS agent_username "
          + "FROM property_listings l JOIN users a ON a.user_id = l.agent_id WHERE l.is_deleted = FALSE ";

    private final PersistenceHandler db;                  // [UML: Aggregation]

    public ListingRepository(PersistenceHandler db) { this.db = db; }

    // ---------------------------------------------------------------
    // + save(l: PropertyListing): void          SD UC-03 step 13
    // ---------------------------------------------------------------
    public void save(PropertyListing l) {
        db.inTransaction(c -> {
            int id = db.insert(c, "INSERT INTO property_listings (agent_id,title,address,property_type,cda_sector,rent,"
                            + "description,furnishing,occupancy_type,photo_path,listing_status,property_status) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                    l.getOwner().getUserID(), l.getTitle(), l.getAddress(), l.getPropertyType(), l.getCdaSector(),
                    l.getRent(), l.getDescription(), l.isFurnishing(), l.getOccupancyType(), l.getPhotoPath(),
                    l.getListingStatus().name(), l.getPropertyStatus().name());
            l.assignId(id);
            for (Facility f : l.getAllFacilities())
                f.assignId(db.insert(c, "INSERT INTO facilities (listing_id, name, is_active) VALUES (?,?,?)",
                        id, f.getName(), f.isActive()));
            return id;
        });
    }

    // ---------------------------------------------------------------
    // + update(l: PropertyListing): void        SD UC-04 step 14, UC-06 steps 10 / 16
    // ---------------------------------------------------------------
    public void update(PropertyListing l) {
        db.inTransaction(c -> {
            db.execute(c, "UPDATE property_listings SET title=?,address=?,property_type=?,cda_sector=?,rent=?,description=?,"
                            + "furnishing=?,occupancy_type=?,photo_path=?,listing_status=?,property_status=?,rejection_reason=? "
                            + "WHERE listing_id=?",
                    l.getTitle(), l.getAddress(), l.getPropertyType(), l.getCdaSector(), l.getRent(), l.getDescription(),
                    l.isFurnishing(), l.getOccupancyType(), l.getPhotoPath(), l.getListingStatus().name(),
                    l.getPropertyStatus().name(), l.getRejectionReason(), l.getListingID());
            for (Facility f : l.getAllFacilities()) {
                if (f.getFacilityID() == 0)
                    f.assignId(db.insert(c, "INSERT INTO facilities (listing_id, name, is_active) VALUES (?,?,?)",
                            l.getListingID(), f.getName(), f.isActive()));
                else
                    db.execute(c, "UPDATE facilities SET is_active=? WHERE facility_id=?", f.isActive(), f.getFacilityID());
            }
            return null;
        });
    }

    // ---------------------------------------------------------------
    // + delete(l: PropertyListing, reason: String): void     SD UC-04 step 17
    //   soft delete: the row stays with is_deleted = TRUE and the reason
    // ---------------------------------------------------------------
    public void delete(PropertyListing l, String reason) {
        db.execute("UPDATE property_listings SET is_deleted=TRUE, deletion_reason=? WHERE listing_id=?",
                reason, l.getListingID());
    }

    // ---------------------------------------------------------------
    // + findById(listingId): PropertyListing    (with facilities + tenant history)
    // ---------------------------------------------------------------
    public PropertyListing findById(int listingId) {
        List<PropertyListing> list = loadFacilities(db.query(SELECT + "AND l.listing_id=?", this::map, listingId));
        if (list.isEmpty()) return null;
        PropertyListing l = list.get(0);
        loadTenancyHistory(l);
        return l;
    }

    // + findByAgent(agentId): List<PropertyListing>       SD UC-04 step 4
    public List<PropertyListing> findByAgent(int agentId) {
        return loadFacilities(db.query(SELECT + "AND l.agent_id=? ORDER BY l.created_at DESC", this::map, agentId));
    }

    // + findByStatus(s): List<PropertyListing>           SD UC-06 step 3
    public List<PropertyListing> findByStatus(ListingStatus s) {
        return loadFacilities(db.query(SELECT + "AND l.listing_status=? ORDER BY l.created_at", this::map, s.name()));
    }

    // + findVerified(): List<PropertyListing>            SD UC-09 step 5
    public List<PropertyListing> findVerified() {
        return findByStatus(ListingStatus.VERIFIED);
    }

    // ---- row -> object ----
    private PropertyListing map(ResultSet rs) throws SQLException {
        Agent owner = new Agent(rs.getInt("agent_id"), rs.getString("agent_username"), null,
                rs.getString("agent_name"), rs.getString("agent_phone"));
        PropertyStatus ps = PropertyStatus.valueOf(rs.getString("property_status"));
        ListingDetails d = new ListingDetails(rs.getString("title"), rs.getString("address"),
                rs.getString("property_type"), rs.getString("cda_sector"), rs.getDouble("rent"),
                rs.getString("description"), rs.getBoolean("furnishing"), rs.getString("occupancy_type"),
                null, null, ps);
        return new PropertyListing(rs.getInt("listing_id"), owner, d, rs.getString("photo_path"),
                ListingStatus.valueOf(rs.getString("listing_status")), ps, rs.getString("rejection_reason"),
                PersistenceHandler.dateTime(rs, "created_at"));
    }

    /** Loads the facilities of many listings with ONE query (search must be fast, UC-09). */
    private List<PropertyListing> loadFacilities(List<PropertyListing> listings) {
        if (listings.isEmpty()) return listings;
        Map<Integer, PropertyListing> byId = new HashMap<>();
        Object[] ids = new Object[listings.size()];
        for (int i = 0; i < listings.size(); i++) {
            byId.put(listings.get(i).getListingID(), listings.get(i));
            ids[i] = listings.get(i).getListingID();
        }
        String in = String.join(",", Collections.nCopies(ids.length, "?"));
        db.query("SELECT facility_id, listing_id, name, is_active FROM facilities WHERE listing_id IN (" + in + ") ORDER BY facility_id",
                rs -> {
                    byId.get(rs.getInt("listing_id")).attachFacility(
                            new Facility(rs.getInt("facility_id"), rs.getString("name"), rs.getBoolean("is_active")));
                    return null;
                }, ids);
        return listings;
    }

    /** Loads l.tenancyClaims (+ their reviews and confirmations) for UC-11 View Tenant History. */
    private void loadTenancyHistory(PropertyListing l) {
        Map<Integer, Facility> facilities = new HashMap<>();
        for (Facility f : l.getAllFacilities()) facilities.put(f.getFacilityID(), f);

        List<TenancyClaim> claims = db.query(
                "SELECT c.claim_id, c.start_date, c.end_date, c.proof_document, c.status, c.flagged, c.rejection_reason, "
                        + "c.created_at, " + UserRepository.COLS + " FROM tenancy_claims c "
                        + "JOIN users u ON u.user_id = c.tenant_id LEFT JOIN tenants t ON t.user_id = u.user_id "
                        + "WHERE c.listing_id = ? ORDER BY c.start_date",
                rs -> new TenancyClaim(rs.getInt("claim_id"), (Tenant) UserRepository.mapUser(rs), l,
                        PersistenceHandler.date(rs, "start_date"), PersistenceHandler.date(rs, "end_date"),
                        rs.getString("proof_document"), ClaimStatus.valueOf(rs.getString("status")),
                        rs.getBoolean("flagged"), rs.getString("rejection_reason"),
                        PersistenceHandler.dateTime(rs, "created_at")),
                l.getListingID());

        Map<Integer, TenancyClaim> claimById = new HashMap<>();
        for (TenancyClaim c : claims) claimById.put(c.getClaimID(), c);
        Map<Integer, FacilityReview> reviewById = new HashMap<>();
        db.query("SELECT r.review_id, r.claim_id, r.comments, r.submitted_date FROM facility_reviews r "
                        + "JOIN tenancy_claims c ON c.claim_id = r.claim_id WHERE c.listing_id = ?",
                rs -> {
                    TenancyClaim c = claimById.get(rs.getInt("claim_id"));
                    FacilityReview r = new FacilityReview(rs.getInt("review_id"), c, rs.getString("comments"),
                            PersistenceHandler.date(rs, "submitted_date"));
                    c.attachReview(r);
                    reviewById.put(r.getReviewID(), r);
                    return null;
                }, l.getListingID());
        db.query("SELECT fc.review_id, fc.facility_id, fc.confirmed FROM facility_confirmations fc "
                        + "JOIN facility_reviews r ON r.review_id = fc.review_id "
                        + "JOIN tenancy_claims c ON c.claim_id = r.claim_id WHERE c.listing_id = ? ORDER BY fc.facility_id",
                rs -> {
                    FacilityReview r = reviewById.get(rs.getInt("review_id"));
                    Facility f = facilities.get(rs.getInt("facility_id"));
                    if (r != null && f != null) r.addConfirmation(f, rs.getBoolean("confirmed"));
                    return null;
                }, l.getListingID());
        l.attachTenancyClaims(claims);
    }
}
