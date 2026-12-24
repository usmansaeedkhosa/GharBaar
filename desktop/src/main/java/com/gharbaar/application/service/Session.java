package com.gharbaar.application.service;

import com.gharbaar.application.BusinessException;
import com.gharbaar.application.domain.User;

/**
 * =====================================================================
 * [LAYER: APPLICATION - SERVICE]  Session   (DCD: «pure fabrication, singleton»)
 *
 * [GoF: Singleton]  one Session for the whole app: private constructor,
 *     static instance, static getInstance().
 * [GRASP: Pure Fabrication]  "the logged-in user" is not a domain concept.
 * Controllers ask getCurrentUser() (e.g. SD UC-03 step 8, UC-05 step 4).
 * =====================================================================
 */
public final class Session {

    private static Session instance;          // - instance: Session {static}
    private User currentUser;                 // - currentUser: User

    private Session() { }

    // + getInstance(): Session {static}
    public static synchronized Session getInstance() {
        if (instance == null) instance = new Session();
        return instance;
    }

    // + setCurrentUser(u) / + getCurrentUser() / + clear()
    public void setCurrentUser(User u) { this.currentUser = u; }
    public User getCurrentUser() { return currentUser; }
    public void clear() { this.currentUser = null; }

    /** Returns the current user as the required subclass, or throws (role check). */
    public <T extends User> T require(Class<T> type) {
        if (currentUser == null) throw new BusinessException("Please log in first.");
        if (!type.isInstance(currentUser))
            throw new BusinessException("Only a " + type.getSimpleName() + " can do this.");
        return type.cast(currentUser);
    }
}
