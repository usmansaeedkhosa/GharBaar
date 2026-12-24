package com.gharbaar.application;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: APPLICATION]  BusinessException
 * [EXCEPTION HANDLING]  thrown when input is invalid or a business rule is
 * broken (e.g. "Username already exists", "date is in the past").
 * The view catches it and calls showError(...) exactly like the
 * alternative flows of the SSDs.
 * =====================================================================
 */
public class BusinessException extends RuntimeException {

    private final List<String> errors;

    public BusinessException(String message) {
        super(message);
        this.errors = List.of(message);
    }

    public BusinessException(List<String> errors) {
        super(String.join("\n", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() { return errors; }
}
