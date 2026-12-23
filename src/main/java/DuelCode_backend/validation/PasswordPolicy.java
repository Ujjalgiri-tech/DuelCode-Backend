package DuelCode_backend.validation;

/**
 * Authoritative DuelCode password policy.
 *
 * 8-14 characters, at least one uppercase letter, one lowercase letter,
 * one number and one special character from @ / $ ! & *.
 * Validation is performed server-side; UI should display friendly hints.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 14;

    /**
     * Regex: must be 8-14 chars containing at least one lowercase, one uppercase,
     * one digit, and one special character from @ / $ ! & *.
     * Allowed characters: letters, digits, and @/$!&*.
     */
    public static final String REGEX =
        "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@/$!&*])[A-Za-z\\d@/$!&*]{8,14}$";

    /**
     * Primary user-friendly message shown when password fails validation.
     * Individual checks are reported separately for better UX.
     */
    public static final String MESSAGE =
        "Password must be 8–14 characters and contain at least one uppercase letter, "
            + "one lowercase letter, one number, and one special character (@, /, $, !, &, *).";

    /**
     * Short hint for UI placeholders or inline feedback.
     * Display one line at a time in the UI.
     */
    public static final String UI_HINT = "8-14 chars, 1 uppercase, 1 lowercase, 1 number, 1 special char (@/$!&*)";

    private PasswordPolicy() {
    }

    public static boolean isValid(String password) {
        return password != null && password.matches(REGEX);
    }

    /**
     * Check minimum length requirement.
     */
    public static String checkMinLength(int length) {
        if (length < MIN_LENGTH) {
            return "Password must be at least " + MIN_LENGTH + " characters";
        }
        return null;
    }

    /**
     * Check maximum length requirement.
     */
    public static String checkMaxLength(int length) {
        if (length > MAX_LENGTH) {
            return "Password must not exceed " + MAX_LENGTH + " characters";
        }
        return null;
    }

    /**
     * Check for at least one lowercase letter.
     */
    public static String checkLowercase(String password) {
        if (password == null || !password.matches(".*[a-z].*")) {
            return "Password must contain at least one lowercase letter";
        }
        return null;
    }

    /**
     * Check for at least one uppercase letter.
     */
    public static String checkUppercase(String password) {
        if (password == null || !password.matches(".*[A-Z].*")) {
            return "Password must contain at least one uppercase letter";
        }
        return null;
    }

    /**
     * Check for at least one digit.
     */
    public static String checkDigit(String password) {
        if (password == null || !password.matches(".*\\d.*")) {
            return "Password must contain at least one number";
        }
        return null;
    }

    /**
     * Check for at least one special character from the allowed set.
     */
    public static String checkSpecialChar(String password) {
        if (password == null || !password.matches(".*[@/$!&*].*")) {
            return "Password must contain at least one special character (@, /, $, !, &, *)";
        }
        return null;
    }
}