package com.thapar.tasks.exception;

/**
 * Unchecked exception thrown by the DAO layer when a database call fails.
 * It wraps the original SQLException so the UI code doesn't need to know about JDBC.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
