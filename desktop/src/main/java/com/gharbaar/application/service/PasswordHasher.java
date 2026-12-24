package com.gharbaar.application.service;

import org.mindrot.jbcrypt.BCrypt;

/**
 * =====================================================================
 * [LAYER: APPLICATION - SERVICE]  PasswordHasher   (DCD: «pure fabrication»)
 * UC-01 special requirement: passwords are stored hashed (BCrypt), never
 * as plain text. Used in SD UC-01 step 5 hash() and SD UC-02 step 6 matches().
 * [GRASP: High Cohesion]  does ONE job only: hashing and checking passwords.
 * =====================================================================
 */
public class PasswordHasher {

    // + hash(raw): String
    public String hash(String raw) {
        return BCrypt.hashpw(raw, BCrypt.gensalt(10));
    }

    // + matches(raw, hash): boolean
    public boolean matches(String raw, String hash) {
        try {
            return hash != null && BCrypt.checkpw(raw, hash);
        } catch (IllegalArgumentException badHash) {     // [EXCEPTION HANDLING] corrupted hash in DB
            return false;
        }
    }
}
