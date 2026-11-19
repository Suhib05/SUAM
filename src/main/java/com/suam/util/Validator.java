package com.suam.util;

import com.suam.exception.ValidationException;

import java.util.regex.Pattern;

/** Server-side input validation helpers. Client-side checks are only a convenience. */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]{1,64}@[^\\s@]{1,190}\\.[^\\s@]{2,63}$");

    public static final int PASSWORD_MIN = 12;
    public static final int PASSWORD_MAX = 72;   // BCrypt ignores bytes beyond 72

    private Validator() {
    }

    public static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.strip();
        return t.isEmpty() ? null : t;
    }

    public static String requireText(String value, String field, int maxLength) {
        String v = trimToNull(value);
        if (v == null) {
            throw new ValidationException(field + " is required.");
        }
        if (v.length() > maxLength) {
            throw new ValidationException(field + " must be at most " + maxLength + " characters.");
        }
        return v;
    }

    public static String requireEmail(String value) {
        String v = requireText(value, "Email", 254).toLowerCase();
        if (!EMAIL.matcher(v).matches()) {
            throw new ValidationException("Enter a valid email address.");
        }
        return v;
    }

    /** Password policy for new passwords: 12–72 characters with a letter and a digit. */
    public static String requireNewPassword(String password, String confirm) {
        if (password == null || password.length() < PASSWORD_MIN) {
            throw new ValidationException("Password must be at least " + PASSWORD_MIN + " characters.");
        }
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > PASSWORD_MAX) {
            throw new ValidationException("Password must be at most " + PASSWORD_MAX + " bytes.");
        }
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        if (!letter || !digit) {
            throw new ValidationException("Password must contain at least one letter and one number.");
        }
        if (!password.equals(confirm)) {
            throw new ValidationException("Passwords do not match.");
        }
        return password;
    }
}
