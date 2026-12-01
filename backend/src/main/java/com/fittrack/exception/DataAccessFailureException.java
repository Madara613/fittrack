package com.fittrack.exception;

/**
 * Exception thrown when an underlying database access, transaction, or connectivity error occurs.
 * Maps to HTTP 503 SERVICE_UNAVAILABLE with safe, sanitized error details.
 */
public class DataAccessFailureException extends RuntimeException {

    public DataAccessFailureException(String message) {
        super(message);
    }

    public DataAccessFailureException(String message, Throwable cause) {
        super(message, cause);
    }
}
