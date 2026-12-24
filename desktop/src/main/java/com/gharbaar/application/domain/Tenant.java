package com.gharbaar.application.domain;

import com.gharbaar.application.BusinessException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  Tenant  extends User         (DCD class)
 *
 * [OOP: Inheritance]   Tenant IS-A User (table tenants -> users).
 * [OOP: Encapsulation] verificationStatus can only change through
 *                      verify() / reject(), never set directly.
 * [GRASP: Information Expert] knows its own verification state
 *                      (SD UC-07 steps 9 and 14).
 * [GRASP: Creator]     Tenant "submits" TenancyClaim, so it creates it
 *                      (SD UC-13 step 9: submitClaim).
 * [UML: Association]   Tenant 1 --submits--> 0..* TenancyClaim
 * =====================================================================
 */
public class Tenant extends User {

    // ---- attributes from the DCD ----
    private VerificationStatus verificationStatus;
    private String rejectionReason;

    // [UML: Association] claims of this tenant (loaded for the Admin in UC-07)
    private final List<TenancyClaim> claims = new ArrayList<>();

    public Tenant(int userID, String username, String passwordHash, String name, String phone,
                  VerificationStatus status, String rejectionReason) {
        super(userID, username, passwordHash, name, phone);
        this.verificationStatus = status == null ? VerificationStatus.PENDING : status;
        this.rejectionReason = rejectionReason;
    }

    // + verify(): void        (SD UC-07 step 9)
    public void verify() {
        this.verificationStatus = VerificationStatus.VERIFIED;
        this.rejectionReason = null;
    }

    // + reject(reason): void  (SD UC-07 step 14)
    public void reject(String reason) {
        if (reason == null || reason.isBlank()) throw new BusinessException("A rejection reason is required.");
        this.verificationStatus = VerificationStatus.REJECTED;
        this.rejectionReason = reason.trim();
    }

    // + isVerified(): boolean
    public boolean isVerified() { return verificationStatus == VerificationStatus.VERIFIED; }

    // [GRASP: Creator]  + submitClaim(l, start, end, proofPath): TenancyClaim
    public TenancyClaim submitClaim(PropertyListing l, LocalDate start, LocalDate end, String proofPath) {
        this.verificationStatus = VerificationStatus.PENDING;   // new claim -> Admin must check again
        return new TenancyClaim(this, l, start, end, proofPath);
    }

    @Override public String getRole() { return "TENANT"; }
    @Override public String getHomeView() { return "SearchView"; }

    // ---- getters ----
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public String getRejectionReason() { return rejectionReason; }
    public List<TenancyClaim> getClaims() { return List.copyOf(claims); }
    public void attachClaims(List<TenancyClaim> list) { claims.clear(); claims.addAll(list); }
}
