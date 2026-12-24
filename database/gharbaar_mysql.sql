-- =====================================================================
--  GharBaar: Real Estate (Rental) Management System
--  DATABASE SCRIPT  (MySQL 8 - open and run in MySQL Workbench)
--
--  How to run:  MySQL Workbench > File > Open SQL Script > this file
--               > click the lightning bolt (Execute).  Run it again any
--               time to reset the demo data.
--
--  [DB DESIGN]  Relational + fully STRUCTURED data (fixed columns, keys,
--  constraints).  One table per persistent class of the Design Class
--  Diagram (Deliverable 5):
--
--     class                 table
--     ---------------------  ----------------------
--     User (abstract)        users
--     Customer               customers      \
--     Agent                  agents          |  INHERITANCE mapped as
--     Admin                  admins          |  "one table per class":
--     Tenant                 tenants        /   child PK = FK to users
--     PropertyListing        property_listings
--     Facility               facilities            (COMPOSITION: ON DELETE CASCADE)
--     VisitRequest           visit_requests
--     TenancyClaim           tenancy_claims
--     FacilityReview         facility_reviews      (COMPOSITION of TenancyClaim)
--     FacilityConfirmation   facility_confirmations(COMPOSITION of FacilityReview)
--     Report                 reports
--     Notification           notifications         (used by InAppNotifier)
--
--  ListingDetails and SearchCriteria are NOT tables: they are temporary
--  objects that only carry form input (they are never saved).
-- =====================================================================

DROP DATABASE IF EXISTS gharbaar;
CREATE DATABASE gharbaar CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE gharbaar;

-- ---------------------------------------------------------------------
-- [TABLE] users  ->  abstract class User  (common attributes)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    user_id        INT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(30)  NOT NULL UNIQUE,
    password_hash  VARCHAR(100) NOT NULL,              -- BCrypt hash, never the raw password
    name           VARCHAR(80)  NOT NULL,
    phone          VARCHAR(15)  NOT NULL,
    role           ENUM('CUSTOMER','AGENT','ADMIN','TENANT') NOT NULL,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- [TABLES] subclasses of User  (INHERITANCE: Customer/Agent/Admin/Tenant
--          extend User, so each row here IS-A row in users)
-- ---------------------------------------------------------------------
CREATE TABLE customers (
    user_id  INT PRIMARY KEY,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE agents (
    user_id  INT PRIMARY KEY,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE admins (
    user_id  INT PRIMARY KEY,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE tenants (
    user_id              INT PRIMARY KEY,
    verification_status  ENUM('PENDING','VERIFIED','REJECTED') NOT NULL DEFAULT 'PENDING',
    rejection_reason     VARCHAR(500),
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- [TABLE] property_listings  ->  PropertyListing
--   Agent "lists" 0..* PropertyListing  (FK agent_id)
--   UC-04 delete is a SOFT delete: is_deleted + deletion_reason are kept
--   so old tenant reviews of the property are never lost.
-- ---------------------------------------------------------------------
CREATE TABLE property_listings (
    listing_id        INT AUTO_INCREMENT PRIMARY KEY,
    agent_id          INT           NOT NULL,
    title             VARCHAR(100)  NOT NULL,
    address           VARCHAR(200)  NOT NULL,
    property_type     ENUM('Portion','Flat','Apartment','Hostel Room') NOT NULL,
    cda_sector        VARCHAR(10)   NOT NULL,
    rent              DECIMAL(12,2) NOT NULL CHECK (rent > 0),
    description       TEXT          NOT NULL,
    furnishing        BOOLEAN       NOT NULL DEFAULT FALSE,
    occupancy_type    ENUM('Family','Individual','Shared') NOT NULL,
    photo_path        TEXT,                                 -- one or more paths separated by ';'
    listing_status    ENUM('PENDING_VERIFICATION','VERIFIED','REJECTED') NOT NULL DEFAULT 'PENDING_VERIFICATION',
    property_status   ENUM('AVAILABLE','OCCUPIED','UNDER_MAINTENANCE') NOT NULL DEFAULT 'AVAILABLE',
    rejection_reason  VARCHAR(500),
    is_deleted        BOOLEAN       NOT NULL DEFAULT FALSE,
    deletion_reason   VARCHAR(500),
    created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (agent_id) REFERENCES agents(user_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- [TABLE] facilities  ->  Facility
--   COMPOSITION: PropertyListing "advertises" 1..* Facility. A facility
--   cannot exist without its listing (ON DELETE CASCADE).
--   is_active = FALSE when the agent removes it in an edit (old reviews
--   still point to it).
-- ---------------------------------------------------------------------
CREATE TABLE facilities (
    facility_id  INT AUTO_INCREMENT PRIMARY KEY,
    listing_id   INT         NOT NULL,
    name         VARCHAR(50) NOT NULL,
    is_active    BOOLEAN     NOT NULL DEFAULT TRUE,
    FOREIGN KEY (listing_id) REFERENCES property_listings(listing_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- [TABLE] visit_requests  ->  VisitRequest   (UC-12)
--   Customer "makes" 0..* VisitRequest; VisitRequest "is-for" 1 listing
-- ---------------------------------------------------------------------
CREATE TABLE visit_requests (
    request_id         INT AUTO_INCREMENT PRIMARY KEY,
    customer_id        INT      NOT NULL,
    listing_id         INT      NOT NULL,
    proposed_datetime  DATETIME NOT NULL,
    notes              VARCHAR(500),
    status             ENUM('PENDING','ACCEPTED','DECLINED') NOT NULL DEFAULT 'PENDING',
    created_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES customers(user_id) ON DELETE CASCADE,
    FOREIGN KEY (listing_id)  REFERENCES property_listings(listing_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- [TABLE] tenancy_claims  ->  TenancyClaim   (UC-13)
--   Tenant "submits" 0..* TenancyClaim; claim "is-for" 1 listing
-- ---------------------------------------------------------------------
CREATE TABLE tenancy_claims (
    claim_id          INT AUTO_INCREMENT PRIMARY KEY,
    tenant_id         INT          NOT NULL,
    listing_id        INT          NOT NULL,
    start_date        DATE         NOT NULL,
    end_date          DATE         NOT NULL,
    proof_document    VARCHAR(500) NOT NULL,           -- path written by LocalFileStorage
    status            ENUM('PENDING','VERIFIED','REJECTED') NOT NULL DEFAULT 'PENDING',
    flagged           BOOLEAN      NOT NULL DEFAULT FALSE,   -- overlapping dates (ext. 5a)
    rejection_reason  VARCHAR(500),
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (end_date >= start_date),
    FOREIGN KEY (tenant_id)  REFERENCES tenants(user_id) ON DELETE CASCADE,
    FOREIGN KEY (listing_id) REFERENCES property_listings(listing_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- [TABLE] facility_reviews  ->  FacilityReview   (UC-14)
--   COMPOSITION: TenancyClaim "backs" 0..1 FacilityReview.
--   claim_id UNIQUE = only ONE review per verified tenancy.
-- ---------------------------------------------------------------------
CREATE TABLE facility_reviews (
    review_id       INT AUTO_INCREMENT PRIMARY KEY,
    claim_id        INT  NOT NULL UNIQUE,
    comments        VARCHAR(1000),
    submitted_date  DATE NOT NULL,
    FOREIGN KEY (claim_id) REFERENCES tenancy_claims(claim_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- [TABLE] facility_confirmations  ->  FacilityConfirmation
--   COMPOSITION: FacilityReview "contains" 1..* FacilityConfirmation
--   Each row "confirms" one Facility (provided = TRUE / not provided)
-- ---------------------------------------------------------------------
CREATE TABLE facility_confirmations (
    confirmation_id  INT AUTO_INCREMENT PRIMARY KEY,
    review_id        INT     NOT NULL,
    facility_id      INT     NOT NULL,
    confirmed        BOOLEAN NOT NULL,
    FOREIGN KEY (review_id)   REFERENCES facility_reviews(review_id) ON DELETE CASCADE,
    FOREIGN KEY (facility_id) REFERENCES facilities(facility_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- [TABLE] reports  ->  Report   (UC-05 Report Issue, UC-08 Resolve Report)
--   User "files" 0..* Report
-- ---------------------------------------------------------------------
CREATE TABLE reports (
    report_id           INT AUTO_INCREMENT PRIMARY KEY,
    reporter_id         INT          NOT NULL,
    type                VARCHAR(40)  NOT NULL,
    description         VARCHAR(1000) NOT NULL,
    status              ENUM('OPEN','RESOLVED') NOT NULL DEFAULT 'OPEN',
    resolution_remarks  VARCHAR(1000),
    date_time           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (reporter_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- [TABLE] notifications  ->  Notification  (written by InAppNotifier)
-- ---------------------------------------------------------------------
CREATE TABLE notifications (
    notification_id  INT AUTO_INCREMENT PRIMARY KEY,
    recipient_id     INT          NOT NULL,
    message          VARCHAR(500) NOT NULL,
    is_read          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (recipient_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- Indexes for the most frequent searches (UC-09 must answer in < 2 s)
CREATE INDEX idx_listing_status ON property_listings(listing_status, is_deleted);
CREATE INDEX idx_listing_agent  ON property_listings(agent_id);
CREATE INDEX idx_claim_listing  ON tenancy_claims(listing_id);
CREATE INDEX idx_notif_user     ON notifications(recipient_id, is_read);


-- =====================================================================
--  DEMO DATA
--  Passwords:  admin -> Admin@1234     everyone else -> Demo@1234
--  (stored as BCrypt hashes, exactly like the app does it)
-- =====================================================================
SET @demo  = '$2a$10$shg4Kl0mlnLoZbI7YlGln.IkxOoBlbfVRj6vuJWI1bMx8FohwuKX2';
SET @admin = '$2a$10$slb8/kdFDlFh0ArrRolvmepwUt2.DBvS5XwcRO737Cn0pr6wEv1J2';

INSERT INTO users (user_id, username, password_hash, name, phone, role) VALUES
 (1, 'admin',         @admin, 'GharBaar Admin', '03000000000', 'ADMIN'),
 (2, 'agent_mahmud',  @demo,  'Mahmud Khan',    '03001234567', 'AGENT'),
 (3, 'agent_shelem',  @demo,  'Shelem Khan',    '03111234567', 'AGENT'),
 (4, 'customer_sara', @demo,  'Sara Ahmed',     '03211234567', 'CUSTOMER'),
 (5, 'tenant_bilal',  @demo,  'Bilal Raza',     '03331234567', 'TENANT'),
 (6, 'tenant_hina',   @demo,  'Hina Malik',     '03451234567', 'TENANT');

INSERT INTO admins    (user_id) VALUES (1);
INSERT INTO agents    (user_id) VALUES (2), (3);
INSERT INTO customers (user_id) VALUES (4);
INSERT INTO tenants   (user_id, verification_status) VALUES (5, 'VERIFIED'), (6, 'PENDING');

INSERT INTO property_listings
 (listing_id, agent_id, title, address, property_type, cda_sector, rent, description, furnishing, occupancy_type, photo_path, listing_status) VALUES
 (1, 2, 'Single sunny room apartment', 'Street 12, F-7/2', 'Apartment', 'F-7', 45000,
  'Bright single-bedroom apartment with large windows, close to Jinnah Super market. Ideal for working professionals.', TRUE, 'Individual',
  'https://images.unsplash.com/photo-1505691938895-1758d7feb511?w=1200&q=80;https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=1200&q=80;https://images.unsplash.com/photo-1484154218962-a197022b5858?w=1200&q=80', 'VERIFIED'),
 (2, 3, 'Modern family portion with lawn', 'House 44, Street 9, F-10/3', 'Portion', 'F-10', 120000,
  'Upper portion with 3 bedrooms, separate gate, lawn access and covered parking. Quiet family street.', FALSE, 'Family',
  'https://images.unsplash.com/photo-1568605114967-8130f3a36994?w=1200&q=80;https://images.unsplash.com/photo-1600607687939-ce8a6c25118c?w=1200&q=80', 'VERIFIED'),
 (3, 2, 'Cozy furnished flat near Centaurus', 'Block B, Silver Oaks, F-10 Markaz', 'Flat', 'F-10', 85000,
  'Two bedroom furnished flat, 5 minutes from F-10 Markaz with 24/7 security and backup power.', TRUE, 'Family',
  'https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?w=1200&q=80;https://images.unsplash.com/photo-1493809842364-78817add7ffb?w=1200&q=80', 'VERIFIED'),
 (4, 3, 'Girls hostel room - shared', 'Plot 7, G-11 Markaz', 'Hostel Room', 'G-11', 18000,
  'Shared room for female students and professionals. Meals, laundry and Wi-Fi included.', TRUE, 'Shared',
  'https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=1200&q=80', 'VERIFIED'),
 (5, 2, 'Luxury apartment with city view', 'Tower 2, The Centaurus, F-8', 'Apartment', 'F-8', 250000,
  'Three bedroom luxury apartment on the 14th floor with Margalla hills view, gym and pool.', TRUE, 'Family',
  'https://images.unsplash.com/photo-1600585154340-be6161a56a0c?w=1200&q=80;https://images.unsplash.com/photo-1616594039964-ae9021a400a0?w=1200&q=80', 'VERIFIED'),
 (6, 3, 'Ground portion for small family', 'House 210, Street 31, G-13/1', 'Portion', 'G-13', 60000,
  'Ground floor portion with 2 bedrooms, drawing room and car porch. Near park and mosque.', FALSE, 'Family',
  'https://images.unsplash.com/photo-1570129477492-45c003edd2be?w=1200&q=80', 'VERIFIED'),
 (7, 2, 'Studio flat for bachelors', 'Office Tower, I-8 Markaz', 'Flat', 'I-8', 38000,
  'Compact studio flat with attached kitchen, best for students and young professionals.', TRUE, 'Individual',
  'https://images.unsplash.com/photo-1554995207-c18c203602cb?w=1200&q=80', 'VERIFIED'),
 (8, 3, 'Spacious upper portion E-11', 'House 5, Street 2, E-11/3', 'Portion', 'E-11', 95000,
  'Newly built 3 bed upper portion with terrace, separate entrance and solar backup.', FALSE, 'Family',
  'https://images.unsplash.com/photo-1600596542815-ffad4c1539a9?w=1200&q=80', 'VERIFIED'),
 (9, 2, 'Two bed flat in G-9 (new)', 'Karachi Company, G-9 Markaz', 'Flat', 'G-9', 55000,
  'Two bedroom flat above the market, walking distance from metro bus.', FALSE, 'Family',
  'https://images.unsplash.com/photo-1560448204-e02f11c3d0e2?w=1200&q=80', 'PENDING_VERIFICATION');

INSERT INTO facilities (listing_id, name) VALUES
 (1,'Wi-Fi'),(1,'TV'),(1,'Furniture'),(1,'Elevator'),(1,'Air Conditioning'),(1,'Generator'),
 (2,'Parking'),(2,'Gas'),(2,'Wi-Fi'),(2,'Security'),(2,'Generator'),
 (3,'Wi-Fi'),(3,'TV'),(3,'Furniture'),(3,'Elevator'),(3,'Air Conditioning'),(3,'Security'),(3,'Parking'),
 (4,'Wi-Fi'),(4,'Furniture'),(4,'Meals'),(4,'Laundry'),(4,'Security'),
 (5,'Wi-Fi'),(5,'TV'),(5,'Furniture'),(5,'Elevator'),(5,'Air Conditioning'),(5,'Generator'),(5,'Parking'),(5,'Gym'),(5,'Security'),
 (6,'Gas'),(6,'Parking'),(6,'Wi-Fi'),
 (7,'Wi-Fi'),(7,'Furniture'),(7,'Air Conditioning'),(7,'Elevator'),
 (8,'Gas'),(8,'Parking'),(8,'Generator'),(8,'Security'),
 (9,'Gas'),(9,'Wi-Fi'),(9,'Elevator');

-- Bilal lived in listing 1 (verified) and already reviewed it -> tenant history (UC-11)
INSERT INTO tenancy_claims (claim_id, tenant_id, listing_id, start_date, end_date, proof_document, status) VALUES
 (1, 5, 1, '2025-01-01', '2025-12-31', 'sample-proof/rent_agreement_bilal.pdf', 'VERIFIED'),
-- Bilal also lived in listing 3 (verified, NOT reviewed yet) -> demo of UC-14
 (2, 5, 3, '2024-01-01', '2024-12-31', 'sample-proof/rent_agreement_bilal_2.pdf', 'VERIFIED'),
-- Hina's claim is waiting for the Admin -> demo of UC-07
 (3, 6, 2, '2025-06-01', '2026-05-31', 'sample-proof/rent_agreement_hina.pdf', 'PENDING');

INSERT INTO facility_reviews (review_id, claim_id, comments, submitted_date) VALUES
 (1, 1, 'Great place overall. Wi-Fi was fast, but the generator only covered lights and fans, not the AC.', '2026-01-05');

INSERT INTO facility_confirmations (review_id, facility_id, confirmed)
 SELECT 1, facility_id, name <> 'Generator' FROM facilities WHERE listing_id = 1;

INSERT INTO visit_requests (customer_id, listing_id, proposed_datetime, notes) VALUES
 (4, 1, DATE_ADD(NOW(), INTERVAL 3 DAY), 'Can I visit in the evening after 6pm?');

INSERT INTO reports (reporter_id, type, description) VALUES
 (4, 'Fake Listing', 'The photos of a listing in G-13 do not match the actual house.');

INSERT INTO notifications (recipient_id, message) VALUES
 (4, 'Welcome to GharBaar!'), (2, 'Welcome to GharBaar!'),
 (1, 'New listing "Two bed flat in G-9 (new)" is waiting for verification.');

-- Quick check: one row per table
SELECT 'users' AS table_name, COUNT(*) AS total_rows FROM users
UNION ALL SELECT 'customers', COUNT(*) FROM customers
UNION ALL SELECT 'agents', COUNT(*) FROM agents
UNION ALL SELECT 'admins', COUNT(*) FROM admins
UNION ALL SELECT 'tenants', COUNT(*) FROM tenants
UNION ALL SELECT 'property_listings', COUNT(*) FROM property_listings
UNION ALL SELECT 'facilities', COUNT(*) FROM facilities
UNION ALL SELECT 'visit_requests', COUNT(*) FROM visit_requests
UNION ALL SELECT 'tenancy_claims', COUNT(*) FROM tenancy_claims
UNION ALL SELECT 'facility_reviews', COUNT(*) FROM facility_reviews
UNION ALL SELECT 'facility_confirmations', COUNT(*) FROM facility_confirmations
UNION ALL SELECT 'reports', COUNT(*) FROM reports
UNION ALL SELECT 'notifications', COUNT(*) FROM notifications;
