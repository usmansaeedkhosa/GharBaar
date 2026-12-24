package com.gharbaar.application;

import com.gharbaar.application.controller.AuthController;
import com.gharbaar.application.controller.ListingController;
import com.gharbaar.application.controller.PropertySearchController;
import com.gharbaar.application.controller.ReportController;
import com.gharbaar.application.controller.TenancyController;
import com.gharbaar.application.controller.VerificationController;
import com.gharbaar.application.controller.VisitController;
import com.gharbaar.application.domain.Facility;
import com.gharbaar.application.domain.FacilityReview;
import com.gharbaar.application.domain.ListingDetails;
import com.gharbaar.application.domain.Notification;
import com.gharbaar.application.domain.PropertyListing;
import com.gharbaar.application.domain.Report;
import com.gharbaar.application.domain.SearchCriteria;
import com.gharbaar.application.domain.TenancyClaim;
import com.gharbaar.application.domain.Tenant;
import com.gharbaar.application.domain.User;
import com.gharbaar.application.domain.VisitRequest;
import com.gharbaar.application.service.FileStorage;
import com.gharbaar.application.service.InAppNotifier;
import com.gharbaar.application.service.Notifier;
import com.gharbaar.application.service.PasswordHasher;
import com.gharbaar.application.service.Session;
import com.gharbaar.application.service.SortStrategy;
import com.gharbaar.persistence.ListingRepository;
import com.gharbaar.persistence.NotificationRepository;
import com.gharbaar.persistence.PersistenceHandler;
import com.gharbaar.persistence.ReportRepository;
import com.gharbaar.persistence.TenancyRepository;
import com.gharbaar.persistence.UserRepository;
import com.gharbaar.persistence.VisitRequestRepository;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * =====================================================================
 * [LAYER: APPLICATION]  GharBaarSystem          [GoF: Facade]
 *
 * This class IS the box ":Gharbaar Rental Management System" of our SSDs
 * (Deliverable 4). Every method below is one SYSTEM OPERATION from the SSDs,
 * with the SAME name (submitRegistration, submitCredentials, submitListing,
 * saveChanges, submitFilters, submitClaim, ...).
 *
 * [GoF: Facade]  the presentation layer sees ONE simple object instead of
 *     7 controllers + 6 repositories + services. Each method just forwards
 *     to the right controller (exactly the controller call of the SD).
 * PARAMETERIZED CONSTRUCTOR:
 *     GharBaarSystem(PersistenceHandler handler, FileStorage storage)
 *     -> the caller decides WHICH database and WHICH file storage to use
 *        (MySQL + local folder today). Nothing inside needs to change.
 * [UML: Composition]  the facade creates and owns its controllers and
 *     repositories (they are born in the constructor and live with it).
 * [UML: Aggregation]  PersistenceHandler and FileStorage are received from
 *     outside (they could exist without the facade).
 * [GRASP: Low Coupling]  views depend on one class only (this facade).
 * [GRASP: Indirection / Controller]  sits between UI and controllers.
 * =====================================================================
 */
public class GharBaarSystem {

    // ---- the 7 controllers of the DCD (composition) ----
    private final AuthController authController;
    private final ListingController listingController;
    private final PropertySearchController propertySearchController;
    private final VisitController visitController;
    private final TenancyController tenancyController;
    private final ReportController reportController;
    private final VerificationController verificationController;

    private final FileStorage storage;
    private final NotificationRepository notificationRepo;

    // ---------------------------------------------------------------
    // [GoF: Facade]  PARAMETERIZED CONSTRUCTOR
    // ---------------------------------------------------------------
    public GharBaarSystem(PersistenceHandler handler, FileStorage storage) {
        this.storage = storage;

        // persistence layer objects (all share the same PersistenceHandler)
        UserRepository userRepo = new UserRepository(handler);
        ListingRepository listingRepo = new ListingRepository(handler);
        ReportRepository reportRepo = new ReportRepository(handler);
        VisitRequestRepository visitRepo = new VisitRequestRepository(handler);
        TenancyRepository tenancyRepo = new TenancyRepository(handler, listingRepo);
        this.notificationRepo = new NotificationRepository(handler);

        // services behind interfaces  [GRASP: Protected Variations]
        Notifier notifier = new InAppNotifier(notificationRepo);
        PasswordHasher hasher = new PasswordHasher();

        // controllers  [GRASP: Controller]
        this.authController = new AuthController(userRepo, hasher);
        this.listingController = new ListingController(listingRepo, storage);
        this.propertySearchController = new PropertySearchController(listingRepo);
        this.visitController = new VisitController(listingRepo, visitRepo, notifier);
        this.tenancyController = new TenancyController(tenancyRepo, listingRepo, storage, notifier, userRepo);
        this.reportController = new ReportController(reportRepo, notifier);
        this.verificationController = new VerificationController(listingRepo, userRepo, notifier, tenancyRepo);
    }

    // ================= UC-01 Register =================
    public User submitRegistration(String username, String password, String name, String phone, String role) {
        return authController.register(username, password, name, phone, role);
    }

    // ================= UC-02 Login =================
    public String submitCredentials(String username, String password) {
        return authController.login(username, password);
    }

    public void logout() { authController.logout(); }

    public User getCurrentUser() { return Session.getInstance().getCurrentUser(); }

    // ================= UC-03 Create Property Listing =================
    public PropertyListing submitListing(ListingDetails d) {
        return listingController.createListing(d);
    }

    // ================= UC-04 Edit Property Listing =================
    public List<PropertyListing> openMyListings() { return listingController.getMyListings(); }

    public PropertyListing selectListing(int listingId) { return listingController.getListing(listingId); }

    public void saveChanges(int listingId, ListingDetails d) { listingController.updateListing(listingId, d); }

    public void deleteListing(int listingId, String reason) { listingController.deleteListing(listingId, reason); }

    // ================= UC-05 Report Issue =================
    public Report submitIssue(String type, String description) {
        return reportController.submitReport(type, description);
    }

    // ================= UC-06 Verify Listing =================
    public List<PropertyListing> openPendingListings() { return verificationController.getPendingListings(); }

    public PropertyListing selectPendingListing(int listingId) { return verificationController.getListingDetails(listingId); }

    public void approveListing(int listingId) { verificationController.approveListing(listingId); }

    public void rejectListing(int listingId, String reason) { verificationController.rejectListing(listingId, reason); }

    // ================= UC-07 Verify Tenant =================
    public List<Tenant> openPendingTenants() { return verificationController.getUnverifiedTenants(); }

    public Tenant selectTenant(int tenantId) { return verificationController.getTenant(tenantId); }

    public void approveTenant(int tenantId) { verificationController.approveTenant(tenantId); }

    public void rejectTenant(int tenantId, String reason) { verificationController.rejectTenant(tenantId, reason); }

    // ================= UC-08 Resolve Report =================
    public List<Report> openReportedIssues() { return reportController.getOpenReports(); }

    public Report selectReport(int reportId) { return reportController.getReport(reportId); }

    public void submitResolution(int reportId, String resolutionRemarks) {
        reportController.resolveReport(reportId, resolutionRemarks);
    }

    // ================= UC-09 Search Properties =================
    public List<PropertyListing> submitFilters(SearchCriteria c) { return propertySearchController.search(c); }

    /** [GoF: Strategy] the customer picks a sort order in SearchView. */
    public void selectSortOrder(SortStrategy strategy) { propertySearchController.setSortStrategy(strategy); }

    // ================= UC-10 View Property Details =================
    public PropertyListing selectProperty(int propertyId) { return propertySearchController.getPropertyDetails(propertyId); }

    // ================= UC-11 View Tenant History =================
    public List<FacilityReview> selectViewTenantHistory(int propertyId) {
        return propertySearchController.getTenantHistory(propertyId);
    }

    // ================= UC-12 Request Property Visit =================
    public VisitRequest submitVisitRequest(int propertyId, LocalDateTime proposedDateTime, String notes) {
        return visitController.requestVisit(propertyId, proposedDateTime, notes);
    }

    // ================= UC-13 Submit Tenancy Claim =================
    public TenancyClaim submitClaim(int propertyId, LocalDate startDate, LocalDate endDate, File proofDocument) {
        return tenancyController.submitClaim(propertyId, startDate, endDate, proofDocument);
    }

    // ================= UC-14 Submit Facility Review =================
    public List<Facility> selectSubmitFacilityReview(int propertyId) {
        return tenancyController.startFacilityReview(propertyId);
    }

    public FacilityReview submitReview(int propertyId, Map<Facility, Boolean> facilityConfirmations, String comments) {
        return tenancyController.submitReview(propertyId, facilityConfirmations, comments);
    }

    // ================= support (not a use case) =================
    /** Messages written by the Notifier, shown in the Notifications window. */
    public List<Notification> getMyNotifications() {
        User u = Session.getInstance().getCurrentUser();
        if (u == null) return List.of();
        List<Notification> list = notificationRepo.findByRecipient(u.getUserID());
        notificationRepo.markAllRead(u.getUserID());
        return list;
    }

    /** Turns a stored photo / proof path into a URL the UI can show. */
    public String fileUrl(String storedPath) { return storage.toUrl(storedPath); }
}
