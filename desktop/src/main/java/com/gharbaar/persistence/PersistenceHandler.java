package com.gharbaar.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  PersistenceHandler   (abstract)
 *
 * The "persistence handler": the ONLY class that talks JDBC. Every
 * repository receives a PersistenceHandler and asks it to run SQL.
 *
 * [GoF: Template Method]  query(), insert(), execute() and inTransaction()
 *    are FINAL template methods with fixed steps:
 *        1 get connection  2 prepare  3 bind params  4 run  5 map / wrap errors
 *    Step 1 is the abstract "hook" getConnection() that subclasses fill in.
 * [GRASP: Protected Variations]  repositories depend on this abstract class,
 *    not on MySQL. Moving to another database = write one new subclass
 *    like MySQLPersistenceHandler; no repository changes.
 * [GRASP: Pure Fabrication]  invented class, not in the problem domain.
 * [OOP: Abstraction]  abstract class with an abstract method.
 * =====================================================================
 */
public abstract class PersistenceHandler {

    /** Maps one row of a ResultSet to an object. */
    @FunctionalInterface
    public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }

    /** Work that must run inside one transaction. */
    @FunctionalInterface
    public interface TransactionWork<T> { T run(Connection c) throws SQLException; }

    // [GoF: Template Method] the hook step, implemented by MySQLPersistenceHandler
    protected abstract Connection getConnection();

    // ---------------------------------------------------------------
    // [DB: READ]  SELECT -> List<T>
    // ---------------------------------------------------------------
    public final <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) out.add(mapper.map(rs));
                return out;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database read failed: " + e.getMessage(), e);   // [EXCEPTION HANDLING]
        }
    }

    public final <T> T queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> list = query(sql, mapper, params);
        return list.isEmpty() ? null : list.get(0);
    }

    public final int count(String sql, Object... params) {
        Integer n = queryOne(sql, rs -> rs.getInt(1), params);
        return n == null ? 0 : n;
    }

    // ---------------------------------------------------------------
    // [DB: CREATE]  INSERT -> returns the AUTO_INCREMENT id
    // ---------------------------------------------------------------
    public final int insert(String sql, Object... params) {
        return insert(getConnection(), sql, params);
    }

    public final int insert(Connection c, String sql, Object... params) {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database write failed: " + e.getMessage(), e);
        }
    }

    // ---------------------------------------------------------------
    // [DB: UPDATE / DELETE]
    // ---------------------------------------------------------------
    public final int execute(String sql, Object... params) {
        return execute(getConnection(), sql, params);
    }

    public final int execute(Connection c, String sql, Object... params) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Database update failed: " + e.getMessage(), e);
        }
    }

    // ---------------------------------------------------------------
    // [DB: TRANSACTION]  all statements succeed, or none (rollback)
    // ---------------------------------------------------------------
    public final <T> T inTransaction(TransactionWork<T> work) {
        Connection c = getConnection();
        try {
            c.setAutoCommit(false);
            T result = work.run(c);
            c.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            try { c.rollback(); } catch (SQLException ignored) { }
            if (e instanceof DataAccessException dae) throw dae;
            throw new DataAccessException("Database transaction failed: " + e.getMessage(), e);
        } finally {
            try { c.setAutoCommit(true); } catch (SQLException ignored) { }
        }
    }

    // ---- helpers shared by all repositories ----
    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p instanceof LocalDateTime t) ps.setTimestamp(i + 1, Timestamp.valueOf(t));
            else if (p instanceof LocalDate d) ps.setDate(i + 1, java.sql.Date.valueOf(d));
            else ps.setObject(i + 1, p);
        }
    }

    public static LocalDateTime dateTime(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toLocalDateTime();
    }

    public static LocalDate date(ResultSet rs, String column) throws SQLException {
        java.sql.Date d = rs.getDate(column);
        return d == null ? null : d.toLocalDate();
    }
}
