package com.thapar.tasks.exception;

/**
 * Checked exception for bad user input (empty field, wrong email domain ...).
 * The message is shown to the user in an alert.
 */
public class ValidationException extends Exception {

    public ValidationException(String message) {
        super(message);
    }
}
