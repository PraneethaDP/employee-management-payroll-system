package ems.util;

import java.time.LocalDate;

/**
 * Reusable input validation helpers.
 *
 * Every method receives raw text (exactly as a user typed it in a Swing form)
 * and either accepts it or throws EMSException with a message that is safe to
 * show directly to the user. All model classes call these methods, so the
 * validation rules live in exactly one place (abstraction / DRY).
 */
public final class ValidationUtil {

    private ValidationUtil() {
        // Utility class: only static methods, no objects needed.
    }

    /** Text must exist and must not be only spaces. */
    public static String requireText(String value, String fieldName) throws EMSException {
        if (value == null || value.trim().isEmpty()) {
            throw new EMSException(fieldName + " must not be empty.");
        }
        return value.trim();
    }

    /** Simple e-mail check: must contain exactly one '@' and a dot after it. */
    public static String requireEmail(String email) throws EMSException {
        String value = requireText(email, "Email");
        int at = value.indexOf('@');
        if (at <= 0 || at != value.lastIndexOf('@') || value.indexOf('.', at) < 0) {
            throw new EMSException("Invalid email: '" + value + "' (expected format name@example.com).");
        }
        return value.toLowerCase();
    }

    /** Phone check: 7 to 15 digits, an optional leading '+' is allowed. */
    public static String requirePhone(String phone) throws EMSException {
        String value = requireText(phone, "Phone number");
        String digits = value.startsWith("+") ? value.substring(1) : value;
        if (!digits.matches("\\d{7,15}")) {
            throw new EMSException("Invalid phone number: '" + value + "' (only digits, 7 to 15 long).");
        }
        return value;
    }

    /** Number check for ints (age, IDs, ...). */
    public static int requireRange(int value, int min, int max, String fieldName) throws EMSException {
        if (value < min || value > max) {
            throw new EMSException(fieldName + " must be between " + min + " and " + max + " (got " + value + ").");
        }
        return value;
    }

    /** Number check for money: zero is allowed, negative is not. */
    public static double requireNotNegative(double value, String fieldName) throws EMSException {
        if (value < 0) {
            throw new EMSException(fieldName + " must not be negative (got " + value + ").");
        }
        return value;
    }

    /** Money check for salaries: must be greater than zero. */
    public static double requirePositive(double value, String fieldName) throws EMSException {
        if (value <= 0) {
            throw new EMSException(fieldName + " must be a positive number (got " + value + ").");
        }
        return value;
    }

    /** Null check used for dates and other objects. */
    public static <T> T requireNotNull(T value, String fieldName) throws EMSException {
        if (value == null) {
            throw new EMSException(fieldName + " must be selected / filled in.");
        }
        return value;
    }

    /**
     * Joining date rules: required, not in the future (nobody joins tomorrow),
     * and not before 1980 (protects against typing errors like 10-04-1932).
     */
    public static LocalDate requireValidJoiningDate(LocalDate date) throws EMSException {
        if (date == null) {
            throw new EMSException("Joining date must be filled in.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new EMSException("Joining date cannot be in the future (" + date + ").");
        }
        if (date.isBefore(LocalDate.of(1980, 1, 1))) {
            throw new EMSException("Joining date looks too far in the past (" + date + ").");
        }
        return date;
    }
}
