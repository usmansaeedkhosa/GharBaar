# GharBaar – Real Estate (Rental) Management System

CS3004 Software Design and Analysis – final prototype  
Usman Saeed (25I-0707) · Abdul Rehman Tariq (25I-0715) · CS-3B

GharBaar helps people find **verified** rental homes (portions, flats, apartments, hostel rooms) in Islamabad's CDA sectors.
Agents list properties, the Admin verifies them, and verified past tenants confirm or deny whether the advertised
facilities were really provided (**tenant history**).

| | |
|---|---|
| Language / UI | Java 21 + **JavaFX 21** (all screens written in Java code) |
| Database | **MySQL 8** (MySQL Workbench), connected with **JDBC** (`mysql-connector-j`) |
| Build / IDE | Maven, **Eclipse IDE** (also works in IntelliJ) |
| Architecture | **3-tier**: presentation → application → persistence |
| Web version (live) | Next.js + TypeScript, hosted on Vercel: https://gharbaar-pk.vercel.app |
| Web admin portal (live) | https://admin-gharbaar-pk.vercel.app |

---

## 1. How to run (Eclipse + MySQL Workbench)

1. **Database:** open MySQL Workbench → *File → Open SQL Script* → `database/gharbaar_mysql.sql` → click ⚡ *Execute*.
   This creates the `gharbaar` database with 13 tables and demo data. Run it again any time to reset the data.
2. **Password:** copy `desktop/db.properties.example` to `desktop/db.properties` and write your MySQL root password.
3. **Eclipse:** *File → Import → Maven → Existing Maven Projects* → choose the `desktop` folder → *Finish*.
4. Right-click `com.gharbaar.Launcher` → *Run As → Java Application*.
   (Run `Launcher`, not `App`, otherwise Java says "JavaFX runtime components are missing".)

Command line instead of Eclipse: `cd desktop` then `mvnw.cmd javafx:run`.

### Demo accounts

| Role | Username | Password | Try this |
|---|---|---|---|
| Customer | `customer_sara` | `Demo@1234` | search, view details + tenant history, request a visit, report an issue |
| Tenant (verified) | `tenant_bilal` | `Demo@1234` | open *Cozy furnished flat near Centaurus* → *Review the facilities* (UC-14) |
| Tenant (pending) | `tenant_hina` | `Demo@1234` | waiting for the Admin in *Verify Tenants* (UC-07) |
| Agent | `agent_mahmud` | `Demo@1234` | My Listings: add / edit / delete (UC-03, UC-04) |
| Admin | `admin` | `Admin@1234` | Verify Listings, Verify Tenants, Reported Issues |

---

## 2. Three-tier architecture (one package = one folder = one layer)

```
desktop/src/main/java/com/gharbaar/
├── App.java, Launcher.java          start-up: builds the Facade with MySQL + local file storage
├── presentation/                    PRESENTATION LAYER  (JavaFX)
│     View (abstract) + 13 views, one per use case, named as in our sequence diagrams
│     MainWindow, ListingForm, UiKit
├── application/                     APPLICATION (BUSINESS) LAYER
│     GharBaarSystem                 GoF Facade = ":GharBaar Rental Management System" of the SSDs
│     controller/                    the 7 controllers of the DCD (GRASP Controller)
│     domain/                        domain classes of the DCD (User, Customer, Agent, Admin, Tenant, ...)
│     service/                       Session, PasswordHasher, Notifier, FileStorage, SortStrategy
└── persistence/                     PERSISTENCE (DATA) LAYER
      PersistenceHandler (abstract) + MySQLPersistenceHandler, DBConnection (Singleton), 6 repositories
```

Calls only go **down**: `View → GharBaarSystem → Controller → Domain / Repository → PersistenceHandler → MySQL`.
No view imports a repository or SQL; no domain class imports JDBC.

## 3. Use case → code map

| Use case | View (presentation) | Facade method (= SSD message) | Controller method (= SD / DCD) |
|---|---|---|---|
| UC-01 Register | `RegisterView` | `submitRegistration` | `AuthController.register` |
| UC-02 Login | `LoginView` | `submitCredentials` | `AuthController.login` |
| **UC-03 Create Property Listing** | `CreateListingView` | `submitListing` | `ListingController.createListing` |
| **UC-04 Edit Property Listing** | `MyListingsView` | `openMyListings`, `selectListing`, `saveChanges`, `deleteListing` | `ListingController.getMyListings / getListing / updateListing / deleteListing` |
| UC-05 Report Issue | `ReportView` | `submitIssue` | `ReportController.submitReport` |
| UC-06 Verify Listing | `VerifyListingsView` | `openPendingListings`, `approveListing`, `rejectListing` | `VerificationController.getPendingListings / approveListing / rejectListing` |
| UC-07 Verify Tenant | `VerifyTenantsView` | `openPendingTenants`, `approveTenant`, `rejectTenant` | `VerificationController.getUnverifiedTenants / approveTenant / rejectTenant` |
| UC-08 Resolve Report | `ReportsView` | `openReportedIssues`, `submitResolution` | `ReportController.getOpenReports / resolveReport` |
| **UC-09 Search Properties** | `SearchView` | `submitFilters` | `PropertySearchController.search` |
| UC-10 View Property Details | `PropertyDetailsView` | `selectProperty` | `PropertySearchController.getPropertyDetails` |
| UC-11 View Tenant History | `PropertyDetailsView` | `selectViewTenantHistory` | `PropertySearchController.getTenantHistory` |
| UC-12 Request Property Visit | `VisitRequestView` | `submitVisitRequest` | `VisitController.requestVisit` |
| **UC-13 Submit Tenancy Claim** | `TenancyClaimView` | `submitClaim` | `TenancyController.submitClaim` |
| **UC-14 Submit Facility Review** | `FacilityReviewView` | `selectSubmitFacilityReview`, `submitReview` | `TenancyController.startFacilityReview / submitReview` |

**Bold** = our 5 highly ranked use cases. UC-10 and UC-11 share one screen, as in our sequence diagrams
(both use `:PropertyDetailsView`), so 14 use cases → 13 view classes.

## 4. Design patterns (search the code for the tag in brackets)

**GoF**
- `[GoF: Facade]` `GharBaarSystem` – one entry point for all views, **parameterized constructor**
  `GharBaarSystem(PersistenceHandler handler, FileStorage storage)`.
- `[GoF: Singleton]` `DBConnection`, `Session`.
- `[GoF: Strategy]` `SortStrategy` → `RelevanceSort`, `RentLowToHighSort`, `RentHighToLowSort` ("Sort by" box in SearchView);
  also `Notifier` and `FileStorage`.
- `[GoF: Template Method]` `PersistenceHandler` (fixed JDBC steps, `getConnection()` hook) and `View` (`getRoot()` / `buildLayout()`).
- `[GoF: Factory Method]` `UserFactory` creates Customer / Agent / Admin / Tenant from the role.

**GRASP**
- `[GRASP: Controller]` the 7 `*Controller` classes.
- `[GRASP: Information Expert]` e.g. `PropertyListing.matches / approve / getTenantHistory`, `TenancyClaim.overlapsWith`, `User.verifyPassword`.
- `[GRASP: Creator]` `Agent.createListing`, `Customer.makeVisitRequest`, `Tenant.submitClaim`, `TenancyClaim.createReview`, `FacilityReview.addConfirmation`, `PropertyListing.addFacility`, `User.fileReport`.
- `[GRASP: Low Coupling]` / `[GRASP: High Cohesion]` – see `View`, `GharBaarSystem`, `AuthController`, `ListingController`, `PasswordHasher`, `UserRepository`.
- `[GRASP: Pure Fabrication]` repositories, `PersistenceHandler`, `DBConnection`, `Session`, `PasswordHasher`.
- `[GRASP: Protected Variations]` `PersistenceHandler`, `Notifier`, `FileStorage`, `SortStrategy`, `UserFactory`.

**OOP** – `[OOP: Abstraction]` `User`, `View`, `PersistenceHandler`; `[OOP: Inheritance]` Customer/Agent/Admin/Tenant extend User;
`[OOP: Polymorphism]` `getRole()` / `getHomeView()`; `[OOP: Encapsulation]` private fields + getters.
**UML relations** – `[UML: Composition]`, `[UML: Aggregation]`, `[UML: Association]`.

## 5. Database (MySQL)

Relational, fully **structured** data. 13 tables, one per persistent class (`users`, `customers`, `agents`, `admins`,
`tenants`, `property_listings`, `facilities`, `visit_requests`, `tenancy_claims`, `facility_reviews`,
`facility_confirmations`, `reports`, `notifications`). Inheritance is stored as one table per class
(child primary key = foreign key to `users`). Primary/foreign keys, `UNIQUE`, `CHECK`, `ENUM`, `ON DELETE CASCADE`
(composition), indexes and transactions (`PersistenceHandler.inTransaction`). Passwords are BCrypt hashes.
