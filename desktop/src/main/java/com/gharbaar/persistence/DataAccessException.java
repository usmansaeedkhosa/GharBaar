package com.gharbaar.persistence;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  DataAccessException
 * [EXCEPTION HANDLING] Every SQLException is wrapped in this unchecked
 * exception, so the upper layers never see JDBC classes and the UI can
 * show one friendly message ("Connection error, retry" - UC-09 ext. 4b).
 * =====================================================================
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
