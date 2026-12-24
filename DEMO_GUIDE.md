# GharBaar – Demo guide (where is what in the code)

Every concept is marked in the code with a tag in square brackets. In Eclipse press **Ctrl+H → File Search**,
type the tag (for example `[GoF: Facade]`) and Eclipse lists every place it is used.

| Tag to search | What it marks |
|---|---|
| `[LAYER: PRESENTATION]` / `[LAYER: APPLICATION` / `[LAYER: PERSISTENCE]` | which layer a class belongs to |
| `[UC-03]` … `[UC-14]`, `SD step 5`, `SSD UC-09` | the use case and the sequence-diagram step a line implements |
| `[GoF: Facade]` `[GoF: Singleton]` `[GoF: Strategy]` `[GoF: Template Method]` `[GoF: Factory Method]` | Gang of Four patterns |
| `[GRASP: Controller]` `[GRASP: Information Expert]` `[GRASP: Creator]` `[GRASP: Low Coupling]` `[GRASP: High Cohesion]` `[GRASP: Pure Fabrication]` `[GRASP: Protected Variations]` | GRASP patterns |
| `[OOP: Abstraction]` `[OOP: Inheritance]` `[OOP: Polymorphism]` `[OOP: Encapsulation]` | the 4 pillars of OOP |
| `[UML: Composition]` `[UML: Aggregation]` `[UML: Association]` | class-diagram relationships |
| `[EXCEPTION HANDLING]` `[VALIDATION]` | error handling and input checks |

---

## 1. Quick facts

| Question | Answer |
|---|---|
| Language | Java 21 |
| UI | JavaFX 21 (screens written in Java, styled with one CSS file `presentation/gharbaar.css`) |
| IDE | Eclipse IDE (Maven project) |
| Database | MySQL 8 through MySQL Workbench, JDBC driver `mysql-connector-j` |
| Type of data | **Structured** (relational tables with fixed columns, keys and constraints) – not semi-structured (that would be JSON/XML) |
| Total Java classes | **70**: presentation 17, application 41, persistence 10, + `App`, `Launcher` |
| Controllers | **7**, exactly the 7 «controller» classes of our DCD |
| Use cases | 14 (UC-01 … UC-14) → 13 view classes (UC-10 and UC-11 share `PropertyDetailsView`, as in our SDs) |
| Tables | 13, one per persistent class |
| Highly ranked use cases | UC-03 Create Listing, UC-04 Edit/Delete Listing, UC-09 Search, UC-13 Tenancy Claim, UC-14 Facility Review |

## 2. Three-tier architecture

| Layer | Package (folder) | What is inside |
|---|---|---|
| Presentation | `com.gharbaar.presentation` | `View` (abstract) + 13 views, `MainWindow`, `ListingForm`, `UiKit` |
| Application | `com.gharbaar.application` | `GharBaarSystem` (Facade), `controller/` (7), `domain/` (classes of the DCD), `service/` |
| Persistence | `com.gharbaar.persistence` | `PersistenceHandler`, `MySQLPersistenceHandler`, `DBConnection`, 6 repositories |

Rule: a layer only calls the layer below it. Open any view: its only import from the application layer is
`GharBaarSystem` and domain classes; no view imports `java.sql` or a repository.

## 3. Design (DCD) vs code

**Same as the DCD:** all 7 controllers with the same attributes and method names, all domain classes with the same
attributes (`# protected` in `User`, `- private` elsewhere), the same method names (`verifyPassword`, `fileReport`,
`makeVisitRequest`, `createListing`, `ownsListing`, `submitClaim`, `matches`, `getTenantHistory`, `overlapsWith`,
`createReview`, `addConfirmation`…), `Tenant extends User`, Session and DBConnection as singletons, Notifier and FileStorage
as interfaces with InAppNotifier and LocalFileStorage.

**Added while coding (pure fabrications / patterns, not in the DCD):**

| Added class | Why |
|---|---|
| `GharBaarSystem` | GoF Facade with a parameterized constructor; it is the ":GharBaar Rental Management System" box of the SSDs |
| `PersistenceHandler`, `MySQLPersistenceHandler` | persistence handler (Template Method + Protected Variations): repositories never touch JDBC directly |
| `SortStrategy`, `RelevanceSort`, `RentLowToHighSort`, `RentHighToLowSort` | GoF Strategy behind `sortByRelevance()` (UC-09) |
| `UserFactory` | GoF Factory Method for the 4 user subclasses |
| `Notification`, `NotificationRepository` | storage for the messages sent by `InAppNotifier` |
| `View`, `MainWindow`, `ListingForm`, `UiKit` | UI support classes |

**Small differences:** `VerificationController` also holds a `TenancyRepository` (so the Admin can see the tenant's claim and
proof before approving); `TenancyController` also holds a `UserRepository` (to save the tenant's new PENDING status);
`PropertySearchController` holds a `SortStrategy`. The SSD of UC-01 says *email*, the SD and DCD say *phone* – the code uses phone.
Views call the Facade, and the Facade calls the controller method shown in the SD.

## 4. Inheritance, implements, composition, aggregation

| Relationship | Where (design) | Where (code) |
|---|---|---|
| Inheritance (`extends`) | User ← Customer, Agent, Admin, Tenant | `domain/User.java` (abstract) and its 4 subclasses |
| Inheritance (`extends`) | – | `View` ← 13 views; `PersistenceHandler` ← `MySQLPersistenceHandler` |
| Interface (`implements`) | Notifier ← InAppNotifier, FileStorage ← LocalFileStorage | `service/` package; also `SortStrategy` ← 3 sort classes |
| Composition (filled diamond) | PropertyListing ◆ Facility, TenancyClaim ◆ FacilityReview, FacilityReview ◆ FacilityConfirmation | the part is created **inside** the whole (`addFacility`, `createReview`, `addConfirmation`) and kept in a private list; in MySQL `ON DELETE CASCADE` |
| Composition | – | `GharBaarSystem` creates its 7 controllers inside its constructor |
| Aggregation (empty diamond) | Agent ◇ PropertyListing | `PropertyListing.owner` is passed in from outside |
| Aggregation | – | every repository receives a `PersistenceHandler`; every controller receives its repositories in the constructor |
| Inheritance in the DB | – | tables `customers`, `agents`, `admins`, `tenants`: primary key = foreign key to `users` |

## 5. The 4 pillars of OOP

| Pillar | Show this |
|---|---|
| Abstraction | `abstract class User` with `abstract getRole()`, `abstract getHomeView()`; abstract `View`; abstract `PersistenceHandler`; interfaces `Notifier`, `FileStorage`, `SortStrategy` |
| Inheritance | `Customer extends User`, `Tenant extends User`, `SearchView extends View`, `MySQLPersistenceHandler extends PersistenceHandler` |
| Polymorphism | `AuthController.login()` returns `u.getHomeView()` – Customer gives SearchView, Agent gives MyListingsView, Admin gives VerifyListingsView; `sortStrategy.sort(...)` runs a different algorithm per object |
| Encapsulation | all fields `private`; `PropertyListing` status changes only through `approve()` / `reject()` / `update()`; `FacilityReview` has no setters (reviews cannot be edited) |

## 6. Patterns – where and why

| Pattern | Class | Why we used it |
|---|---|---|
| GoF **Facade** | `application/GharBaarSystem.java` | views see one simple object instead of 7 controllers + 6 repositories. **Parameterized constructor** `GharBaarSystem(PersistenceHandler, FileStorage)` – `App.java` decides MySQL + local folder |
| GoF **Singleton** | `persistence/DBConnection.java`, `service/Session.java` | one DB connection and one logged-in user for the whole app (private constructor + static `getInstance()`) |
| GoF **Strategy** | `service/SortStrategy.java` + 3 sorts, used by `PropertySearchController` | the customer changes "Sort by" at run time; adding a new order needs no `if/else` |
| GoF **Template Method** | `persistence/PersistenceHandler.java`, `presentation/View.java` | fixed algorithm in the parent, one step left to the subclass |
| GoF **Factory Method** | `domain/UserFactory.java` | one place decides which User subclass to create |
| Persistence handler | `PersistenceHandler` + `MySQLPersistenceHandler` | all JDBC in one place; repositories only write SQL text |
| GRASP **Controller** | 7 classes in `application/controller` | first object after the UI that handles a system operation |
| GRASP **Information Expert** | `PropertyListing.matches()`, `approve()`, `getTenantHistory()`; `TenancyClaim.overlapsWith()`; `User.verifyPassword()`; `ListingDetails.validate()` | the class that has the data does the work |
| GRASP **Creator** | `Agent.createListing`, `Customer.makeVisitRequest`, `Tenant.submitClaim`, `TenancyClaim.createReview`, `FacilityReview.addConfirmation`, `PropertyListing.addFacility`, `User.fileReport` | the class that contains / records the object creates it |
| GRASP **Low Coupling** (2+ places) | `View` (only knows the Facade), `GharBaarSystem`, `AuthController` (2 dependencies), `ListingController` (uses FileStorage interface) | fewer dependencies → a change in one class does not break others |
| GRASP **High Cohesion** (2+ places) | `PasswordHasher` (only hashing), `UserRepository` (only user SQL), `ListingController` (only listing work), `ListingForm` | each class has one focused job |
| GRASP **Pure Fabrication** | repositories, `PersistenceHandler`, `DBConnection`, `Session`, `PasswordHasher`, `UiKit` | classes we invented during design/coding that are not real-world concepts, to keep domain classes clean |
| GRASP **Protected Variations** | `PersistenceHandler` (database can change), `Notifier` (SMS/e-mail later), `FileStorage` (cloud later), `SortStrategy`, `UserFactory` | the part that may change is hidden behind a stable interface. Proof: our test uses a different database through a new `PersistenceHandler` subclass without changing one line of the app |

## 7. Walkthrough of the 5 highly ranked use cases

For each: click path in the app → code path → table to show in MySQL Workbench.

**UC-03 Create Property Listing** (log in as `agent_mahmud`)  
Create Listing → fill form → *Submit for verification*.  
`CreateListingView.submitListing()` → `GharBaarSystem.submitListing()` → `ListingController.createListing()`:
`d.validate()` → `storage.isSupportedImage()` → `storage.store()` → `Session.getCurrentUser()` → `a.createListing(d, photoPath)` →
`addFacility()` loop → `listingRepo.save(l)`.  
Workbench: `SELECT * FROM property_listings ORDER BY listing_id DESC;` and `SELECT * FROM facilities ORDER BY facility_id DESC;`

**UC-04 Edit Property Listing (update + delete)** (`agent_mahmud`)  
My Listings → double-click a row → change rent → *Save changes*; or *Delete selected* → type a reason.  
`MyListingsView.openMyListings / selectListing / saveChanges / deleteListing` → `ListingController.getMyListings / getListing
(a.ownsListing) / updateListing (d.validate, l.update, listingRepo.update) / deleteListing (listingRepo.delete)`.  
Workbench: `SELECT listing_id, title, rent, listing_status, is_deleted, deletion_reason FROM property_listings;`

**UC-09 Search Properties** (`customer_sara`)  
Search Properties → pick *Portion* + *Parking* → *Show results*; change *Sort by*.  
`SearchView.submitFilters()` creates `SearchCriteria` → `PropertySearchController.search(c)`: `listingRepo.findVerified()` →
`c.isEmpty()` → loop `l.matches(c)` → `sortByRelevance()` → current `SortStrategy`.  
Workbench: `SELECT title, property_type, cda_sector, rent FROM property_listings WHERE listing_status='VERIFIED' AND is_deleted=0;`

**UC-13 Submit Tenancy Claim** (`tenant_bilal`)  
Search → open *Modern family portion with lawn* → *I lived here* → dates 01 Sep 2025 – 01 Feb 2026 → choose a PDF → *Submit claim*.
It is **flagged** because Hina already claimed overlapping dates.  
`TenancyClaimView.submitClaim()` → `TenancyController.submitClaim()`: `checkRequiredFields` → `isSupportedDocument` → `store` →
`getCurrentUser` → `findById` → `t.submitClaim(...)` → `findClaimsByListing` → loop `overlapsWith` → `flagForReview` → `saveClaim`.  
Workbench: `SELECT * FROM tenancy_claims;` (see `flagged = 1`), then as admin: Verify Tenants.

**UC-14 Submit Facility Review** (`tenant_bilal`)  
Search → open *Cozy furnished flat near Centaurus* → *Review the facilities* → mark each → *Submit review*.
Try it again → "Duplicate review blocked". On *Single sunny room apartment* it is blocked because he already reviewed it.  
`FacilityReviewView.selectSubmitFacilityReview / submitReview` → `TenancyController.startFacilityReview` (`findVerifiedClaim`,
`hasReview`, `getAdvertisedFacilities`) → `submitReview` (`c.createReview`, loop `r.addConfirmation`, `saveReview`).  
Workbench: `SELECT * FROM facility_reviews;` and `SELECT * FROM facility_confirmations;`
Then log in as `customer_sara` → same property → *View tenant history* (UC-11) shows the new review.

## 8. Database features to mention

- MySQL 8, InnoDB engine, relational and structured.
- 13 tables = 13 persistent classes; inheritance as one table per class.
- Primary keys (`AUTO_INCREMENT`), foreign keys, `UNIQUE` (`users.username`, `facility_reviews.claim_id` = one review per tenancy),
  `CHECK` (`rent > 0`, `end_date >= start_date`), `ENUM` for statuses, `ON DELETE CASCADE` for compositions.
- Transactions: listing + facilities, and review + confirmations are saved all-or-nothing (`PersistenceHandler.inTransaction`).
- Indexes on the columns used by search.
- Passwords stored as BCrypt hashes, never plain text.
- Soft delete of listings (row kept with `deletion_reason`) so tenant history is never lost.
- Validation in the application layer (`ListingDetails.validate`, `User.validateRegistration`) **and** constraints in MySQL.
- Every SQL error is caught and wrapped in `DataAccessException`; the view shows "Connection error, retry" (UC-09 alt 4b).

Useful Workbench query to show all tables at once: run the last `SELECT … UNION ALL …` block of `database/gharbaar_mysql.sql`.
