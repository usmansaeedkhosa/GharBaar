package com.gharbaar.persistence;

import com.gharbaar.application.domain.VisitRequest;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  VisitRequestRepository  (DCD: «pure fabrication»)
 * Table: visit_requests.  Only save() is in the DCD (UC-12 step 10).
 * =====================================================================
 */
public class VisitRequestRepository {

    private final PersistenceHandler db;            // [UML: Aggregation]

    public VisitRequestRepository(PersistenceHandler db) { this.db = db; }

    // + save(v: VisitRequest): void
    public void save(VisitRequest v) {
        v.assignId(db.insert("INSERT INTO visit_requests (customer_id, listing_id, proposed_datetime, notes, status) "
                        + "VALUES (?,?,?,?,?)",
                v.getCustomer().getUserID(), v.getListing().getListingID(), v.getProposedDateTime(),
                v.getNotes(), v.getStatus().name()));
    }
}
