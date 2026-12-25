package DuelCode_backend.validation;

/**
 * Authoritative DuelCode password policy.
 *
 * 8-14 characters, at least one uppercase letter, one lowercase letter,
 * one number and one special character from @ / $ ! & *.
 * Validation is performed server-side; UI displays the first unmet rule.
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

    /** Full policy message used for documentation and the initial UI hint. */
    public static final String MESSAGE =
        "Password must be 8–14 characters and contain at least one uppercase letter, "
            + "one lowercase letter, one number, and one special character (@, /, $, !, &, *).";

    /** Simple initial hint shown before the user types. */
    public static final String INITIAL_HINT = "Password must be at least 8 characters.";

    public static final String MIN_LENGTH_MESSAGE = "Your password must contain at least 8 characters.";
    public static final String MAX_LENGTH_MESSAGE = "Your password cannot exceed 14 characters.";
    public static final String UPPERCASE_MESSAGE = "Add at least one uppercase letter (A–Z).";
    public static final String LOWERCASE_MESSAGE = "Add at least one lowercase letter (a–z).";
    public static final String NUMBER_MESSAGE = "Add at least one number (0–9).";
    public static final String SPECIAL_MESSAGE =
        "Add at least one special character, such as @, /, $, !, & or *.";

    private PasswordPolicy() {
    }

    public static boolean isValid(String password) {
        return password != null && password.matches(REGEX);
    }

    /** Ordered first-unmet-rule check used by services and the UI. */
    public static String firstError(String password) {
        if (password == null) return MIN_LENGTH_MESSAGE;
        String err = checkMinLength(password.length());
        if (err != null) return err;
        err = checkMaxLength(password.length());
        if (err != null) return err;
        err = checkUppercase(password);
        if (err != null) return err;
        err = checkLowercase(password);
        if (err != null) return err;
        err = checkDigit(password);
        if (err != null) return err;
        return checkSpecialChar(password);
    }

    public static String checkMinLength(int length) {
        return length < MIN_LENGTH ? MIN_LENGTH_MESSAGE : null;
    }

    public static String checkMaxLength(int length) {
        return length > MAX_LENGTH ? MAX_LENGTH_MESSAGE : null;
    }

    public static String checkLowercase(String password) {
        return (password == null || !password.matches(".*[a-z].*")) ? LOWERCASE_MESSAGE : null;
    }

    public static String checkUppercase(String password) {
        return (password == null || !password.matches(".*[A-Z].*")) ? UPPERCASE_MESSAGE : null;
    }

    public static String checkDigit(String password) {
        return (password == null || !password.matches(".*\\d.*")) ? NUMBER_MESSAGE : null;
    }

    public static String checkSpecialChar(String password) {
        return (password == null || !password.matches(".*[@/$!&*].*")) ? SPECIAL_MESSAGE : null;
    }
}
