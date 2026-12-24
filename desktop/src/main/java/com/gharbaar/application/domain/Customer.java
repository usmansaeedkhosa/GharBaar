package com.gharbaar.application.domain;

import java.time.LocalDateTime;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  Customer  extends User      (DCD class)
 *
 * [OOP: Inheritance]   Customer IS-A User (table customers -> users).
 * [OOP: Polymorphism]  overrides getRole() / getHomeView().
 * [GRASP: Creator]     Customer "makes" VisitRequest, so it creates it
 *                      (SD UC-12 step 8: makeVisitRequest).
 * =====================================================================
 */
public class Customer extends User {

    public Customer(int userID, String username, String passwordHash, String name, String phone) {
        super(userID, username, passwordHash, name, phone);
    }

    // [GRASP: Creator]  + makeVisitRequest(l, dateTime, notes): VisitRequest
    public VisitRequest makeVisitRequest(PropertyListing l, LocalDateTime dateTime, String notes) {
        return new VisitRequest(this, l, dateTime, notes);
    }

    @Override public String getRole() { return "CUSTOMER"; }
    @Override public String getHomeView() { return "SearchView"; }
}
