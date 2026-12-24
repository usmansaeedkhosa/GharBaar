package com.gharbaar.persistence;

import java.sql.Connection;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  MySQLPersistenceHandler  extends PersistenceHandler
 *
 * [OOP: Inheritance]   concrete subclass of the abstract PersistenceHandler.
 * [GoF: Template Method] fills in the hook step getConnection().
 * [GoF: Strategy]      it is one interchangeable "database strategy";
 *                      GharBaarSystem receives it through its constructor.
 * Gets its connection from the DBConnection singleton (MySQL server).
 * =====================================================================
 */
public class MySQLPersistenceHandler extends PersistenceHandler {

    @Override
    protected Connection getConnection() {
        return DBConnection.getInstance().getConnection();   // [GoF: Singleton] used here
    }
}
