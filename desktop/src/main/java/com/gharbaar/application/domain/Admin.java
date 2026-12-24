package com.gharbaar.application.domain;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  Admin  extends User          (DCD class)
 * [OOP: Inheritance + Polymorphism]  only overrides getRole()/getHomeView().
 * Admin "verifies" listings and tenants and "resolves" reports; that work
 * is done through VerificationController and ReportController.
 * =====================================================================
 */
public class Admin extends User {

    public Admin(int userID, String username, String passwordHash, String name, String phone) {
        super(userID, username, passwordHash, name, phone);
    }

    @Override public String getRole() { return "ADMIN"; }
    @Override public String getHomeView() { return "VerifyListingsView"; }
}
