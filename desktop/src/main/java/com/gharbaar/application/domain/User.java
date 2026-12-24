package com.gharbaar.application.domain;

import com.gharbaar.application.service.PasswordHasher;

import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  User   {abstract}          (DCD class)
 *
 * [OOP: Abstraction]   abstract class, cannot be created with "new User()".
 *                      getRole() and getHomeView() are abstract methods.
 * [OOP: Inheritance]   superclass of Customer, Agent, Admin, Tenant.
 * [OOP: Polymorphism]  each subclass overrides getRole()/getHomeView();
 *                      AuthController.login() calls u.getHomeView() without
 *                      knowing the real type (SD UC-02 step 8).
 * [OOP: Encapsulation] fields are protected (# in the DCD) and are read
 *                      through getters only.
 * [GRASP: Information Expert] User has the passwordHash, so User checks
 *                      the password: verifyPassword()  (SD UC-02 step 5).
 * [GRASP: Creator]     User "files" Report, so User creates it:
 *                      fileReport()  (SD UC-05 step 5).
 * =====================================================================
 */
public abstract class User {

    // ---- attributes exactly as in the DCD ( # = protected ) ----
    protected int userID;
    protected String username;
    protected String passwordHash;
    protected String name;
    protected String phone;

    protected User(int userID, String username, String passwordHash, String name, String phone) {
        this.userID = userID;
        this.username = username;
        this.passwordHash = passwordHash;
        this.name = name;
        this.phone = phone;
    }

    // [GRASP: Information Expert]  + verifyPassword(raw, h): boolean
    public boolean verifyPassword(String raw, PasswordHasher h) {
        return raw != null && h.matches(raw, passwordHash);          // SD UC-02 step 6: matches()
    }

    // [GRASP: Creator]  + fileReport(type, description): Report
    public Report fileReport(String type, String description) {
        return new Report(this, type, description);                  // SD UC-05 step 6: create
    }

    // [OOP: Abstraction + Polymorphism]  {abstract} operations
    public abstract String getRole();
    public abstract String getHomeView();

    // [VALIDATION]  UC-01 field rules (alternative flow 4b)
    public static List<String> validateRegistration(String username, String password, String name, String phone) {
        List<String> errors = new ArrayList<>();
        if (username == null || !username.matches("[A-Za-z0-9_]{3,30}"))
            errors.add("Username must be 3-30 letters, digits or underscores.");
        if (password == null || password.length() < 8)
            errors.add("Password must be at least 8 characters.");
        else if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*"))
            errors.add("Password must contain letters and numbers.");
        if (name == null || name.trim().length() < 3 || name.trim().length() > 80)
            errors.add("Full name must be 3-80 characters.");
        if (phone == null || !phone.matches("03\\d{9}"))
            errors.add("Phone must be a Pakistani mobile number like 03001234567.");
        return errors;
    }

    // ---- getters (encapsulation) ----
    public int getUserID() { return userID; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getName() { return name; }
    public String getPhone() { return phone; }

    /** Only the repository sets the id once, after the INSERT. */
    public void assignId(int id) {
        if (this.userID != 0) throw new IllegalStateException("ID already assigned");
        this.userID = id;
    }

    @Override public String toString() { return name + " (" + getRole() + ")"; }
}
