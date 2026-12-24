package com.gharbaar.application.domain;

import java.time.LocalDateTime;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  VisitRequest                  (DCD class)
 * Created by Customer.makeVisitRequest() (UC-12) with status PENDING.
 * [UML: Association]  Customer 1 --makes--> 0..* VisitRequest
 *                     VisitRequest 0..* --is-for--> 1 PropertyListing
 * =====================================================================
 */
public class VisitRequest {

    // ---- attributes from the DCD ----
    private int requestID;
    private final LocalDateTime proposedDateTime;
    private final String notes;
    private VisitStatus status;

    private final Customer customer;
    private final PropertyListing listing;

    // + VisitRequest(c, l, dateTime, notes)     {status = PENDING}   SD UC-12 step 9
    public VisitRequest(Customer c, PropertyListing l, LocalDateTime dateTime, String notes) {
        this.customer = c;
        this.listing = l;
        this.proposedDateTime = dateTime;
        this.notes = notes == null ? "" : notes.trim();
        this.status = VisitStatus.PENDING;
    }

    public void assignId(int id) { if (requestID == 0) requestID = id; }

    public int getRequestID() { return requestID; }
    public LocalDateTime getProposedDateTime() { return proposedDateTime; }
    public String getNotes() { return notes; }
    public VisitStatus getStatus() { return status; }
    public Customer getCustomer() { return customer; }
    public PropertyListing getListing() { return listing; }
}
