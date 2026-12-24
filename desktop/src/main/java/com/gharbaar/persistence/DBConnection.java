package com.gharbaar.persistence;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  DBConnection          (DCD: «pure fabrication, singleton»)
 *
 * [GoF: Singleton]  only ONE DBConnection object exists in the program:
 *    - private constructor          -> nobody can call "new DBConnection()"
 *    - private static instance      -> the single object
 *    - public static getInstance()  -> global access point
 * [GRASP: Pure Fabrication]  not a real-world concept; invented so that
 *    domain classes do not have to know about JDBC.
 *
 * Connects to the local MySQL server (MySQL Workbench) using the values in
 * desktop/db.properties:
 *     db.url=jdbc:mysql://localhost:3306/gharbaar
 *     db.user=root
 *     db.password=...
 * =====================================================================
 */
public final class DBConnection {

    // [GoF: Singleton] the one and only instance
    private static DBConnection instance;

    // [OOP: Encapsulation] connection details are private
    private Connection connection;
    private final String url;
    private final String user;
    private final String password;

    // [GoF: Singleton] private constructor
    private DBConnection() {
        Properties p = loadProperties();
        this.url = p.getProperty("db.url", "jdbc:mysql://localhost:3306/gharbaar");
        this.user = p.getProperty("db.user", "root");
        this.password = p.getProperty("db.password", "");
    }

    // [GoF: Singleton] global access point (synchronized = thread safe)
    public static synchronized DBConnection getInstance() {
        if (instance == null) instance = new DBConnection();
        return instance;
    }

    /** Returns an open connection; reconnects if MySQL closed the old one. */
    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed() || !connection.isValid(2)) {
                connection = DriverManager.getConnection(url, user, password);
            }
            return connection;
        } catch (SQLException e) {
            // [EXCEPTION HANDLING]
            throw new DataAccessException("Could not connect to MySQL. Is the MySQL server running and is "
                    + "db.properties correct?  (" + e.getMessage() + ")", e);
        }
    }

    // ---- reads db.properties from the project folder or the home folder ----
    private static Properties loadProperties() {
        Properties p = new Properties();
        Path[] candidates = {
                Path.of("db.properties"),
                Path.of("desktop", "db.properties"),
                Path.of(System.getProperty("user.home"), ".gharbaar", "db.properties")
        };
        for (Path c : candidates) {
            if (Files.exists(c)) {
                try (InputStream in = new FileInputStream(c.toFile())) {
                    p.load(in);
                    return p;
                } catch (IOException e) {
                    throw new DataAccessException("Could not read " + c, e);
                }
            }
        }
        return p;   // defaults: localhost, root, empty password
    }
}
