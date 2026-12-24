package com.gharbaar.application.controller;

import com.gharbaar.application.BusinessException;
import com.gharbaar.application.domain.User;
import com.gharbaar.application.domain.UserFactory;
import com.gharbaar.application.service.PasswordHasher;
import com.gharbaar.application.service.Session;
import com.gharbaar.persistence.UserRepository;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION - CONTROLLER]  AuthController       (DCD «controller»)
 * Use cases:  UC-01 Register,  UC-02 Login
 *
 * [GRASP: Controller]  first object after the UI that receives the system
 *     operations register() and login(). The view never touches the
 *     repository or the domain directly.
 * [GRASP: Low Coupling]  depends on only 2 classes (userRepo, hasher),
 *     both given through the constructor.
 * =====================================================================
 */
public class AuthController {

    // ---- attributes from the DCD ----
    private final UserRepository userRepo;      // - userRepo: UserRepository
    private final PasswordHasher hasher;        // - hasher: PasswordHasher

    public AuthController(UserRepository userRepo, PasswordHasher hasher) {
        this.userRepo = userRepo;
        this.hasher = hasher;
    }

    // ---------------------------------------------------------------
    // [UC-01]  + register(username, password, name, phone, role): User
    // ---------------------------------------------------------------
    public User register(String username, String password, String name, String phone, String role) {
        List<String> errors = User.validateRegistration(username, password, name, phone);
        if (!errors.isEmpty()) throw new BusinessException(errors);                       // ext. 4b

        if (userRepo.existsByUsername(username.trim()))                                   // SD step 4
            throw new BusinessException("Username already exists");                       // alt [exists == true] 3a

        String passwordHash = hasher.hash(password);                                      // SD step 5
        User u;
        try {
            u = UserFactory.create(role, username.trim(), passwordHash, name.trim(), phone.trim());   // SD step 6 create  [GoF: Factory]
        } catch (IllegalArgumentException e) {
            throw new BusinessException(e.getMessage());
        }
        userRepo.save(u);                                                                 // SD step 7
        return u;
    }

    // ---------------------------------------------------------------
    // [UC-02]  + login(username, password): String   (returns the home view)
    // ---------------------------------------------------------------
    public String login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty())
            throw new BusinessException("Please enter your username and password.");
        User u = userRepo.findByUsername(username.trim());                                // SD step 4
        boolean valid = u != null && u.verifyPassword(password, hasher);                 // SD step 5 [Expert]
        if (!valid) throw new BusinessException("Invalid credentials, please re-enter details");   // alt 4a
        Session.getInstance().setCurrentUser(u);                                          // SD step 7
        return u.getHomeView();                                                           // SD step 8 [Polymorphism]
    }

    // + logout(): void
    public void logout() {
        Session.getInstance().clear();
    }
}
