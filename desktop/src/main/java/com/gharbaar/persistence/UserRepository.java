package com.gharbaar.persistence;

import com.gharbaar.application.domain.Tenant;
import com.gharbaar.application.domain.User;
import com.gharbaar.application.domain.UserFactory;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  UserRepository        (DCD: «pure fabrication»)
 * Tables: users + customers / agents / admins / tenants
 *
 * [GRASP: Pure Fabrication]  keeps all user SQL out of the domain classes.
 * [GRASP: High Cohesion]     only does user storage, nothing else.
 * [UML: Aggregation]         uses a PersistenceHandler given in the
 *                            constructor (it does not create it).
 * [OOP: Inheritance in DB]   save() writes the parent row (users) AND the
 *                            child row (customers/agents/tenants).
 * =====================================================================
 */
public class UserRepository {

    // columns of users + tenants, reused by other repositories
    static final String COLS = "u.user_id, u.username, u.password_hash, u.name, u.phone, u.role, "
            + "t.verification_status, t.rejection_reason AS tenant_rejection";
    static final String FROM = " FROM users u LEFT JOIN tenants t ON t.user_id = u.user_id ";

    private final PersistenceHandler db;

    public UserRepository(PersistenceHandler db) { this.db = db; }

    /** One row -> the right subclass, via the Factory. */
    static User mapUser(ResultSet rs) throws SQLException {
        return UserFactory.fromRecord(rs.getInt("user_id"), rs.getString("role"), rs.getString("username"),
                rs.getString("password_hash"), rs.getString("name"), rs.getString("phone"),
                rs.getString("verification_status"), rs.getString("tenant_rejection"));
    }

    // + save(u: User): void                    SD UC-01 step 7
    public void save(User u) {
        db.inTransaction(c -> {
            int id = db.insert(c, "INSERT INTO users (username, password_hash, name, phone, role) VALUES (?,?,?,?,?)",
                    u.getUsername(), u.getPasswordHash(), u.getName(), u.getPhone(), u.getRole());
            u.assignId(id);
            switch (u.getRole()) {
                case "AGENT" -> db.execute(c, "INSERT INTO agents (user_id) VALUES (?)", id);
                case "ADMIN" -> db.execute(c, "INSERT INTO admins (user_id) VALUES (?)", id);
                case "TENANT" -> db.execute(c, "INSERT INTO tenants (user_id, verification_status) VALUES (?, 'PENDING')", id);
                default -> db.execute(c, "INSERT INTO customers (user_id) VALUES (?)", id);
            }
            return id;
        });
    }

    // + update(u: User): void                  SD UC-07 steps 10 / 15
    public void update(User u) {
        db.execute("UPDATE users SET name=?, phone=? WHERE user_id=?", u.getName(), u.getPhone(), u.getUserID());
        if (u instanceof Tenant t) {
            db.execute("UPDATE tenants SET verification_status=?, rejection_reason=? WHERE user_id=?",
                    t.getVerificationStatus().name(), t.getRejectionReason(), t.getUserID());
        }
    }

    // + existsByUsername(username): boolean    SD UC-01 step 4
    public boolean existsByUsername(String username) {
        return db.count("SELECT COUNT(*) FROM users WHERE LOWER(username)=LOWER(?)", username) > 0;
    }

    // + findByUsername(username): User          SD UC-02 step 4
    public User findByUsername(String username) {
        return db.queryOne("SELECT " + COLS + FROM + "WHERE LOWER(u.username)=LOWER(?)", UserRepository::mapUser, username);
    }

    // + findTenantById(tenantId): Tenant        SD UC-07 step 6
    public Tenant findTenantById(int tenantId) {
        User u = db.queryOne("SELECT " + COLS + FROM + "WHERE u.user_id=?", UserRepository::mapUser, tenantId);
        return u instanceof Tenant t ? t : null;
    }

    // + findUnverifiedTenants(): List<Tenant>   SD UC-07 step 3
    //   (tenants still PENDING who have at least one claim to check)
    public List<Tenant> findUnverifiedTenants() {
        return db.query("SELECT " + COLS + FROM + "WHERE t.verification_status='PENDING' "
                        + "AND EXISTS (SELECT 1 FROM tenancy_claims c WHERE c.tenant_id = u.user_id) ORDER BY u.user_id",
                rs -> (Tenant) mapUser(rs));
    }
}
