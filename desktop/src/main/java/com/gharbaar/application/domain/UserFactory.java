package com.gharbaar.application.domain;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  UserFactory
 *
 * [GoF: Factory Method]  creates the right subclass of User from a role
 *    string, so no other class has a "switch (role)":
 *       "CUSTOMER" -> new Customer(...)   "AGENT" -> new Agent(...)
 *       "TENANT"   -> new Tenant(...)     "ADMIN" -> new Admin(...)
 *    Used by AuthController.register (SD UC-01 step 6 "create") and by
 *    UserRepository when it rebuilds users from the database.
 * [GRASP: Protected Variations]  adding a new role changes only this class.
 * =====================================================================
 */
public final class UserFactory {

    private UserFactory() { }

    /** UC-01 Register: a person can sign up as Customer, Agent or Tenant (never Admin). */
    public static User create(String role, String username, String passwordHash, String name, String phone) {
        return switch (role) {
            case "CUSTOMER" -> new Customer(0, username, passwordHash, name, phone);
            case "AGENT" -> new Agent(0, username, passwordHash, name, phone);
            case "TENANT" -> new Tenant(0, username, passwordHash, name, phone, VerificationStatus.PENDING, null);
            default -> throw new IllegalArgumentException("Please choose Customer, Agent or Tenant.");
        };
    }

    /** Rebuilds a user from one database row (users + its subclass table). */
    public static User fromRecord(int id, String role, String username, String hash, String name, String phone,
                                  String tenantStatus, String tenantRejection) {
        return switch (role) {
            case "ADMIN" -> new Admin(id, username, hash, name, phone);
            case "AGENT" -> new Agent(id, username, hash, name, phone);
            case "TENANT" -> new Tenant(id, username, hash, name, phone,
                    tenantStatus == null ? VerificationStatus.PENDING : VerificationStatus.valueOf(tenantStatus),
                    tenantRejection);
            default -> new Customer(id, username, hash, name, phone);
        };
    }
}
