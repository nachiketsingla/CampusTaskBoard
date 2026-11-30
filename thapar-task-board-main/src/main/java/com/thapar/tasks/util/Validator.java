package com.thapar.tasks.util;

import com.thapar.tasks.exception.ValidationException;

import java.time.LocalDate;

/** Input checks. Each method throws ValidationException with a message for the user. */
public final class Validator {

    private Validator() { }

    public static String requireText(String value, String field) throws ValidationException {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(field + " is required.");
        }
        return value.trim();
    }

    public static String requireLength(String value, String field, int min, int max) throws ValidationException {
        String v = requireText(value, field);
        if (v.length() < min || v.length() > max) {
            throw new ValidationException(field + " must be " + min + " to " + max + " characters.");
        }
        return v;
    }

    public static String campusEmail(String email) throws ValidationException {
        String e = requireText(email, "Email").toLowerCase();
        String domain = Config.get("allowed.domain");
        if (!e.endsWith(domain) || e.length() == domain.length() || e.contains(" ")) {
            throw new ValidationException("Please use your college email (ending with " + domain + ").");
        }
        return e;
    }

    public static void password(String password, String confirm) throws ValidationException {
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        if (!password.equals(confirm)) {
            throw new ValidationException("Passwords do not match.");
        }
    }

    public static int positiveAmount(String text) throws ValidationException {
        String t = requireText(text, "Pay").replace("₹", "").trim();
        try {
            int amount = Integer.parseInt(t);
            if (amount <= 0) {
                throw new ValidationException("Pay must be more than 0, or tick 'Free / favour'.");
            }
            return amount;
        } catch (NumberFormatException e) {
            throw new ValidationException("Pay must be a whole number of rupees, e.g. 200.");
        }
    }

    public static LocalDate futureDate(LocalDate date) throws ValidationException {
        if (date == null) {
            throw new ValidationException("Please pick a deadline.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new ValidationException("Deadline can't be in the past.");
        }
        return date;
    }
}
