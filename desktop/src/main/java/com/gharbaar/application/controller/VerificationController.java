package com.gharbaar.application.controller;

import com.gharbaar.application.BusinessException;
import com.gharbaar.application.domain.Admin;
import com.gharbaar.application.domain.Agent;
import com.gharbaar.application.domain.ClaimStatus;
import com.gharbaar.application.domain.ListingStatus;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.TenancyClaim;
import com.gharbaar.application.domain.Tenant;
import com.gharbaar.application.service.Notifier;
import com.gharbaar.application.service.Session;
import com.gharbaar.persistence.ListingRepository;
import com.gharbaar.persistence.TenancyRepository;
import com.gharbaar.persistence.UserRepository;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - CONTROLLER]  VerificationController  (DCD «controller»)
 * Use cases:  UC-06 Verify Listing,  UC-07 Verify Tenant      (Admin only)
 *
 * [GRASP: Controller]
 * [GRASP: Information Expert]  the controller does not change statuses
 *     itself: it asks l.approve() / l.reject() / t.verify() / t.reject().
 * Note: tenancyRepo is added to the DCD attributes so that the Admin sees
 *     the tenant's claim + proof document before deciding (UC-07 step 4).
 * =====================================================================
 */
public class VerificationController {

    // ---- attributes from the DCD ----
    private final ListingRepository listingRepo;    // - listingRepo: ListingRepository
    private final UserRepository userRepo;          // - userRepo: UserRepository
    private final Notifier notifier;                // - notifier: Notifier
    private final TenancyRepository tenancyRepo;

    public VerificationController(ListingRepository listingRepo, UserRepository userRepo, Notifier notifier,
                                  TenancyRepository tenancyRepo) {
        this.listingRepo = listingRepo;
        this.userRepo = userRepo;
        this.notifier = notifier;
        this.tenancyRepo = tenancyRepo;
    }

    private void requireAdmin() { Session.getInstance().require(Admin.class); }

    // ---------------------------------------------------------------
    // [UC-06]  + getPendingListings(): List<PropertyListing>
    // ---------------------------------------------------------------
    public List<PropertyListing> getPendingListings() {
        requireAdmin();
        return listingRepo.findByStatus(ListingStatus.PENDING_VERIFICATION);           // SD step 3
    }

    // [UC-06]  + getListingDetails(listingId): PropertyListing
    public PropertyListing getListingDetails(int listingId) {
        requireAdmin();
        PropertyListing l = listingRepo.findById(listingId);                            // SD step 6
        if (l == null) throw new BusinessException("Listing not found.");
        return l;
    }

    // [UC-06]  + approveListing(listingId): void
    public void approveListing(int listingId) {
        PropertyListing l = getListingDetails(listingId);
        l.approve();                                                                    // SD step 9 [Expert]
        listingRepo.update(l);                                                          // SD step 10
        Agent agent = l.getOwner();                                                     // SD step 11
        notifier.notify(agent, "Listing verified: \"" + l.getTitle() + "\" is now visible to customers.");  // SD step 12
    }

    // [UC-06]  + rejectListing(listingId, reason): void
    public void rejectListing(int listingId, String reason) {
        PropertyListing l = getListingDetails(listingId);
        l.reject(reason);                                                               // SD step 15 [Expert]
        listingRepo.update(l);                                                          // SD step 16
        Agent agent = l.getOwner();                                                     // SD step 17
        notifier.notify(agent, "Listing \"" + l.getTitle() + "\" was rejected. Reason: " + l.getRejectionReason());   // SD step 18
    }

    // ---------------------------------------------------------------
    // [UC-07]  + getUnverifiedTenants(): List<Tenant>
    // ---------------------------------------------------------------
    public List<Tenant> getUnverifiedTenants() {
        requireAdmin();
        return userRepo.findUnverifiedTenants();                                        // SD step 3
    }

    // [UC-07]  + getTenant(tenantId): Tenant      (with his claims, so the proof can be checked)
    public Tenant getTenant(int tenantId) {
        requireAdmin();
        Tenant t = userRepo.findTenantById(tenantId);                                   // SD step 6
        if (t == null) throw new BusinessException("Tenant not found.");
        t.attachClaims(tenancyRepo.findClaimsByTenant(tenantId));
        return t;
    }

    // [UC-07]  + approveTenant(tenantId): void
    public void approveTenant(int tenantId) {
        Tenant t = getTenant(tenantId);
        t.verify();                                                                     // SD step 9 [Expert]
        userRepo.update(t);                                                             // SD step 10
        for (TenancyClaim c : t.getClaims())                                            // his pending claims become verified
            if (c.getStatus() == ClaimStatus.PENDING) { c.verify(); tenancyRepo.updateClaim(c); }
        notifier.notify(t, "You are verified. You can now review the facilities of the property you lived in.");  // SD step 11
    }

    // [UC-07]  + rejectTenant(tenantId, reason): void
    public void rejectTenant(int tenantId, String reason) {
        Tenant t = getTenant(tenantId);
        t.reject(reason);                                                               // SD step 14 [Expert]
        userRepo.update(t);                                                             // SD step 15
        for (TenancyClaim c : t.getClaims())
            if (c.getStatus() == ClaimStatus.PENDING) { c.reject(t.getRejectionReason()); tenancyRepo.updateClaim(c); }
        notifier.notify(t, "Your tenancy claim was rejected. Reason: " + t.getRejectionReason());    // SD step 16
    }
}
